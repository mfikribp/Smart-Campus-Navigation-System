package model;

/**
 * Class Ruang: kelas atau laboratorium (Pemilik: A1).
 */
public class Room extends Location {

    public enum Type { CLASSROOM, LABORATORY }
    public enum RoomType { CLASSROOM, LABORATORY }

    private final String buildingId;
    private final Type type;

    public Room(String id, String name, String description, String buildingId, RoomType type) {
        super(id, name, description);
        this.buildingId = buildingId;
        this.type = type == RoomType.LABORATORY ? Type.LABORATORY : Type.CLASSROOM;
    }

    public Room(String id, String name, String description, String buildingId, Type type) {
        super(id, name, description);
        this.buildingId = buildingId;
        this.type = type;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public Type getType() {
        return type;
    }

    @Override
    public String getLocationInfo() {
        String desc = getDescription() != null ? getDescription() : "";
        if (type == Type.CLASSROOM) {
            return "Ruang: " + getName() + ", tipe: CLASSROOM, gedung induk: " + buildingId;
        }
        return "Ruang: " + getName() + ", tipe: LABORATORY, gedung induk: " + buildingId;
    }
}