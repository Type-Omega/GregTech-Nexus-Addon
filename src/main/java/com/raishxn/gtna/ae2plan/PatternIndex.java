package com.raishxn.gtna.ae2plan;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.AEKey;
import appeng.crafting.pattern.AECraftingPattern;
import appeng.crafting.pattern.AEProcessingPattern;
import appeng.me.service.helpers.NetworkCraftingProviders;
import com.raishxn.gtna.planner.neoforge.crafting.PlannerRevisionSource;

import java.util.*;

public final class PatternIndex {

    public interface Owner {

        PatternIndex gtna$patterns();

        NetworkCraftingProviders gtna$providers();
    }

    record Input(int id, long amount, long returned) {}

    record Recipe(IPatternDetails pattern, int priority, String id, long yield, List<Input> inputs) {}

    record Node(AEKey key, List<Recipe> recipes) {}

    private long revision = -1;
    private final Map<AEKey, Integer> ids = new HashMap<>();
    private final List<AEKey> keys = new ArrayList<>();
    private final Map<Integer, Node> nodes = new HashMap<>();

    static long revision(NetworkCraftingProviders providers) {
        return ((PlannerRevisionSource) providers).raishxcore$getPatternRevision();
    }

    synchronized List<Node> reachable(NetworkCraftingProviders providers, AEKey target, long version) {
        if (version != revision) {
            ids.clear();
            keys.clear();
            nodes.clear();
            revision = version;
        }
        var queue = new ArrayDeque<Integer>();
        var seen = new BitSet();
        queue.add(id(target));
        var graph = new ArrayList<Node>();
        while (!queue.isEmpty()) {
            int i = queue.remove();
            if (seen.get(i)) continue;
            seen.set(i);
            AEKey key = keys.get(i);
            if (providers.canEmitFor(key)) return null;
            Node node = nodes.get(i);
            if (node == null) {
                var recipes = new ArrayList<Recipe>();
                for (var pattern : providers.getCraftingFor(key)) {
                    Recipe recipe = decode(providers, key, pattern);
                    if (recipe == null) return null;
                    recipes.add(recipe);
                }
                recipes.sort(Comparator.comparing(Recipe::id));
                node = new Node(key, List.copyOf(recipes));
                nodes.put(i, node);
            }
            while (graph.size() <= i) graph.add(null);
            graph.set(i, node);
            for (var recipe : node.recipes) for (var input : recipe.inputs) queue.add(input.id);
        }
        return graph;
    }

    private int id(AEKey key) {
        return ids.computeIfAbsent(key, k -> {
            keys.add(k);
            return keys.size() - 1;
        });
    }

    private Recipe decode(NetworkCraftingProviders providers, AEKey key, IPatternDetails pattern) {
        if (!(pattern instanceof AEProcessingPattern) &&
                !(pattern instanceof AECraftingPattern craft && !craft.canSubstitute() && !craft.canSubstituteFluids()))
            return null;
        var out = pattern.getOutputs();
        if (!key.equals(out[0].what()) || out[0].amount() <= 0) return null;
        var returns = new HashMap<AEKey, Long>();
        for (int i = 1; i < out.length; i++) {
            if (returns.put(out[i].what(), out[i].amount()) != null) return null;
        }
        var inputs = new ArrayList<Input>();
        for (var input : pattern.getInputs()) {
            var options = input.getPossibleInputs();
            if (options.length != 1) return null;
            var k = options[0].what();
            if (input.getRemainingKey(k) != null) return null;
            long amount = Math.multiplyExact(options[0].amount(), input.getMultiplier());
            long returned = returns.getOrDefault(k, 0L);
            if (amount <= 0 || returned > amount) return null;
            returns.remove(k);
            inputs.add(new Input(id(k), amount, returned));
        }
        if (!returns.isEmpty()) return null;
        int priority = Integer.MIN_VALUE;
        for (var provider : providers.getMediums(pattern)) priority = Math.max(priority, provider.getPatternPriority());
        return new Recipe(pattern, priority, pattern.getDefinition().toTagGeneric().toString(), out[0].amount(),
                inputs);
    }
}
