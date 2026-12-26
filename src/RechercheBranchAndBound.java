import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Branch-and-bound pour le chemin Hamiltonien ouvert de coût minimal.
 *
 * Arbre d'énumération : la racine (virtuelle) a n fils (choix de la ville de
 * départ, libre) ; chaque noeud a pour fils les villes non encore visitées.
 *
 * - Borne inférieure d'un noeud : g(n) + raccordement minimal + MST des
 *   villes restantes (BorneMST). Si elle est >= à la borne supérieure, le
 *   noeud est élagué.
 * - Borne supérieure : coût de la meilleure solution réalisable connue.
 *   Une solution réalisable est calculée pour CHAQUE noeud développé en
 *   complétant le chemin partiel avec le plus proche voisin (glouton) ;
 *   à la racine on l'améliore en plus par 2-opt, depuis chaque ville de départ.
 * - Stratégie d'exploration (voir Strategie).
 * - Option "dominance" : si l'état (villes visitées, ville courante) a déjà
 *   été atteint avec un coût g inférieur ou égal, on élague (le meilleur
 *   complément ne dépend que de l'état, pas de l'historique).
 */
public class RechercheBranchAndBound {

    /** Façon d'explorer l'arbre d'énumération. */
    public enum Strategie {
        /** Profondeur, fils dans l'ordre du fichier. */
        PROFONDEUR,
        /** Profondeur, fils triés par borne inférieure croissante (le plus prometteur d'abord). */
        PROFONDEUR_TRIEE,
        /** Meilleur d'abord : on développe toujours le noeud de plus petite borne inférieure. */
        MEILLEUR_D_ABORD,
        /** Largeur : niveau par niveau (FIFO). */
        LARGEUR
    }

    private static final double EPS = 1e-9;

    private final ProblemeRoadTrip probleme;
    private final Strategie strategie;
    private final boolean dominance;

    private final int n;
    private final double[][] d;
    private final BorneMST borne;
    private final long tous;

    /** Nombre maximal de noeuds gardés en mémoire (MEILLEUR_D_ABORD, LARGEUR). */
    private int maxNoeudsMemoire = 6_000_000;
    private boolean solutionInitiale = true;

    // Etat de la recherche
    private double ub;                 // borne supérieure
    private int[] meilleurChemin;      // meilleure solution connue
    private long finNanos;
    private boolean tempsEcoule;
    private boolean memoireEpuisee;
    private long developpes;
    private long generes;
    private TableEtats dominanceTable;
    private final int[] suffixe;       // tampon pour le glouton

    public RechercheBranchAndBound(ProblemeRoadTrip probleme, Strategie strategie, boolean dominance) {
        this.probleme = probleme;
        this.strategie = strategie;
        this.dominance = dominance;
        this.n = probleme.getNbVilles();
        this.d = probleme.getMatriceDistances();
        this.borne = new BorneMST(d);
        this.tous = (1L << n) - 1;
        this.suffixe = new int[Math.max(n, 1)];
    }

    public void setMaxNoeudsMemoire(int m) {
        this.maxNoeudsMemoire = m;
    }

    /**
     * Active (par défaut) ou désactive la borne supérieure initiale (glouton + 2-opt
     * depuis chaque ville). Désactivée, seule la complétion gloutonne des noeuds
     * développés alimente la borne supérieure : utile pour comparer les stratégies.
     */
    public void setSolutionInitiale(boolean actif) {
        this.solutionInitiale = actif;
    }

    public Resultat rechercher(long limiteMillis) {

        Resultat res = new Resultat();
        res.algorithme = "B&B-" + strategie + (dominance ? "+dom" : "") + (solutionInitiale ? "" : "-sansUB0");
        res.n = n;

        if (n == 0) {
            res.statut = "VIDE";
            return res;
        }

        long debut = System.nanoTime();
        finNanos = debut + limiteMillis * 1_000_000L;
        tempsEcoule = false;
        memoireEpuisee = false;
        developpes = 0;
        generes = 0;
        ub = Double.POSITIVE_INFINITY;
        meilleurChemin = null;
        dominanceTable = dominance ? new TableEtats(1 << 16, 1 << 23) : null;

        // 1) Borne supérieure initiale : glouton + 2-opt depuis chaque ville.
        if (solutionInitiale) {
            calculerSolutionInitiale();
        }

        // 2) Racines (une par ville de départ) avec leur borne inférieure.
        List<Noeud> racines = new ArrayList<>();
        double minRacines = Double.POSITIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            Noeud r = Noeud.racine(i);
            r.setEvaluation(borne.borne(i, tous & ~(1L << i)));
            minRacines = Math.min(minRacines, r.getEvaluation());
            racines.add(r);
        }
        generes += n;
        double borneGlobale = minRacines;

