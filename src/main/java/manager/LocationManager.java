package manager;

import model.Location;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
     * Tambah lokasi. IAE jika id null/spasi atau ID sudah ada.
     */
    public void addLocation(Location location) {
        if (location == null || location.getId().trim().isEmpty()) {
            throw new IllegalArgumentException("ID lokasi tidak boleh kosong atau hanya spasi.");
        }
        if (location.getName() == null || location.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Nama lokasi tidak boleh kosong.");
        }
        if (locations.containsKey(location.getId())) {
            throw new IllegalArgumentException("ID " + location.getId() + " sudah ada.");
        }
        locations.put(location.getId(), location);
    }

    /**
     * Update lokasi yang ada. NoSuchElementException jika ID tidak ada.
     */
    public void updateLocation(Location location) {
        Location current = locations.get(location.getId());
        if (current == null) {
            throw new NoSuchElementException("ID " + location.getId() + " tidak ditemukan.");
        }
        current.setName(location.getName());
        current.setDescription(location.getDescription());
    }

    /**
     * Remove lokasi. true jika terhapus, false jika tidak ada.
     */
    public boolean removeLocation(String id) {
        if (!locations.containsKey(id)) {
            return false;
        }
        locations.remove(id);
        return true;
    }

    /**
     * FindById. Kosong (Optional.empty()) jika null/tidak ada.
     */
    public Optional<Location> findById(String id) {
        return locations.containsKey(id) ? Optional.of(locations.get(id)) : Optional.empty();
    }

    /**
     * GetAllLocations. Salinan tak bisa diubah.
     */
    public List<Location> getAllLocations() {
        return new ArrayList<>(locations.values());
    }
}