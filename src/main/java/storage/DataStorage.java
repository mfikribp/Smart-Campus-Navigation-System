package storage;

import java.util.List;

import model.Building;
import model.Location;
import model.Path;
import model.Room;

/**
 * Supplies the built-in campus sample data used by the desktop application.
 */
public class DataStorage {
    public DataStorage(String dataDir) {
    }

    public List<Location> loadLocations() {
        return seedLocations();
    }

    public List<Path> loadPaths() {
        return seedPaths();
    }

    public List<String> getWarnings() {
        return List.of("File data tidak ditemukan, memakai data bawaan.");
    }

    public static List<Location> seedLocations() {
        return List.of(
                new Building("G01", "Gedung Rektorat", "3 lantai", 3),
                new Building("G02", "Gedung Fakultas Teknik", "4 lantai", 4),
                new Building("G03", "Perpustakaan Pusat", "3 lantai", 3),
                new Building("G04", "Kantin Pusat", "1 lantai", 1),
                new Building("G05", "Gedung Olahraga", "2 lantai", 2),
                new Room("R01", "Ruang Kelas A101", "Kelas", "G02", Room.Type.CLASSROOM),
                new Room("R02", "Ruang Kelas A102", "Kelas", "G02", Room.Type.CLASSROOM),
                new Room("R03", "Lab Komputer", "Laboratorium", "G02", Room.Type.LABORATORY),
                new Room("R04", "Lab Jaringan", "Laboratorium", "G02", Room.Type.LABORATORY),
                new Room("R05", "Lab Multimedia", "Laboratorium", "G03", Room.Type.LABORATORY),
                new Room("R06", "Ruang Kelas C101", "Kelas", "G01", Room.Type.CLASSROOM));
    }

    public static List<Path> seedPaths() {
        return List.of(
                new Path("G01", "G02", 150),
                new Path("G01", "G03", 200),
                new Path("G01", "G04", 120),
                new Path("G02", "G03", 100),
                new Path("G02", "G04", 250),
                new Path("G03", "G04", 90),
                new Path("G01", "R06", 25),
                new Path("G02", "R01", 30),
                new Path("G02", "R02", 40),
                new Path("G02", "R03", 60),
                new Path("R03", "R04", 25),
                new Path("G03", "R05", 20));
    }
}
