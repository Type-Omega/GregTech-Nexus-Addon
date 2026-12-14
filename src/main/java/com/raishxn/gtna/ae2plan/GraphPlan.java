package com.raishxn.gtna.ae2plan;

import appeng.api.config.Actionable;
import appeng.api.crafting.IPatternDetails;
import appeng.api.networking.crafting.ICraftingService;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.stacks.*;
import appeng.crafting.CraftingPlan;
import appeng.crafting.inv.NetworkCraftingSimulationState;
import com.raishxn.gtna.ae2plan.PatternIndex.*;

import java.util.*;

import static java.lang.Math.addExact;
import static java.lang.Math.multiplyExact;

public final class GraphPlan {

    public interface Probe extends ICraftingSimulationRequester {

        boolean enabled();

        void planned();
    }

    private static final class State {

        long stock, demand, reserve, paths, surplus;
        int parents;
        Recipe chosen;
        boolean unavailable;
        long steps, failedNodes;
    }

    public static CraftingPlan calculate(ICraftingService service, NetworkCraftingSimulationState inv, AEKey target,
                                         long amount) {
        if (!(service instanceof Owner owner) || amount <= 0) return null;
        var providers = owner.gtna$providers();
        long version = PatternIndex.revision(providers);
        var graph = owner.gtna$patterns().reachable(providers, target, version);
        if (graph == null) return null;
        var plan = new GraphPlan(graph).solve(inv, target, amount);
        return version == PatternIndex.revision(providers) ? plan : null;
    }

    private final List<Node> graph;
    private final State[] states;
    private final List<Integer> order = new ArrayList<>();

    private GraphPlan(List<Node> graph) {
        this.graph = graph;
        states = new State[graph.size()];
    }

    private CraftingPlan solve(NetworkCraftingSimulationState inv, AEKey target, long amount) {
        int root = -1;
        for (int i = 0; i < states.length; i++) {
            var node = graph.get(i);
            if (node == null) continue;
            State s = states[i] = new State();
            if (node.key().equals(target)) root = i;
            else s.stock = inv.extract(node.key(), Long.MAX_VALUE, Actionable.SIMULATE);
        }
        if (root < 0 || graph.get(root).recipes().isEmpty()) return null;
        for (var node : graph) if (node != null)
            for (var recipe : node.recipes()) for (var in : recipe.inputs()) states[in.id()].parents++;
        var queue = new ArrayDeque<Integer>();
        if (states[root].parents == 0) queue.add(root);
        while (!queue.isEmpty()) {
            int i = queue.remove();
            order.add(i);
            for (var recipe : graph.get(i).recipes())
                for (var in : recipe.inputs()) if (--states[in.id()].parents == 0) queue.add(in.id());
        }
        for (var s : states) if (s != null && s.parents != 0) return null;
        for (int i = order.size() - 1; i >= 0; i--) choose(order.get(i));

        var components = CatalystComponents.find(graph);
        var used = new KeyCounter();
        var missing = new KeyCounter();
        var times = new LinkedHashMap<IPatternDetails, Long>();
        states[root].demand = amount;
        states[root].paths = 1;
        double bytes = 0;
        boolean multiple = false;
        for (int i : order) {
            var node = graph.get(i);
            var key = node.key();
            var s = states[i];
            if (s.paths == 0) continue;
            bytes += multiplyExact(8, s.paths);
            long need = addExact(s.demand, s.reserve);
            long take = Math.min(need, s.stock);
            if (take > 0) used.add(key, take);
            long deficit = need - take;
            if (deficit == 0) continue;
            if (s.chosen == null) {
                missing.add(key, deficit);
                continue;
            }
            multiple |= node.recipes().size() > 1;
            var recipe = s.chosen;
            long runs = 1 + (deficit - 1) / recipe.yield();
            s.surplus = multiplyExact(runs, recipe.yield()) - deficit;
            times.put(recipe.pattern(), runs);
            bytes += runs;
            // EN: AE2 bills eight bytes per materialized tree node, including failed alternatives.
            // PT: O AE2 cobra oito bytes por nó criado, inclusive nas alternativas que falharam.
            // ZH: AE2 每个已创建的树节点计八字节，包括失败的备选分支。
            long expanded = Math.min(runs, s.paths);
            for (var other : node.recipes()) {
                if (other == recipe) continue;
                for (var input : other.inputs()) {
                    var child = states[input.id()];
                    long count = 1;
                    if (s.unavailable && child.stock < input.amount()) count = addExact(count, child.failedNodes);
                    bytes += multiplyExact(8, multiplyExact(expanded, count));
                }
            }
            for (var in : recipe.inputs()) {
                var child = states[in.id()];
                child.paths = addExact(child.paths, Math.min(runs, s.paths));
                // EN: Collapse the input/return cycle. Reserve one seed and consume only the net loss.
                // PT: Reduz o ciclo de retorno. Reserva a carga inicial e consome só a perda líquida.
                // ZH: 折叠输入返还环，预留启动量，仅消耗净损失。
                if (in.returned() > 0) {
                    if (components[i] != components[in.id()] || child.demand > 0 && child.reserve == 0) return null;
                    child.reserve = Math.max(child.reserve, in.returned());
                } else if (child.reserve > 0) {
                    // EN: Mixed consumption can exhaust the seed before the loop starts.
                    // PT: Outro consumidor pode esgotar a carga inicial antes do ciclo.
                    // ZH: 其他消耗可能在循环启动前耗尽启动材料。
                    return null;
                }
                child.demand = addExact(child.demand, multiplyExact(runs, in.amount() - in.returned()));
                bytes += multiplyExact(runs, in.amount()) * 8.0 / graph.get(in.id()).key().getType().getAmountPerByte();
            }
        }
        bytes += amount * 8.0 / target.getType().getAmountPerByte();
        if (bytes >= Long.MAX_VALUE) return null;
        return new CraftingPlan(new GenericStack(target, amount), (long) Math.ceil(bytes), !missing.isEmpty(), multiple,
                used, new KeyCounter(), missing, times);
    }

    private void choose(int i) {
        var s = states[i];
        s.unavailable = true;
        for (var recipe : graph.get(i).recipes()) {
            boolean unavailable = false;
            long steps = 1;
            for (var input : recipe.inputs()) {
                var child = states[input.id()];
                s.failedNodes = addExact(s.failedNodes, 1);
                if (child.stock < input.amount()) s.failedNodes = addExact(s.failedNodes, child.failedNodes);
                if (child.stock >= input.amount()) continue;
                unavailable |= child.unavailable;
                steps = addExact(steps, child.steps);
            }
            if (s.chosen == null || recipe.priority() > s.chosen.priority() ||
                    recipe.priority() == s.chosen.priority() &&
                            (s.unavailable && !unavailable || s.unavailable == unavailable && steps < s.steps)) {
                s.chosen = recipe;
                s.unavailable = unavailable;
                s.steps = steps;
            }
        }
    }
}
