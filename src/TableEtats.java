/**
 * Table de hachage (clé long -> valeur double) à adressage ouvert.
 * Sert à mémoriser le meilleur coût g connu pour chaque état
 * (ensemble de villes visitées, ville courante).
 *
 * Une HashMap<String, Double> (version précédente) coûte plus de 100 octets
 * par état ; ici 16 octets par case, sans objets : on peut stocker beaucoup
 * plus d'états en mémoire.
 */
public class TableEtats {

    private static final long VIDE = -1L;

    private long[] cles;
    private double[] valeurs;
    private int taille = 0;
    private final int capaciteMax;
    private boolean pleine = false;

    /** @param capaciteMax nombre maximal de cases (puissance de 2) */
    public TableEtats(int capaciteInitiale, int capaciteMax) {
        int c = 16;
        while (c < capaciteInitiale) {
            c <<= 1;
        }
        this.capaciteMax = Math.max(c, Integer.highestOneBit(capaciteMax));
        this.cles = new long[c];
        this.valeurs = new double[c];
        java.util.Arrays.fill(cles, VIDE);
    }

    private static int hachage(long k) {
        k ^= (k >>> 33);
        k *= 0xff51afd7ed558ccdL;
        k ^= (k >>> 33);
        k *= 0xc4ceb9fe1a85ec53L;
        k ^= (k >>> 33);
        return (int) k;
    }

    /** Valeur associée à la clé, ou NaN si absente. */
    public double get(long cle) {
        int mask = cles.length - 1;
        int i = hachage(cle) & mask;
        while (cles[i] != VIDE) {
            if (cles[i] == cle) {
                return valeurs[i];
            }
            i = (i + 1) & mask;
        }
        return Double.NaN;
    }

    /** Ajoute / remplace. Retourne false si la table est pleine (rien n'est stocké). */
    public boolean put(long cle, double valeur) {
        int mask = cles.length - 1;
        int i = hachage(cle) & mask;
        while (cles[i] != VIDE) {
            if (cles[i] == cle) {
                valeurs[i] = valeur;
                return true;
            }
            i = (i + 1) & mask;
        }
        if ((taille + 1) * 2 > cles.length) {
            if (cles.length >= capaciteMax) {
                pleine = true;
                return false;
            }
            agrandir();
            return put(cle, valeur);
        }
        cles[i] = cle;
        valeurs[i] = valeur;
        taille++;
        return true;
    }

    private void agrandir() {
        long[] anciennesCles = cles;
        double[] anciennesValeurs = valeurs;
        cles = new long[anciennesCles.length * 2];
        valeurs = new double[cles.length];
        java.util.Arrays.fill(cles, VIDE);
        taille = 0;
        for (int i = 0; i < anciennesCles.length; i++) {
            if (anciennesCles[i] != VIDE) {
                put(anciennesCles[i], anciennesValeurs[i]);
            }
        }
    }

    public int taille() {
        return taille;
    }

    public boolean estPleine() {
        return pleine;
    }
}
