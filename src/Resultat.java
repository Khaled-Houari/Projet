import java.util.List;

/** Résultat d'une exécution d'un algorithme (solution + statistiques). */
public class Resultat {

    public String algorithme = "";
    public int n;
    public double cout = Double.NaN;       // coût de la meilleure solution trouvée
    public int[] chemin = null;            // indices des villes dans l'ordre de visite
    public boolean optimal = false;        // optimalité prouvée
    public double borneInferieure = Double.NaN; // meilleure borne inférieure connue
    public double tempsSec = 0;
    public long noeudsDeveloppes = 0;
    public long noeudsGeneres = 0;
    public String statut = "";             // OPTIMAL, TEMPS, MEMOIRE, REALISABLE

    public boolean aSolution() {
        return chemin != null;
    }

    /** Chemin sous forme "1 -> 8 -> 9 -> ..." (identifiants du fichier). */
    public String cheminIds(List<Ville> villes) {
        if (chemin == null) {
            return "(aucune solution)";
        }
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < chemin.length; k++) {
            if (k > 0) {
                sb.append(" -> ");
            }
            sb.append(villes.get(chemin[k]).getId());
        }
        return sb.toString();
    }

    /** Ecart d'optimalité (en %) par rapport à une référence. */
    public double gapPourcent(double reference) {
        if (aSolution() && reference == 0 && cout == 0) return 0;
        if (!aSolution() || Double.isNaN(reference) || reference <= 0) {
            return Double.NaN;
        }
        return 100.0 * Math.max(0, cout - reference) / reference;
    }
}
