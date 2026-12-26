/**
 * Borne inférieure du coût restant, basée sur l'arbre couvrant de poids
 * minimum (MST) des villes non visitées.
 *
 *   h(n) = distance minimale (ville courante -> une ville restante)
 *        + coût du MST des villes restantes.
 *
 * Admissible : la fin du chemin (courante -> r1 -> ... -> rk) est un arbre
 * couvrant de {courante} U restantes ; en retirant la ville courante on obtient
 * un chemin (donc un arbre couvrant) des villes restantes de coût >= MST, et
 * la première arête coûte >= la distance minimale.
 * Consistante : h(n) <= d(n,n') + h(n') (raccorder la ville choisie au MST restant forme un arbre couvrant),
 * donc A* n'a jamais besoin de ré-ouvrir un état.
 *
 * Le MST est calculé avec l'algorithme de Prim en O(k^2) directement sur la
 * matrice de distances (plus rapide que Kruskal ici : pas de construction ni
 * de tri de la liste des arêtes à chaque évaluation). Le résultat est
 * identique à celui de Kruskal.java fourni (voir Verification.java).
 */
public class BorneMST {

    private final double[][] d;
    private final int[] idx;
    private final int[] reste;
    private final double[] cle;

    public BorneMST(double[][] distances) {
        this.d = distances;
        int n = distances.length;
        this.idx = new int[n];
        this.reste = new int[n];
        this.cle = new double[n];
    }

    /** Coût du MST de l'ensemble de villes décrit par le masque. */
    public double mst(long masque) {

        int k = 0;
        for (long m = masque; m != 0; m &= (m - 1)) {
            idx[k++] = Long.numberOfTrailingZeros(m);
        }

        if (k <= 1) {
            return 0.0;
        }

        // Prim : on démarre de idx[0] ; cle[i] = distance de idx[i] à l'arbre.
        int nbReste = k - 1;
        for (int i = 1; i < k; i++) {
            reste[i - 1] = i;
            cle[i] = d[idx[0]][idx[i]];
        }

        double total = 0.0;

        while (nbReste > 0) {

            int meilleurPos = 0;
            double meilleur = cle[reste[0]];

            for (int p = 1; p < nbReste; p++) {
                double c = cle[reste[p]];
                if (c < meilleur) {
                    meilleur = c;
                    meilleurPos = p;
                }
            }

            int ajoute = reste[meilleurPos];
            total += meilleur;

            reste[meilleurPos] = reste[--nbReste];

            int va = idx[ajoute];
            for (int p = 0; p < nbReste; p++) {
                int i = reste[p];
                double c = d[va][idx[i]];
                if (c < cle[i]) {
                    cle[i] = c;
                }
            }
        }

        return total;
    }

    /**
     * Borne inférieure du coût pour visiter toutes les villes du masque
     * "restantes" en partant de la ville "courante".
     */
    public double borne(int courante, long restantes) {

        if (restantes == 0) {
            return 0.0;
        }

        double distanceMin = Double.POSITIVE_INFINITY;
        for (long m = restantes; m != 0; m &= (m - 1)) {
            int r = Long.numberOfTrailingZeros(m);
            if (d[courante][r] < distanceMin) {
                distanceMin = d[courante][r];
            }
        }

        return distanceMin + mst(restantes);
    }
}
