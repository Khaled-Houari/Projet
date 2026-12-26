import java.util.Collections;
import java.util.List;

public class Kruskal {

    public static double run(int nbVertices, List<Edge> edges) {

        if (nbVertices <= 1) {
            return 0.0;
        }

        Collections.sort(edges);

        DisjointSet disjointSet = new DisjointSet(nbVertices);

        double totalWeight = 0.0;
        int nbEdges = 0;

        for (Edge e : edges) {

            if (disjointSet.find(e.src) != disjointSet.find(e.dest)) {

                totalWeight += e.weight;

                disjointSet.union(e.src, e.dest);

                nbEdges++;

                if (nbEdges == nbVertices - 1) {
                    return totalWeight;
                }
            }
        }

        return -1;
    }
}

class DisjointSet {

    int[] parent;
    int[] rank;

    public DisjointSet(int size) {

        parent = new int[size];
        rank = new int[size];

        for (int i = 0; i < size; i++) {
            parent[i] = i;
        }
    }

    int find(int x) {

        if (parent[x] != x) {
            parent[x] = find(parent[x]);
        }

        return parent[x];
    }

    void union(int x, int y) {

        int rootX = find(x);
        int rootY = find(y);

        if (rootX != rootY) {

            if (rank[rootX] < rank[rootY]) {
                parent[rootX] = rootY;
            } else if (rank[rootX] > rank[rootY]) {
                parent[rootY] = rootX;
            } else {
                parent[rootY] = rootX;
                rank[rootX]++;
            }
        }
    }
}
