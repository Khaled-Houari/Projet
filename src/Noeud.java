import java.util.ArrayList;
import java.util.List;

/**
 * Un état de la recherche (un noeud de l'arbre d'énumération).
 *
 * - indiceVille : ville où l'on se trouve
 * - masque      : ensemble des villes déjà visitées (bit i = ville d'indice i)
 * - cout        : g(n), distance déjà parcourue
 * - parent      : noeud précédent (le chemin est reconstruit à la demande,
 *                 on ne recopie donc pas la liste des villes à chaque noeud)
 * - evaluation  : f(n) = g(n) + h(n) pour A*, ou borne inférieure pour le
 *                 branch-and-bound (renseignée par l'algorithme).
 */
public class Noeud extends Etat {


    private final double cout;
    private final Noeud parent;
    private final int profondeur;
    private double evaluation;

    private Noeud(int indiceVille, long masque, double cout, Noeud parent, int profondeur) {
        super(indiceVille, masque);
        this.cout = cout;
        this.parent = parent;
        this.profondeur = profondeur;
    }

    /** Etat initial : on part de la ville i (départ libre), coût nul. */
    public static Noeud racine(int i) {
        return new Noeud(i, 1L << i, 0.0, null, 1);
    }

    /** Transition succ(s, a) : aller à la ville j (non visitée) à distance d. */
    public Noeud successeur(int j, double d) {
        if (estVisitee(j)) throw new IllegalArgumentException("Ville déjà visitée");
        return new Noeud(j, masque | (1L << j), cout + d, this, profondeur + 1);
    }

    public double getCoutTotal() {
        return cout;
    }

    public int getProfondeur() {
        return profondeur;
    }

    public double getEvaluation() {
        return evaluation;
    }

    public void setEvaluation(double evaluation) {
        this.evaluation = evaluation;
    }

    /** Test d'état terminal : les n villes ont été visitées. */
    public boolean estTerminal(int nombreVilles) {
        return profondeur == nombreVilles;
    }

    /** Chemin sous forme d'indices, du départ jusqu'à la ville courante. */
    public int[] getCheminIndices() {
        int[] chemin = new int[profondeur];
        Noeud courant = this;
        for (int k = profondeur - 1; k >= 0; k--) {
            chemin[k] = courant.indiceVille;
            courant = courant.parent;
        }
        return chemin;
    }

    /** Chemin sous forme de villes. */
    public List<Ville> getChemin(List<Ville> villes) {
        List<Ville> res = new ArrayList<>();
        for (int i : getCheminIndices()) {
            res.add(villes.get(i));
        }
        return res;
    }
}
