package model;

import java.util.Objects;

/**
 * Class abstract dasar lokasi (Pemilik: A1).
 */
public abstract class Location {
    private final String id;
    private String name;
    private String description;

    protected Location(String id, String name, String description) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("ID lokasi tidak boleh kosong atau hanya spasi.");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama lokasi tidak boleh kosong atau hanya spasi.");
        }
        this.id = id.trim();
        this.name = name.trim();
        this.description = description != null ? description.trim() : "";
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Nama lokasi tidak boleh kosong atau hanya spasi.");
        }
        this.name = name.trim();
    }

    public void setDescription(String description) {
        this.description = description != null ? description.trim() : "";
    }

    public abstract String getLocationInfo();

    /**
     * Returns the node ID used to anchor this location on the campus map.
     * Subclasses inside a building override this to inherit their parent building's anchor.
     */
    public String getRouteAnchorId() {
        return id;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Location location = (Location) o;
        return Objects.equals(id, location.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
