package manager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;

import java.util.Optional;
import java.util.List;
import java.util.NoSuchElementException;

import model.Building;
import model.Location;
import model.Room;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test LocationManager (Pemilik: A1).
 * Fixture data meniru PRD.md §9.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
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
    }

    @Test
    void s02_addDuplicateIdRejected() {
        Location loc1 = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        manager.addLocation(loc1);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> manager.addLocation(loc1));
        assertTrue(ex.getMessage().contains("sudah ada"));
    }

    @Test
    void s03_updateLocation() {
        Location loc1 = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        manager.addLocation(loc1);
        Location loc2 = new Building("G01", "Gedung Rektorat - baru", "3 lantai", 3);
        manager.updateLocation(loc2);
        Optional<Location> opt = manager.findById("G01");
        assertTrue(opt.isPresent());
        assertEquals("Gedung Rektorat - baru", opt.get().getName());
    }

    @Test
    void s04_removeLocation() {
        Location loc = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        manager.addLocation(loc);
        assertTrue(manager.removeLocation("G01"));
        assertFalse(manager.findById("G01").isPresent());
        assertFalse(manager.removeLocation("G01")); // tidak ada
    }

    @Test
    void s05_findByIdNullOrUnknownIsEmpty() {
        Optional<Location> opt = manager.findById("G01");
        assertTrue(opt.isEmpty());
    }

    @Test
    void x01_blankNameRejected() {
        Location loc = new Building("G01", "   ", "3 lantai", 3);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> manager.addLocation(loc));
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
    }

    @Test
    void x04_findByIdNullOrUnknownIsEmpty() {
        assertTrue(manager.findById("G01").isEmpty());
    }

    @Test
    void x05_orderFollowsInsertion() {
        Location loc1 = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        Location loc2 = new Building("G02", "Gedung Teknik", "4 lantai", 4);
        Location loc3 = new Building("G03", "Perpustakaan", "3 lantai", 3);
        manager.addLocation(loc1);
        manager.addLocation(loc2);
        manager.addLocation(loc3);
        assertEquals(List.of(loc1, loc2, loc3), manager.getAllLocations());
    }

    @Test
    void x06_polymorphicInfoDiffersByType() {
        Location loc1 = new Building("G01", "Gedung Rektorat", "3 lantai", 3);
        Location loc2 = new Room("R01", "Ruang A101", "Kelas", "G02", Room.Type.CLASSROOM);
        manager.addLocation(loc1);
        manager.addLocation(loc2);
        assertEquals("Gedung Rektorat, 3 lantai. ", loc1.getLocationInfo());
        assertEquals("Ruang: Ruang A101, tipe: CLASSROOM, gedung induk: G02", loc2.getLocationInfo());
    }
}