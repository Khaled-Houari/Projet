import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Instance du problème : la liste des villes et la matrice des distances.
 *
 * Les algorithmes travaillent sur des INDICES de villes (0..n-1, position dans
 * la liste) et non sur les identifiants du fichier : c'est ce qui permet
 * d'utiliser un masque binaire (long) pour l'ensemble des villes visitées.
 * La matrice de distances est précalculée une fois pour toutes.
 */
public class ProblemeRoadTrip {

    /** La clé réserve six bits à la ville courante. */
    public static final int NB_VILLES_MAX = 58;

    private List<Ville> villes;
    private double[][] dist;

    public ProblemeRoadTrip() {
        villes = new ArrayList<>();
        dist = new double[0][0];
    }

    /**
     * Charge les villes depuis le fichier. Le fichier est cherché tel quel,
     * puis dans le dossier parent et dans src/.. (pratique selon l'endroit
     * d'où on lance le programme).
     *
     * @return true si le fichier a été lu
     */
    public boolean chargerVilles(String nomFichier) {

        File fichier = trouverFichier(nomFichier);
        if (fichier == null) return false;
        List<Ville> lues = new ArrayList<>();
        java.util.Set<Integer> ids = new java.util.HashSet<>();
        try (Scanner scanner = new Scanner(fichier, "UTF-8")) {
            int ligne = 0;
            while (scanner.hasNextLine()) {
                ligne++;
                String texte = scanner.nextLine().trim();
                if (texte.isEmpty()) continue;
                String[] champs = texte.split("\\s+");
                if (champs.length != 3) throw new IllegalArgumentException("Ligne " + ligne);
                int id = Integer.parseInt(champs[0]);
                double x = Double.parseDouble(champs[1]);
                double y = Double.parseDouble(champs[2]);
                if (!ids.add(id) || !Double.isFinite(x) || !Double.isFinite(y))
                    throw new IllegalArgumentException("Doublon ou coordonnée invalide ligne " + ligne);
                lues.add(new Ville(id, x, y));
            }
            if (lues.isEmpty() || scanner.ioException() != null) return false;
            setVilles(lues);
            return true;
        } catch (FileNotFoundException | IllegalArgumentException e) {
            System.err.println("Lecture impossible : " + e.getMessage());
            return false;
        }
    }

    private File trouverFichier(String nom) {
        String[] candidats = {nom, "../" + nom, "src/../" + nom, "../../" + nom};
        for (String c : candidats) {
            File f = new File(c);
            if (f.isFile() && f.length() > 0) {
                return f;
            }
        }
        return null;
    }

    private void calculerDistances() {
        int n = villes.size();
        dist = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                dist[i][j] = villes.get(i).distance(villes.get(j));
            }
        }
    }

    /** Sous-problème formé des n premières villes du fichier : L(n). */
    public ProblemeRoadTrip sousProbleme(int n) {
        if (n < 1 || n > villes.size()) throw new IllegalArgumentException("Taille de préfixe invalide : " + n);
        ProblemeRoadTrip p = new ProblemeRoadTrip();
        p.setVilles(villes.subList(0, n));
        return p;
    }

    public void setVilles(List<Ville> nouvellesVilles) {
        if (nouvellesVilles.size() > NB_VILLES_MAX) throw new IllegalArgumentException("Maximum 58 villes");
        villes = new ArrayList<>(nouvellesVilles);
        calculerDistances();
    }

    public List<Ville> getVilles() {
        return java.util.Collections.unmodifiableList(villes);
    }

    public int getNbVilles() {
        return villes.size();
    }

    /** Distance entre les villes d'indices i et j. */
    public double distance(int i, int j) {
        return dist[i][j];
    }

    public double[][] getMatriceDistances() {
        return dist;
    }

    public double calculerDistance(Ville v1, Ville v2) {
        return v1.distance(v2);
    }

    public void afficherVilles() {
        for (Ville ville : villes) {
            System.out.println(ville);
        }
    }
}
