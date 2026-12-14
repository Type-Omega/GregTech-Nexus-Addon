package com.raishxn.gtna.ae2plan;

import com.raishxn.gtna.ae2plan.PatternIndex.Node;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;

final class CatalystComponents {

    private CatalystComponents() {}

    // EN: A returned input closes a reverse edge. Only cancel returns inside the same component.
    // PT: Um insumo devolvido fecha uma aresta inversa. Compensa retornos só no mesmo componente.
    // ZH: 返还的输入形成反向边，仅在同一强连通分量内抵消返还量。
    static int[] find(List<Node> graph) {
        var edges = new ArrayList<List<Integer>>(graph.size());
        var reverse = new ArrayList<List<Integer>>(graph.size());
        for (int i = 0; i < graph.size(); i++) {
            edges.add(new ArrayList<>());
            reverse.add(new ArrayList<>());
        }
        for (int i = 0; i < graph.size(); i++) {
            var node = graph.get(i);
            if (node == null) continue;
            for (var recipe : node.recipes()) for (var input : recipe.inputs()) {
                int j = input.id();
                edges.get(i).add(j);
                reverse.get(j).add(i);
                if (input.returned() > 0) {
                    edges.get(j).add(i);
                    reverse.get(i).add(j);
                }
            }
        }
        var seen = new BitSet();
        var stack = new ArrayDeque<Integer>();
        var finish = new ArrayDeque<Integer>();
        for (int i = 0; i < graph.size(); i++) {
            if (graph.get(i) == null || seen.get(i)) continue;
            stack.push(i);
            while (!stack.isEmpty()) {
                int v = stack.pop();
                if (v < 0) {
                    finish.push(~v);
                } else if (!seen.get(v)) {
                    seen.set(v);
                    stack.push(~v);
                    for (int w : edges.get(v)) if (!seen.get(w)) stack.push(w);
                }
            }
        }
        int[] component = new int[graph.size()];
        Arrays.fill(component, -1);
        while (!finish.isEmpty()) {
            int root = finish.pop();
            if (component[root] >= 0) continue;
            stack.push(root);
            while (!stack.isEmpty()) {
                int v = stack.pop();
                if (component[v] >= 0) continue;
                component[v] = root;
                for (int w : reverse.get(v)) if (component[w] < 0) stack.push(w);
            }
        }
        return component;
    }
}
