/**
 * Recherche non informée : parcours en profondeur (DFS).
 *
 * On part de la première ville du fichier et, à chaque étape, on essaie les
 * villes non visitées dans l'ordre du fichier. Le graphe étant complet, la
 * première feuille atteinte est une solution réalisable (aucun retour arrière
 * n'est nécessaire) ; elle n'a aucune raison d'être bonne.
 */
public class RechercheDFS {

    private final ProblemeRoadTrip probleme;
    private long nbNoeuds;

    public RechercheDFS(ProblemeRoadTrip probleme) {
        this.probleme = probleme;
    }

    public Resultat rechercher() {

        Resultat res = new Resultat();
        res.algorithme = "DFS";
        res.n = probleme.getNbVilles();

        if (res.n == 0) {
            res.statut = "VIDE";
            return res;
        }

        long debut = System.nanoTime();
        nbNoeuds = 0;

        Noeud solution = dfs(Noeud.racine(0));

        res.tempsSec = (System.nanoTime() - debut) / 1e9;
        res.noeudsDeveloppes = nbNoeuds;

        if (solution != null) {
            res.chemin = solution.getCheminIndices();
            res.cout = solution.getCoutTotal();
            res.statut = "REALISABLE";
        } else {
            res.statut = "AUCUNE";
        }
        return res;
    }

    private Noeud dfs(Noeud noeud) {

        nbNoeuds++;

        if (noeud.estTerminal(probleme.getNbVilles())) {
            return noeud;
        }

        for (int j = 0; j < probleme.getNbVilles(); j++) {

            if (!noeud.estVisitee(j)) {

                Noeud fils = noeud.successeur(
                        j, probleme.distance(noeud.getIndiceVille(), j));

                Noeud resultat = dfs(fils);

                if (resultat != null) {
                    return resultat;
                }
            }
        }

        return null;
    }
}
