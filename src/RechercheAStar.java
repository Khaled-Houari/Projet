import java.util.Comparator;
import java.util.PriorityQueue;

/**
 * Algorithme A* pour le chemin Hamiltonien ouvert de coût minimal.
 *
 * - Départ libre : tous les états {i} (i = 0..n-1) sont dans la frontière
 *   initiale avec un coût g = 0.
 * - f(n) = g(n) + h(n), h = raccordement minimal + MST des villes restantes
 *   (voir BorneMST) : admissible et consistante, donc le premier état
 *   terminal retiré de la frontière est optimal.
 * - Les états (ensemble visité, ville courante) sont dédoublonnés : seul le
 *   meilleur g est conservé.
 * - f est calculée UNE fois à la création du noeud (et non à chaque
 *   comparaison de la file de priorité).
 */
public class RechercheAStar {

    private static final double EPS = 1e-9;

    private final ProblemeRoadTrip probleme;

    /** Nombre maximal de cases de la table des états (limite mémoire). */
    private int capaciteMaxTable = 1 << 25;

    public RechercheAStar(ProblemeRoadTrip probleme) {
        this.probleme = probleme;
    }

    public void setCapaciteMaxTable(int c) {
        this.capaciteMaxTable = c;
    }

    public Resultat rechercher(long limiteMillis) {

        int n = probleme.getNbVilles();

        Resultat res = new Resultat();
        res.algorithme = "A*";
        res.n = n;

        if (n == 0) {
            res.statut = "VIDE";
            return res;
        }

        long debut = System.nanoTime();
        long fin = debut + limiteMillis * 1_000_000L;

        BorneMST borne = new BorneMST(probleme.getMatriceDistances());
        long tous = (1L << n) - 1;

        // f croissant ; à f égal on préfère le noeud le plus profond.
        PriorityQueue<Noeud> frontiere = new PriorityQueue<>(
                Comparator.comparingDouble(Noeud::getEvaluation)
                        .thenComparing(Comparator.comparingInt(Noeud::getProfondeur).reversed()));

        TableEtats meilleursCouts = new TableEtats(1 << 12, capaciteMaxTable);

        double minRacines = Double.POSITIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            Noeud r = Noeud.racine(i);
            r.setEvaluation(borne.borne(i, tous & ~(1L << i)));
            minRacines = Math.min(minRacines, r.getEvaluation());
            meilleursCouts.put(r.cle(), 0.0);
            frontiere.add(r);
        }
        res.borneInferieure = minRacines;
        res.noeudsGeneres = n;

        String statut = "OPTIMAL";
        Noeud solution = null;
        long developpes = 0;

        try {
            while (!frontiere.isEmpty()) {

                Noeud courant = frontiere.poll();

                // Version périmée d'un état déjà amélioré depuis.
                if (courant.getCoutTotal() > meilleursCouts.get(courant.cle()) + EPS) {
                    continue;
                }

                if (courant.estTerminal(n)) {
                    solution = courant;
                    break;
                }

                if (System.nanoTime() >= fin) {
                    statut = "TEMPS";
                    res.borneInferieure = courant.getEvaluation();
                    break;
                }
                developpes++;

                int ville = courant.getIndiceVille();
                long restantes = tous & ~courant.getMasque();

                for (long m = restantes; m != 0; m &= (m - 1)) {

                    int j = Long.numberOfTrailingZeros(m);

                    Noeud succ = courant.successeur(j, probleme.distance(ville, j));
                    long cle = succ.cle();
                    double ancien = meilleursCouts.get(cle);

                    if (Double.isNaN(ancien) || succ.getCoutTotal() < ancien - EPS) {

                        if (!meilleursCouts.put(cle, succ.getCoutTotal())) {
                            statut = "MEMOIRE";
                            break;
                        }

                        succ.setEvaluation(succ.getCoutTotal()
                                + borne.borne(j, restantes & ~(1L << j)));
                        frontiere.add(succ);
                        res.noeudsGeneres++;
                    }
                }

                if (statut.equals("MEMOIRE")) {
                    res.borneInferieure = courant.getEvaluation();
                    break;
                }
            }
        } catch (OutOfMemoryError e) {
            statut = "MEMOIRE";
            frontiere = null;
            meilleursCouts = null;
        }

        res.tempsSec = (System.nanoTime() - debut) / 1e9;
        res.noeudsDeveloppes = developpes;
        res.statut = statut;

        if (solution != null) {
            res.chemin = solution.getCheminIndices();
            res.cout = solution.getCoutTotal();
            res.optimal = true;
            res.borneInferieure = res.cout;
        }
        return res;
    }
}
