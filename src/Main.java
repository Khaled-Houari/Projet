import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Point d'entrée. Usage (voir README.md) :
 *
 *   java -cp bin Main                       -> démonstration (Q2, Q3, Q4)
 *   java -cp bin Main dfs                   -> Q2 : DFS sur les 48 villes
 *   java -cp bin Main astar <n> [secondes]  -> Q3 : A* sur L(n)
 *   java -cp bin Main bnb <n> <strategie> [secondes] [dom]
 *                                           -> Q4 : strategie = PROFONDEUR | PROFONDEUR_TRIEE
 *                                              | MEILLEUR_D_ABORD | LARGEUR ; "dom" active la dominance
 *   java -cp bin Main strategies [n] [secondes]  -> Q4 : compare les stratégies
 *   java -cp bin Main bench [secondes] [n1,n2,...] -> Q5 : A* vs B&B (écrit resultats.csv)
 */
public class Main {

    private static final String FICHIER = System.getProperty("fichier", "us_capitals.txt");

    public static void main(String[] args) {

        Locale.setDefault(Locale.US);

        ProblemeRoadTrip probleme = new ProblemeRoadTrip();

        if (!probleme.chargerVilles(FICHIER) || probleme.getVilles().isEmpty()) {
            System.out.println("Aucune ville chargee. Lancez le programme depuis le dossier du projet.");
            return;
        }

        System.out.println("Nombre de villes chargees : " + probleme.getNbVilles());

        String mode = args.length > 0 ? args[0] : "demo";

        switch (mode) {
            case "dfs":
                lancerDFS(probleme);
                break;
            case "astar":
                lancerAStar(probleme, entier(args, 1, 10), entier(args, 2, 900));
                break;
            case "bnb":
                lancerBnB(probleme, entier(args, 1, 10),
                        RechercheBranchAndBound.Strategie.valueOf(
                                args.length > 2 ? args[2] : "PROFONDEUR_TRIEE"),
                        entier(args, 3, 900), args.length > 4 && args[4].equals("dom"));
                break;
            case "strategies":
                comparerStrategies(probleme, entier(args, 1, 15), entier(args, 2, 60));
                break;
            case "bench":
                bench(probleme, entier(args, 1, 900), args.length > 2 ? args[2] : "5,10,15,20,25,30");
                break;
            default:
                if (!mode.equals("demo")) throw new IllegalArgumentException("Mode inconnu : " + mode);
                lancerDFS(probleme);
                lancerAStar(probleme, 10, 900);
                lancerBnB(probleme, 10, RechercheBranchAndBound.Strategie.PROFONDEUR_TRIEE, 900, false);
        }
    }

    private static int entier(String[] args, int i, int defaut) {
        return args.length > i ? Integer.parseInt(args[i]) : defaut;
    }

    // ------------------------------------------------------------------

    private static void lancerDFS(ProblemeRoadTrip probleme) {
        System.out.println("\n========== Q2 : PARCOURS EN PROFONDEUR (" + probleme.getNbVilles() + " villes) ==========");
        afficher(new RechercheDFS(probleme).rechercher(), probleme);
    }

    private static void lancerAStar(ProblemeRoadTrip probleme, int n, int secondes) {
        System.out.println("\n========== Q3 : A* sur L(" + n + ") ==========");
        ProblemeRoadTrip sous = probleme.sousProbleme(n);
        afficher(new RechercheAStar(sous).rechercher(secondes * 1000L), sous);
    }

    private static void lancerBnB(ProblemeRoadTrip probleme, int n,
                                  RechercheBranchAndBound.Strategie s, int secondes, boolean dom) {
        System.out.println("\n========== Q4 : BRANCH-AND-BOUND (" + s + (dom ? ", dominance" : "")
                + ") sur L(" + n + ") ==========");
        ProblemeRoadTrip sous = probleme.sousProbleme(n);
        afficher(new RechercheBranchAndBound(sous, s, dom).rechercher(secondes * 1000L), sous);
    }

    private static void afficher(Resultat r, ProblemeRoadTrip probleme) {
        System.out.println("Statut            : " + r.statut);
        System.out.println("Chemin            : " + r.cheminIds(probleme.getVilles()));
        System.out.println("Cout total        : " + (r.aSolution() ? String.format("%.3f", r.cout) : "-"));
        if (!Double.isNaN(r.borneInferieure)) {
            System.out.println("Borne inferieure  : " + String.format("%.3f", r.borneInferieure));
        }
        System.out.println("Noeuds developpes : " + r.noeudsDeveloppes);
        System.out.println("Temps             : " + String.format("%.6f", r.tempsSec) + " s");
    }

