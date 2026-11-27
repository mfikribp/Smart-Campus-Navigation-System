package model;

import java.util.EnumMap;

/**
 * Class Ruang dengan enum bersarang RoomType {CLASSROOM, LABORATORY} (Pemilik: A1).
 */
public class Room extends Location {
    public enum RoomType { CLASSROOM, LABORATORY }

    private final String buildingId;
    private final RoomType type;

    public Room(String id, String name, String description, String buildingId, RoomType type) {
        super(id, name, description);
        this.buildingId = buildingId;
        this.type = type;
    }

    public String getBuildingId() {
        return buildingId;
    }

    public RoomType getType() {
        return type;
    }

    @Override
    public String getLocationInfo() {
        return "Ruang: " + name + ", tipe: " + type + ", gedung induk: " + buildingId;
    }
}