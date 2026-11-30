package navigation;

/**
 * Moda perjalanan. Jalan kaki boleh lewat jalan aspal dan jalur setapak,
 * kendaraan hanya boleh lewat jalan aspal.
 */
public enum TravelMode {
    WALK("Jalan kaki", 5.0),
    VEHICLE("Kendaraan", 20.0);

    private final String label;
    private final double speedKmh;

    TravelMode(String label, double speedKmh) {
        this.label = label;
        this.speedKmh = speedKmh;
    }

    public String getLabel() {
        return label;
    }

    /** Kecepatan rata-rata untuk perkiraan waktu, dalam meter per menit. */
    public double metersPerMinute() {
        return speedKmh * 1000.0 / 60.0;
    }
}