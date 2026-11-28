package manager;

import model.Location;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

/**
 * Class LocationManager (Pemilik: A1).
 */
public class LocationManager {
    private final LinkedHashMap<String, Location> locations = new LinkedHashMap<>();

    public LocationManager() {
    }

    /**
     * Tambah lokasi. IAE jika null atau ID sudah ada.
     */
    public void addLocation(Location location) {
        if (location == null) {
            throw new IllegalArgumentException("Lokasi tidak boleh null.");
        }
        if (locations.containsKey(location.getId())) {
            throw new IllegalArgumentException("Lokasi dengan ID " + location.getId() + " sudah ada.");
        }
        locations.put(location.getId(), location);
    }

    /**
     * Update lokasi yang ada. NoSuchElementException jika ID tidak ada.
     */
    public void updateLocation(Location location) {
        if (location == null) {
            throw new IllegalArgumentException("Lokasi tidak boleh null.");
        }
        Location current = locations.get(location.getId());
        if (current == null) {
            throw new NoSuchElementException("Lokasi dengan ID " + location.getId() + " tidak ditemukan.");
        }
        current.setName(location.getName());
        current.setDescription(location.getDescription());
    }

    /**
     * Remove lokasi. true jika terhapus, false jika tidak ada.
     */
    public boolean removeLocation(String id) {
        if (id == null) {
            return false;
        }
        return locations.remove(id) != null;
    }

    /**
     * FindById. Kosong (Optional.empty()) jika null/tidak ada.
     */
    public Optional<Location> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(locations.get(id));
    }

    /**
     * GetAllLocations. Salinan tak bisa diubah, urutan penambahan.
     */
    public List<Location> getAllLocations() {
        return Collections.unmodifiableList(new ArrayList<>(locations.values()));
    }
}