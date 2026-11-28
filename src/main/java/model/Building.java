package model;

/**
 * Class Gedung (Pemilik: A1).
 */
public class Building extends Location {
    private final int floors;

    public Building(String id, String name, String description, int floors) {
        super(id, name, description);
        if (floors < 1) {
            throw new IllegalArgumentException("Jumlah lantai gedung minimal 1.");
        }
        this.floors = floors;
    }

    public int getFloors() {
        return floors;
    }

    @Override
    public String getLocationInfo() {
        String desc = getDescription();
        return desc.isEmpty()
                ? "Gedung · " + floors + " lantai"
                : "Gedung · " + floors + " lantai · " + desc;
    }
}