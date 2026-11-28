package manager;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import model.Building;
import model.Location;
import model.Room;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test LocationManager (Pemilik: A1).
 * Fixture data meniru PRD.md §9.
 */
public class LocationManagerTest {

    private LocationManager manager;

    @BeforeEach
    void setUp() {
        manager = new LocationManager();
    }

    @Test
    void s01_addValidLocation() {
        Location loc = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        manager.addLocation(loc);
        assertTrue(manager.findById("G01").isPresent());
        assertEquals("Gedung Rektorat", manager.findById("G01").get().getName());
    }

    @Test
    void s02_addDuplicateIdRejected() {
        Location loc1 = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        manager.addLocation(loc1);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> manager.addLocation(loc1));
        assertTrue(ex.getMessage().contains("G01"));
    }

    @Test
    void s03_updateLocation() {
        Location loc1 = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        manager.addLocation(loc1);
        Location loc2 = new Building("G01", "Gedung Rektorat Baru", "4 lantai", 4);
        manager.updateLocation(loc2);
        Optional<Location> opt = manager.findById("G01");
        assertTrue(opt.isPresent());
        assertEquals("Gedung Rektorat Baru", opt.get().getName());
    }

    @Test
    void s04_removeLocation() {
        Location loc = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        manager.addLocation(loc);
        assertTrue(manager.removeLocation("G01"));
        assertFalse(manager.findById("G01").isPresent());
        assertFalse(manager.removeLocation("G01"));
    }

    @Test
    void s05_findById() {
        Location loc = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        manager.addLocation(loc);
        Optional<Location> opt = manager.findById("G01");
        assertTrue(opt.isPresent());
        assertEquals(loc, opt.get());
    }

    @Test
    void x01_blankNameRejected() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> new Building("G01", "   ", "3 lantai", 3));
        assertTrue(ex.getMessage().contains("kosong"));
    }

    @Test
    void x02_updateUnknownId() {
        Location loc = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        NoSuchElementException ex = assertThrows(NoSuchElementException.class, () -> manager.updateLocation(loc));
        assertTrue(ex.getMessage().contains("tidak ditemukan"));
    }

    @Test
    void x03_removeUnknownReturnsFalse() {
        assertFalse(manager.removeLocation("G01"));
        assertFalse(manager.removeLocation(null));
    }

    @Test
    void x04_findByIdNullOrUnknownIsEmpty() {
        assertTrue(manager.findById("G99").isEmpty());
        assertTrue(manager.findById(null).isEmpty());
    }

    @Test
    void x05_orderFollowsInsertion() {
        Location loc1 = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        Location loc2 = new Building("G02", "Gedung Teknik", "4 lantai", 4);
        Location loc3 = new Building("G03", "Perpustakaan", "3 lantai", 3);
        manager.addLocation(loc1);
        manager.addLocation(loc2);
        manager.addLocation(loc3);
        List<Location> all = manager.getAllLocations();
        assertEquals(List.of(loc1, loc2, loc3), all);
        assertThrows(UnsupportedOperationException.class, () -> all.remove(0));
    }

    @Test
    void x06_polymorphicInfoDiffersByType() {
        Location loc1 = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        Location loc2 = new Room("R01", "Ruang Kelas A101", "Kelas", "G02", Room.RoomType.CLASSROOM);
        manager.addLocation(loc1);
        manager.addLocation(loc2);
        assertTrue(loc1.getLocationInfo().contains("3 lantai"));
        assertTrue(loc2.getLocationInfo().contains("G02"));
        assertNotEquals(loc1.getLocationInfo(), loc2.getLocationInfo());
    }
}
