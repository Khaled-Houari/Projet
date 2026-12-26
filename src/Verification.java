import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Tests de cohérence : on compare A* et chaque variante de branch-and-bound
 * à la programmation dynamique de Held-Karp (optimum exact, n <= 16), et le
 * MST de Prim à celui de Kruskal.java (fourni).
 */
public class Verification {

    /** Optimum exact du chemin Hamiltonien ouvert (départ et arrivée libres). */
    static double heldKarp(double[][] d) {
        int n = d.length;
        double[][] dp = new double[1 << n][n];
        for (double[] ligne : dp) {
            java.util.Arrays.fill(ligne, Double.POSITIVE_INFINITY);
        }
        for (int i = 0; i < n; i++) {
            dp[1 << i][i] = 0;
        }
        for (int m = 1; m < (1 << n); m++) {
            for (int last = 0; last < n; last++) {
                double v = dp[m][last];
                if (v == Double.POSITIVE_INFINITY) {
                    continue;
                }
                for (int j = 0; j < n; j++) {
                    if ((m & (1 << j)) == 0) {
                        int m2 = m | (1 << j);
                        double c = v + d[last][j];
                        if (c < dp[m2][j]) {
                            dp[m2][j] = c;
                        }
                    }
                }
            }
        }
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            best = Math.min(best, dp[(1 << n) - 1][i]);
        }
        return best;
    }

    static double coutChemin(int[] chemin, double[][] d) {
        double c = 0;
        for (int i = 0; i + 1 < chemin.length; i++) {
            c += d[chemin[i]][chemin[i + 1]];
        }
        return c;
    }

    static boolean cheminValide(int[] chemin, int n) {
        if (chemin == null || chemin.length != n) {
            return false;
        }
        boolean[] vu = new boolean[n];
        for (int v : chemin) {
            if (v < 0 || v >= n || vu[v]) {
                return false;
            }
            vu[v] = true;
        }
        return true;
    }

    /** Vérifie chaque arc du graphe des états de L(10), y compris le dernier saut. */
    private static void verifierCoherence(ProblemeRoadTrip p) {
        BorneMST h = new BorneMST(p.getMatriceDistances());
        int n = p.getNbVilles();
        int arcs = 0;
        for (int c = 0; c < n; c++) {
            if (h.borne(c, 0) != 0) throw new AssertionError("Borne terminale");
            for (int r = 1; r < (1 << n); r++) {
                if ((r & (1 << c)) != 0) continue;
                double avant = h.borne(c, r);
                for (int j = 0; j < n; j++) {
                    if ((r & (1 << j)) == 0) continue;
                    double apres = p.distance(c, j) + h.borne(j, r ^ (1 << j));
                    if (avant > apres + 1e-8) throw new AssertionError("Heuristique incohérente");
                    arcs++;
                }
            }
        }
        System.out.println("Coherence de h sur " + arcs + " transitions : OK");
    }

    public static void main(String[] args) {

        ProblemeRoadTrip complet = new ProblemeRoadTrip();
        if (!complet.chargerVilles("us_capitals.txt")) {
            System.out.println("ECHEC : fichier introuvable");
            System.exit(1);
        }

        verifierCoherence(complet.sousProbleme(10));
        Resultat dfs = new RechercheDFS(complet).rechercher();
        if (!cheminValide(dfs.chemin, complet.getNbVilles())
                || Math.abs(coutChemin(dfs.chemin, complet.getMatriceDistances()) - dfs.cout) > 1e-6)
            throw new AssertionError("DFS invalide");
        int erreurs = 0;

        // 1) Prim (BorneMST) == Kruskal fourni
        Random rnd = new Random(42);
        BorneMST bm = new BorneMST(complet.getMatriceDistances());
        int n = complet.getNbVilles();
        for (int t = 0; t < 200; t++) {
            long masque = 0;
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                if (rnd.nextInt(3) == 0) {
                    masque |= 1L << i;
                    idx.add(i);
                }
            }
            List<Edge> aretes = new ArrayList<>();
            for (int a = 0; a < idx.size(); a++) {
                for (int b = a + 1; b < idx.size(); b++) {
                    aretes.add(new Edge(a, b, complet.distance(idx.get(a), idx.get(b))));
                }
            }
            double k = Kruskal.run(idx.size(), aretes);
            double p = bm.mst(masque);
            if (Math.abs(k - p) > 1e-6) {
                System.out.println("ECHEC MST : Kruskal=" + k + " Prim=" + p);
                erreurs++;
            }
        }
        System.out.println("MST Prim == Kruskal sur 200 sous-ensembles aleatoires : "
                + (erreurs == 0 ? "OK" : "ECHEC"));

        // 2) Optimalité des algorithmes sur des instances de 5 à 14 villes
        RechercheBranchAndBound.Strategie[] strategies = RechercheBranchAndBound.Strategie.values();

        for (int taille = 1; taille <= 14; taille++) {

            List<ProblemeRoadTrip> instances = new ArrayList<>();
            instances.add(complet.sousProbleme(taille));

            // une instance aléatoire de même taille
            List<Ville> toutes = new ArrayList<>(complet.getVilles());
            java.util.Collections.shuffle(toutes, rnd);
            ProblemeRoadTrip alea = new ProblemeRoadTrip();
            alea.setVilles(toutes.subList(0, taille));
            instances.add(alea);

            for (ProblemeRoadTrip pb : instances) {

                double opt = heldKarp(pb.getMatriceDistances());
                List<Resultat> resultats = new ArrayList<>();
                resultats.add(new RechercheAStar(pb).rechercher(60_000));

                for (RechercheBranchAndBound.Strategie s : strategies) {
                    resultats.add(new RechercheBranchAndBound(pb, s, false).rechercher(60_000));
                }
                resultats.add(new RechercheBranchAndBound(pb,
                        RechercheBranchAndBound.Strategie.PROFONDEUR_TRIEE, true).rechercher(60_000));

                for (Resultat r : resultats) {
                    boolean ok = r.optimal
                            && cheminValide(r.chemin, taille)
                            && Math.abs(r.cout - opt) < 1e-6
                            && Math.abs(coutChemin(r.chemin, pb.getMatriceDistances()) - r.cout) < 1e-6;
                    if (!ok) {
                        erreurs++;
                        System.out.println("ECHEC n=" + taille + " " + r.algorithme
                                + " cout=" + r.cout + " optimum=" + opt + " statut=" + r.statut);
                    }
                }
            }
        }

        System.out.println(erreurs == 0
                ? "TOUS LES TESTS REUSSIS (A* et B&B == Held-Karp pour n = 1..14)"
                : erreurs + " ERREUR(S)");
        System.exit(erreurs == 0 ? 0 : 1);
    }
}
