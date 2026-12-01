package model;

/**
 * Class Laboratorium yang mewarisi {@link Room}.
 * Rute dan posisi peta otomatis mengikuti gedung induknya.
 */
public class Laboratory extends Room {

    public Laboratory(String id, String name, String description, String buildingId) {
        super(id, name, description, buildingId, RoomType.LABORATORY);
    }

    @Override
    public String getLocationInfo() {
        String desc = getDescription();
        String base = "Laboratorium · Gedung " + getBuildingId();
        return desc.isEmpty() ? base : base + " · " + desc;
    }
}