        try {
            switch (strategie) {
                case PROFONDEUR:
                case PROFONDEUR_TRIEE:
                    if (strategie == Strategie.PROFONDEUR_TRIEE) {
                        racines.sort(Comparator.comparingDouble(Noeud::getEvaluation));
                    }
                    for (Noeud r : racines) {
                        if (arret()) {
                            break;
                        }
                        dfs(r);
                    }
                    break;
                case MEILLEUR_D_ABORD:
                    borneGlobale = meilleurDAbord(racines, minRacines);
                    break;
                case LARGEUR:
                    largeur(racines);
                    break;
            }
        } catch (OutOfMemoryError e) {
            memoireEpuisee = true;
        }

        res.tempsSec = (System.nanoTime() - debut) / 1e9;
        res.noeudsDeveloppes = developpes;
        res.noeudsGeneres = generes;

        if (meilleurChemin != null) {
            res.chemin = meilleurChemin;
            res.cout = ub;
        }

        if (tempsEcoule) {
            res.statut = "TEMPS";
            res.borneInferieure = borneGlobale;
        } else if (memoireEpuisee) {
            res.statut = "MEMOIRE";
            res.borneInferieure = borneGlobale;
        } else {
            res.statut = "OPTIMAL";
            res.optimal = true;
            res.borneInferieure = ub;
        }
        return res;
    }

    // ------------------------------------------------------------------
    // Exploration
    // ------------------------------------------------------------------

    private boolean arret() {
        if (tempsEcoule || memoireEpuisee) {
            return true;
        }
        if (System.nanoTime() >= finNanos) {
            tempsEcoule = true;
            return true;
        }
        return false;
    }

    /**
     * Traitement d'un noeud : élagage par la borne, dominance, solution
     * réalisable (glouton). Retourne true si le noeud doit être développé.
     */
    private boolean traiter(Noeud noeud) {

        if (noeud.getEvaluation() >= ub - EPS) {
            return false;
        }

        if (dominanceTable != null) {
            double deja = dominanceTable.get(noeud.cle());
            if (!Double.isNaN(deja) && deja <= noeud.getCoutTotal() + EPS) {
                return false;
            }
            dominanceTable.put(noeud.cle(), noeud.getCoutTotal());
        }

        developpes++;

        if (noeud.estTerminal(n)) {
            majSolution(noeud.getCheminIndices(), noeud.getCoutTotal());
            return false;
        }

        // Solution réalisable pour ce noeud : complétion par plus proche voisin.
        double coutGlouton = completerGlouton(noeud);
        if (coutGlouton < ub - EPS) {
            int[] prefixe = noeud.getCheminIndices();
            int[] complet = Arrays.copyOf(prefixe, n);
            System.arraycopy(suffixe, 0, complet, prefixe.length, n - prefixe.length);
            majSolution(complet, coutGlouton);
        }

        return noeud.getEvaluation() < ub - EPS;
    }

    /** Génère les fils d'un noeud, avec leur borne inférieure. */
    private List<Noeud> fils(Noeud noeud) {

        List<Noeud> liste = new ArrayList<>(n);
        int ville = noeud.getIndiceVille();
        long restantes = tous & ~noeud.getMasque();

        for (long m = restantes; m != 0; m &= (m - 1)) {
            int j = Long.numberOfTrailingZeros(m);
            Noeud f = noeud.successeur(j, d[ville][j]);
            f.setEvaluation(f.getCoutTotal() + borne.borne(j, restantes & ~(1L << j)));
            liste.add(f);
        }
        generes += liste.size();
        return liste;
    }

    private void dfs(Noeud noeud) {

        if (arret()) {
            return;
        }

        if (!traiter(noeud)) {
            return;
        }

        List<Noeud> enfants = fils(noeud);

        if (strategie == Strategie.PROFONDEUR_TRIEE) {
            enfants.sort(Comparator.comparingDouble(Noeud::getEvaluation));
        }

        for (Noeud f : enfants) {
            if (tempsEcoule || memoireEpuisee) {
                return;
            }
            // ub a pu baisser depuis la génération du fils
            if (f.getEvaluation() < ub - EPS) {
                dfs(f);
            }
        }
    }

    /** Retourne la meilleure borne inférieure globale à l'arrêt. */
    private double meilleurDAbord(List<Noeud> racines, double minRacines) {

        PriorityQueue<Noeud> file = new PriorityQueue<>(
                Comparator.comparingDouble(Noeud::getEvaluation)
                        .thenComparing(Comparator.comparingInt(Noeud::getProfondeur).reversed()));
        file.addAll(racines);

        double borneGlobale = minRacines;

        while (!file.isEmpty()) {

            if (arret()) {
                break;
            }

            Noeud noeud = file.poll();
            borneGlobale = noeud.getEvaluation();

            // La file est triée : tous les autres noeuds sont aussi >= ub.
            if (noeud.getEvaluation() >= ub - EPS) {
                file.clear();
                break;
            }

            if (traiter(noeud)) {
                for (Noeud f : fils(noeud)) {
                    if (f.getEvaluation() < ub - EPS) {
                        file.add(f);
                    }
                }
                if (file.size() > maxNoeudsMemoire) {
                    memoireEpuisee = true;
                    break;
                }
            }
        }

        return Math.min(borneGlobale, ub);
    }

    private void largeur(List<Noeud> racines) {

        java.util.ArrayDeque<Noeud> file = new java.util.ArrayDeque<>(racines);

        while (!file.isEmpty()) {

            if (arret()) {
                return;
            }

            Noeud noeud = file.pollFirst();

            if (traiter(noeud)) {
                for (Noeud f : fils(noeud)) {
                    if (f.getEvaluation() < ub - EPS) {
                        file.addLast(f);
                    }
                }
                if (file.size() > maxNoeudsMemoire) {
                    memoireEpuisee = true;
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Solutions réalisables
    // ------------------------------------------------------------------

    private void majSolution(int[] chemin, double cout) {
        if (cout < ub - EPS) {
            ub = cout;
            meilleurChemin = chemin.clone();
        }
    }

    /**
     * Complète le chemin partiel du noeud par plus proche voisin.
     * L'ordre des villes ajoutées est écrit dans "suffixe" ; retourne le coût total.
     */
    private double completerGlouton(Noeud noeud) {

        long visitees = noeud.getMasque();
        int courante = noeud.getIndiceVille();
        double cout = noeud.getCoutTotal();
        int k = 0;
        int restant = n - noeud.getProfondeur();

        while (restant-- > 0) {

            int meilleur = -1;
            double dMin = Double.POSITIVE_INFINITY;

            for (long m = tous & ~visitees; m != 0; m &= (m - 1)) {
                int j = Long.numberOfTrailingZeros(m);
                if (d[courante][j] < dMin) {
                    dMin = d[courante][j];
                    meilleur = j;
                }
            }

            cout += dMin;
            courante = meilleur;
            visitees |= (1L << meilleur);
            suffixe[k++] = meilleur;
        }
        return cout;
    }

    /** Glouton depuis chaque ville de départ, amélioré par 2-opt : borne supérieure initiale. */
    private void calculerSolutionInitiale() {
        for (int s = 0; s < n; s++) {
            if (arret()) return;
            Noeud r = Noeud.racine(s);
            double c = completerGlouton(r);
            int[] chemin = new int[n];
            chemin[0] = s;
            System.arraycopy(suffixe, 0, chemin, 1, n - 1);
            c = deuxOpt(chemin);
            majSolution(chemin, c);
        }
    }

    /** 2-opt pour un chemin ouvert (inversion d'un segment, extrémités libres). */
    private double deuxOpt(int[] p) {

        boolean ameliore = true;

        while (ameliore) {
            ameliore = false;
            for (int i = 0; i < n - 1; i++) {
                for (int j = i + 1; j < n; j++) {

                    double avant = (i > 0 ? d[p[i - 1]][p[i]] : 0)
                            + (j < n - 1 ? d[p[j]][p[j + 1]] : 0);
                    double apres = (i > 0 ? d[p[i - 1]][p[j]] : 0)
                            + (j < n - 1 ? d[p[i]][p[j + 1]] : 0);

                    if (apres < avant - EPS) {
                        for (int a = i, b = j; a < b; a++, b--) {
                            int tmp = p[a];
                            p[a] = p[b];
                            p[b] = tmp;
                        }
                        ameliore = true;
                    }
                }
            }
        }

        double c = 0;
        for (int i = 0; i + 1 < n; i++) {
            c += d[p[i]][p[i + 1]];
        }
        return c;
    }
}
