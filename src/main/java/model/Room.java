package model;

/**
 * Class Ruang: kelas atau laboratorium (Pemilik: A1).
 */
public class Room extends Location {

    public enum RoomType { CLASSROOM, LABORATORY }

    private final String buildingId;
    private final RoomType type;

    public Room(String id, String name, String description, String buildingId, RoomType type) {
        super(id, name, description);
        if (buildingId == null || buildingId.trim().isEmpty()) {
            throw new IllegalArgumentException("ID gedung induk tidak boleh kosong.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Tipe ruangan tidak boleh kosong.");
        }
        this.buildingId = buildingId.trim();
        this.type = type;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public RoomType getType() {
        return type;
    }

    @Override
    public String getRouteAnchorId() {
        return buildingId;
    }

    @Override
    public String getLocationInfo() {
        String typeLabel = type == RoomType.LABORATORY ? "Laboratorium" : "Ruang Kelas";
        String desc = getDescription();
        String base = typeLabel + " · Gedung " + buildingId;
        return desc.isEmpty() ? base : base + " · " + desc;
    }
}