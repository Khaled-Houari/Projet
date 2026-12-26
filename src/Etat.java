/** État immuable du TP. L'historique et le coût appartiennent au noeud. */
public class Etat {
    protected final int indiceVille;
    protected final long masque;

    protected Etat(int indiceVille, long masque) {
        if (indiceVille < 0 || indiceVille >= ProblemeRoadTrip.NB_VILLES_MAX
                || (masque & (1L << indiceVille)) == 0) {
            throw new IllegalArgumentException("Ville courante invalide");
        }
        this.indiceVille = indiceVille;
        this.masque = masque;
    }

    public int getIndiceVille() { return indiceVille; }
    public long getMasque() { return masque; }
    public boolean estVisitee(int j) { return (masque & (1L << j)) != 0; }

    /** 58 bits de masque et 6 bits de position. La sentinelle -1 est impossible. */
    public long cle() { return (masque << 6) | indiceVille; }
}
