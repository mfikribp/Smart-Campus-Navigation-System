package model;

/**
 * Class Gedung (Pemilik: A1).
 */
public class Building extends Location {
    private final int floors;

    public Building(String id, String name, String description, int floors) {
        super(id, name, description);
        this.floors = floors;
    }

    public int getFloors() {
        return floors;
    }

    @Override
    public String getLocationInfo() {
        return "Gedung: " + name + ", " + floors + " lantai. " + (description != null ? description : "");
    }
}