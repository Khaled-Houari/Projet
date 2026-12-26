import java.io.PrintWriter;
import java.io.IOException;
import java.util.Locale;

/** Protocole de Q5 : une chauffe, cinq passages en alternant l'ordre des solveurs. */
public class Mesures {
    public static void main(String[] args) throws IOException {
        Locale.setDefault(Locale.US);
        ProblemeRoadTrip complet = new ProblemeRoadTrip();
        if (!complet.chargerVilles("us_capitals.txt")) throw new IOException("Données manquantes");
        try (PrintWriter sortie = new PrintWriter("mesures.csv", "UTF-8")) {
            sortie.println("essai;n;algorithme;temps_ms;noeuds;cout");
            for (int essai = 0; essai <= 5; essai++) {
                for (int n = 5; n <= 30; n += 5) {
                    ProblemeRoadTrip p = complet.sousProbleme(n);
                    double premier = Double.NaN;
                    for (int i = 0; i < 2; i++) {
                        Resultat r = (essai + i) % 2 == 0
                                ? new RechercheAStar(p).rechercher(900_000)
                                : new RechercheBranchAndBound(p,
                                    RechercheBranchAndBound.Strategie.PROFONDEUR_TRIEE, false)
                                    .rechercher(900_000);
                        if (!r.optimal || !Verification.cheminValide(r.chemin, n)
                                || Math.abs(Verification.coutChemin(r.chemin, p.getMatriceDistances()) - r.cout) > 1e-6
                                || (i == 1 && Math.abs(premier - r.cout) > 1e-6))
                            throw new AssertionError(r.algorithme + " sur L(" + n + ") : " + r.statut);
                        premier = r.cout;
                        if (essai > 0) sortie.printf("%d;%d;%s;%.6f;%d;%.9f%n",
                                essai, n, r.algorithme, 1000*r.tempsSec, r.noeudsDeveloppes, r.cout);
                    }
                }
            }
            if (sortie.checkError()) throw new IOException("Erreur d'écriture");
        }
    }
}