    // ------------------------------------------------------------------
    // Q4 : comparaison des stratégies d'exploration
    // ------------------------------------------------------------------

    private static void comparerStrategies(ProblemeRoadTrip probleme, int n, int secondes) {

        System.out.println("\n===== Comparaison des strategies sur L(" + n + "), limite " + secondes + " s =====");
        System.out.printf("%-26s %-9s %12s %14s %10s%n", "Strategie", "Statut", "Cout", "Noeuds dev.", "Temps (s)");

        ProblemeRoadTrip sous = probleme.sousProbleme(n);

        for (boolean ub0 : new boolean[]{true, false}) {
            System.out.println(ub0 ? "-- avec borne superieure initiale (glouton + 2-opt)"
                    : "-- SANS borne superieure initiale (glouton par noeud uniquement)");
            for (RechercheBranchAndBound.Strategie s : RechercheBranchAndBound.Strategie.values()) {
                for (boolean dom : new boolean[]{false, true}) {
                    RechercheBranchAndBound bb = new RechercheBranchAndBound(sous, s, dom);
                    bb.setSolutionInitiale(ub0);
                    Resultat r = bb.rechercher(secondes * 1000L);
                    System.out.printf("%-26s %-9s %12s %14d %12.6f%n",
                            s + (dom ? "+dom" : ""), r.statut,
                            r.aSolution() ? String.format("%.3f", r.cout) : "-",
                            r.noeudsDeveloppes, r.tempsSec);
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Q5 : A* contre branch-and-bound
    // ------------------------------------------------------------------

    private static void bench(ProblemeRoadTrip probleme, int secondes, String listeN) {

        List<Integer> tailles = new ArrayList<>();
        for (String s : listeN.split(",")) {
            tailles.add(Integer.parseInt(s.trim()));
        }

        System.out.println("\n===== Q5 : A* vs B&B, limite " + secondes + " s par algorithme =====");

        try (PrintWriter csv = new PrintWriter(new FileWriter("resultats.csv"))) {

            csv.println("n;algorithme;statut;cout;borne_inf;optimal;gap_pourcent;temps_s;noeuds_developpes;chemin");

            for (int n : tailles) {

                ProblemeRoadTrip sous = probleme.sousProbleme(n);

                List<Resultat> resultats = new ArrayList<>();
                resultats.add(new RechercheAStar(sous).rechercher(secondes * 1000L));
                resultats.add(new RechercheBranchAndBound(sous,
                        RechercheBranchAndBound.Strategie.PROFONDEUR_TRIEE, false)
                        .rechercher(secondes * 1000L));

                // Référence pour le gap : optimum prouvé s'il existe, sinon meilleure borne inférieure.
                double reference = Double.NaN;
                boolean referenceOptimale = false;
                for (Resultat r : resultats) {
                    if (r.optimal) {
                        reference = r.cout;
                        referenceOptimale = true;
                    }
                }
                if (!referenceOptimale) {
                    for (Resultat r : resultats) {
                        if (!Double.isNaN(r.borneInferieure)
                                && (Double.isNaN(reference) || r.borneInferieure > reference)) {
                            reference = r.borneInferieure;
                        }
                    }
                }

                System.out.println("\n--- L(" + n + ") --- reference du gap : "
                        + String.format("%.3f", reference)
                        + (referenceOptimale ? " (optimum prouve)" : " (meilleure borne inferieure)"));

                for (Resultat r : resultats) {
                    double gap = r.gapPourcent(reference);
                    System.out.printf("%-30s %-8s cout=%-12s gap=%-8s temps=%10.6f s  noeuds=%d%n",
                            r.algorithme, r.statut,
                            r.aSolution() ? String.format("%.3f", r.cout) : "-",
                            Double.isNaN(gap) ? "-" : String.format("%.2f%%", gap),
                            r.tempsSec, r.noeudsDeveloppes);
                    System.out.println("    chemin : " + r.cheminIds(sous.getVilles()));

                    csv.printf("%d;%s;%s;%s;%s;%s;%s;%.9f;%d;%s%n",
                            n, r.algorithme, r.statut,
                            r.aSolution() ? String.format("%.3f", r.cout) : "",
                            Double.isNaN(r.borneInferieure) ? "" : String.format("%.3f", r.borneInferieure),
                            r.optimal, Double.isNaN(gap) ? "" : String.format("%.3f", gap),
                            r.tempsSec, r.noeudsDeveloppes, r.cheminIds(sous.getVilles()));
                }
                csv.flush();
            }

        } catch (IOException e) {
            System.out.println("Impossible d'ecrire resultats.csv : " + e.getMessage());
        }
    }
}
