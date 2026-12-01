package storage;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import model.Building;
import model.Classroom;
import model.Laboratory;
import model.Location;
import model.Path;
import model.Room;

/**
 * Loads campus locations and paths from CSV files with built-in seed fallback (Pemilik: A3).
 */
public class DataStorage {
    private static final String LOCATIONS_FILE = "locations.csv";
    private static final String PATHS_FILE = "paths.csv";

    private final File dataDir;
    private final List<String> warnings = new ArrayList<>();

    public DataStorage(String dataDir) {
        this.dataDir = new File(dataDir == null || dataDir.isBlank() ? "data" : dataDir);
    }

    public List<Location> loadLocations() {
        File file = new File(dataDir, LOCATIONS_FILE);
        if (!file.isFile()) {
            addWarningOnce("File data tidak ditemukan, memakai data bawaan.");
            return seedLocations();
        }

        List<Location> loaded = new ArrayList<>();
        Set<String> seenIds = new HashSet<>();
        int skippedCount = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            boolean headerSeen = false;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (!headerSeen) {
                    headerSeen = true;
                    continue;
                }

                String[] cols = line.split(",", -1);
                if (cols.length != 7) {
                    warnings.add("baris " + lineNumber + ": jumlah kolom tidak valid.");
                    skippedCount++;
                    continue;
                }

                String id = cols[0].trim();
                String type = cols[1].trim().toUpperCase();
                String name = cols[2].trim();
                String description = cols[3].trim();
                String floorsCol = cols[4].trim();
                String buildingIdCol = cols[5].trim();
                String roomTypeCol = cols[6].trim().toUpperCase();

                if (!seenIds.add(id)) {
                    warnings.add("baris " + lineNumber + ": ID ganda '" + id + "' dilewati.");
                    skippedCount++;
                    continue;
                }

                try {
                    if ("BUILDING".equals(type)) {
                        int floors = Integer.parseInt(floorsCol);
                        loaded.add(new Building(id, name, description, floors));
                    } else if ("ROOM".equals(type)) {
                        Room.RoomType roomType = Room.RoomType.valueOf(roomTypeCol);
                        Room room = roomType == Room.RoomType.LABORATORY
                                ? new Laboratory(id, name, description, buildingIdCol)
                                : new Classroom(id, name, description, buildingIdCol);
                        loaded.add(room);
                    } else {
                        warnings.add("baris " + lineNumber + ": tipe lokasi tidak dikenal '" + type + "'.");
                        skippedCount++;
                    }
                } catch (IllegalArgumentException exception) {
                    warnings.add("baris " + lineNumber + ": " + exception.getMessage());
                    skippedCount++;
                }
            }
        } catch (IOException exception) {
            addWarningOnce("Gagal membaca file data lokasi, memakai data bawaan.");
            return seedLocations();
        }

        if (skippedCount > 0) {
            warnings.add(skippedCount + " baris data dilewati karena format tidak valid.");
        }
        return loaded;
    }

    public List<Path> loadPaths() {
        File file = new File(dataDir, PATHS_FILE);
        if (!file.isFile()) {
            addWarningOnce("File data tidak ditemukan, memakai data bawaan.");
            return seedPaths();
        }

        List<Path> loaded = new ArrayList<>();
        int skippedCount = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            boolean headerSeen = false;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (!headerSeen) {
                    headerSeen = true;
                    continue;
                }

                String[] cols = line.split(",", -1);
                if (cols.length != 3) {
                    warnings.add("baris " + lineNumber + ": jumlah kolom jalur tidak valid.");
                    skippedCount++;
                    continue;
                }

                String fromId = cols[0].trim();
                String toId = cols[1].trim();
                String distanceCol = cols[2].trim();

                try {
                    double distance = Double.parseDouble(distanceCol);
                    loaded.add(new Path(fromId, toId, distance));
                } catch (IllegalArgumentException exception) {
                    warnings.add("baris " + lineNumber + ": " + exception.getMessage());
                    skippedCount++;
                }
            }
        } catch (IOException exception) {
            addWarningOnce("Gagal membaca file data jalur, memakai data bawaan.");
            return seedPaths();
        }

        if (skippedCount > 0) {
            warnings.add(skippedCount + " baris data dilewati karena format tidak valid.");
        }
        return loaded;
    }

    public List<String> getWarnings() {
        return List.copyOf(warnings);
    }

    private void addWarningOnce(String message) {
        if (!warnings.contains(message)) {
            warnings.add(message);
        }
    }

    public static List<Location> seedLocations() {
        return List.of(
                new Building("G01", "Gedung Rektorat", "3 lantai", 3),
                new Building("G02", "Gedung Fakultas Teknik", "4 lantai", 4),
                new Building("G03", "Perpustakaan Pusat", "3 lantai", 3),
                new Building("G04", "Kantin Pusat", "1 lantai", 1),
                new Building("G05", "Gedung Olahraga", "2 lantai (tidak terhubung)", 2),
                new Room("R01", "Ruang Kelas A101", "Kelas", "G02", Room.RoomType.CLASSROOM),
                new Room("R02", "Ruang Kelas A102", "Kelas", "G02", Room.RoomType.CLASSROOM),
                new Room("R03", "Lab Komputer", "Laboratorium", "G02", Room.RoomType.LABORATORY),
                new Room("R04", "Lab Jaringan", "Laboratorium", "G02", Room.RoomType.LABORATORY),
                new Room("R05", "Lab Multimedia", "Laboratorium", "G03", Room.RoomType.LABORATORY),
                new Room("R06", "Ruang Kelas C101", "Kelas", "G01", Room.RoomType.CLASSROOM));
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
