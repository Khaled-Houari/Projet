/**
 * Une capitale d'état : identifiant du fichier + coordonnées (x, y).
 */
public class Ville {

    private final int id;
    private final double x;
    private final double y;

    public Ville(int id, double x, double y) {
        this.id = id;
        this.x = x;
        this.y = y;
    }

    public int getId() {
        return id;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    /** Distance euclidienne d(u,v) = sqrt((xu-xv)^2 + (yu-yv)^2). */
    public double distance(Ville autre) {
        double dx = this.x - autre.x;
        double dy = this.y - autre.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    @Override
    public String toString() {
        return "Ville " + id + " (" + x + ", " + y + ")";
    }
}
