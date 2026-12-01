package model;

/**
 * Class Ruang Kelas Reguler yang mewarisi {@link Room}.
 * Rute dan posisi peta otomatis mengikuti gedung induknya.
 */
public class Classroom extends Room {

    public Classroom(String id, String name, String description, String buildingId) {
        super(id, name, description, buildingId, RoomType.CLASSROOM);
    }

    @Override
    public String getLocationInfo() {
        String desc = getDescription();
        String base = "Ruang Kelas · Gedung " + getBuildingId();
        return desc.isEmpty() ? base : base + " · " + desc;
    }
}
