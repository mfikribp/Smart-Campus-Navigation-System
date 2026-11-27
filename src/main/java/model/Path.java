package model;

/**
 * Class Path (Pemilik: A2).
 */
public class Path {
    private final String fromId;
    private final String toId;
    private final double distance;

    public Path(String fromId, String toId, double distance) {
        if (fromId == null || fromId.trim().isEmpty()) {
            throw new IllegalArgumentException("ID source tidak boleh kosong atau hanya spasi.");
        }
        if (toId == null || toId.trim().isEmpty() || fromId.equals(toId)) {
            throw new IllegalArgumentException("source dan target harus berbeda dan tidak sama.");
        }
        if (distance < 0 || Double.isNaN(distance) || Double.isInfinite(distance)) {
            throw new IllegalArgumentException("Jarak harus non-negatif dan valid (double).");
        }
        this.fromId = fromId;
        this.toId = toId;
        this.distance = distance;
    }

    public String getFromId() {
        return fromId;
    }

    public String getToId() {
        return toId;
    }

    public double getDistance() {
        return distance;
    }
}