# Projet - Recherche informée : « Un sacré voyage »

Chemin Hamiltonien ouvert de coût minimal sur les capitales des états américains
(départ et arrivée libres), résolu avec : DFS (Q2), A* + heuristique MST (Q3),
branch-and-bound (Q4) et comparaison des deux derniers (Q5).

## Prérequis

JDK 11 ou plus (testé avec JDK 21). Aucune bibliothèque externe.

## Structure

```
us_capitals.txt                  données (id, x, y)
src/Ville.java                   une capitale + distance euclidienne
src/ProblemeRoadTrip.java        chargement du fichier, matrice des distances, sous-problème L(n)
src/Noeud.java                   état de la recherche (ville, villes visitées en masque binaire, coût, parent)
src/RechercheDFS.java            Q2 : parcours en profondeur
src/BorneMST.java                borne inférieure : raccordement minimal + MST (Prim)
src/RechercheAStar.java          Q3 : A*
src/RechercheBranchAndBound.java Q4 : branch-and-bound (4 stratégies d'exploration)
src/Kruskal.java, Edge.java      MST fourni (utilisé dans Verification pour valider Prim)
src/TableEtats.java              table de hachage (état -> meilleur coût), sans objets
src/Resultat.java                solution + statistiques d'une exécution
src/Verification.java            tests : A* et B&B == programmation dynamique (Held-Karp)
src/Main.java                    point d'entrée
resultats.csv                    résultats de Q5 (généré par le mode bench)
```

## Compiler

Depuis la racine du projet (le dossier qui contient `us_capitals.txt`) :

```
javac -encoding UTF-8 -d bin src/*.java
```

## Exécuter

Toujours depuis la racine du projet :

```
java -cp bin Main                            # démonstration : Q2 (DFS), Q3 (A*, 10 villes), Q4 (B&B, 10 villes)
java -cp bin Main dfs                        # Q2 : DFS sur les 48 villes
java -cp bin Main astar 30 900               # Q3 : A* sur L(30), limite 900 s
java -cp bin Main bnb 30 PROFONDEUR_TRIEE 900        # Q4 : B&B (PROFONDEUR | PROFONDEUR_TRIEE | MEILLEUR_D_ABORD | LARGEUR)
java -cp bin Main bnb 30 PROFONDEUR_TRIEE 900 dom    # idem avec élagage par dominance
java -cp bin Main strategies 30 60           # Q4 : comparaison des stratégies sur L(30), limite 60 s
java -cp bin Main bench 900 5,10,15,20,25,30 # Q5 : A* vs B&B, limite 15 min, écrit resultats.csv
java -Xmx2g -cp bin Verification             # tests de cohérence (quelques secondes)
```

Si le fichier de données est ailleurs : `java -Dfichier=chemin/us_capitals.txt -cp bin Main`.
Pour de grosses instances (A* sur plus de 40 villes), augmenter le tas : `java -Xmx4g -cp bin Main ...`.

## Reproduire les tableaux du rapport

Sous PowerShell, depuis le dossier contenant ce README, avec un JDK 21 installé :

```powershell
New-Item -ItemType Directory -Force bin | Out-Null
$sources = (Get-ChildItem src -Filter *.java).FullName
javac -encoding UTF-8 -d bin $sources
java -Xmx1g -cp bin Verification
java -Xmx1g -cp bin Main strategies 25 60
java -Xmx1g -cp bin Main bench 900 "5,10,15,20,25,30"
java -Xmx1g -cp bin Mesures
```

- Q4 : comparer la sortie du mode `strategies` à `strategies.txt`. Les 16 configurations combinent quatre ordres, deux choix de borne initiale et deux choix de dominance.
- Q5 : `bench` remplace `resultats.csv` (une exécution, secondes, chemins et bornes). `Mesures` remplace `mesures.csv` (temps en millisecondes après un passage de chauffe, cinq répétitions dans la même JVM, ordre alterné). Regrouper par n et algorithme puis retenir la troisième durée triée. Les chronos varient selon la machine et la JVM.
- Le temps couvre la recherche, y compris le glouton initial, hors lecture et matrice des distances. La limite est vérifiée entre les développements. Un arrêt TEMPS ou MEMOIRE ne certifie pas l’optimalité. En l’absence de chemin, le gap reste vide. Si aucun optimum n’est prouvé, le programme utilise la meilleure borne inférieure disponible comme référence et donne une majoration du gap si elle est positive.
- `Etat.java` encode les visites sur 58 bits et la position sur 6 bits. Les identifiants affichés proviennent du fichier. Les coordonnées décimales utilisent un point. Chaque ligne non vide contient un identifiant entier unique et deux coordonnées.
- `Verification` contrôle le DFS, la cohérence de h sur L(10), Prim contre Kruskal, puis les chemins et les coûts de six solveurs contre Held–Karp sur 28 instances. Le programme retourne un code non nul en cas d'échec.
