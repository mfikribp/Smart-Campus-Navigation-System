package integration;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import manager.LocationManager;
import model.Classroom;
import model.Laboratory;
import model.Location;
import model.Path;
import model.Room;
import model.Route;
import navigation.NavigationGraph;
import navigation.RouteFinder;
import storage.DataStorage;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test dari DataStorage -> LocationManager & NavigationGraph -> RouteFinder (Pemilik: A3).
 */
public class AppIntegrationTest {

    private RouteFinder createSeedFinder() {
        LocationManager locations = new LocationManager();
        NavigationGraph graph = new NavigationGraph();
        for (Location location : DataStorage.seedLocations()) {
            locations.addLocation(location);
        }
        for (Path path : DataStorage.seedPaths()) {
            graph.addPath(path);
        }
        return new RouteFinder(graph, locations);
    }

    @Test
    void prd10_allExpectedSeedRoutesMatch() {
        RouteFinder finder = createSeedFinder();

        assertRoute(finder.findShortestRoute("G01", "R03"), List.of("G01", "G02", "R03"), 210);
        assertRoute(finder.findShortestRoute("G01", "R04"), List.of("G01", "G02", "R03", "R04"), 235);
        assertRoute(finder.findShortestRoute("G04", "R01"), List.of("G04", "G03", "G02", "R01"), 220);
        assertRoute(finder.findShortestRoute("G01", "R05"), List.of("G01", "G03", "R05"), 220);
        assertRoute(finder.findShortestRoute("G02", "R06"), List.of("G02", "G01", "R06"), 175);
        assertRoute(finder.findShortestRoute("G01", "G01"), List.of("G01"), 0);
        assertTrue(finder.findShortestRoute("G01", "G05").isEmpty());
    }

    @Test
    void s12_loadsDefaultCsvDataWithoutWarnings() {
        DataStorage storage = new DataStorage("data");
        List<Location> locations = storage.loadLocations();
        List<Path> paths = storage.loadPaths();

        assertEquals(75, locations.size());
        assertEquals(140, paths.size());
        assertTrue(storage.getWarnings().isEmpty());

        LocationManager manager = new LocationManager();
        NavigationGraph graph = new NavigationGraph();
        locations.forEach(manager::addLocation);
        paths.forEach(graph::addPath);
        RouteFinder finder = new RouteFinder(graph, manager);

        Location labPemrograman = manager.findById("L1-01").orElseThrow();
        Location ruangFt3 = manager.findById("FT3-2A").orElseThrow();
        assertInstanceOf(Laboratory.class, labPemrograman);
        assertInstanceOf(Room.class, labPemrograman);
        assertInstanceOf(Classroom.class, ruangFt3);
        assertInstanceOf(Room.class, ruangFt3);
        assertEquals("G07", labPemrograman.getRouteAnchorId());
        assertEquals("G11", ruangFt3.getRouteAnchorId());

        Optional<Route> route = finder.findShortestRoute("L1-01", "FT3-2A");
        assertTrue(route.isPresent());
        List<String> routeIds = route.get().getLocations().stream().map(Location::getId).toList();
        assertEquals("L1-01", routeIds.get(0));
        assertEquals("G07", routeIds.get(1));
        assertEquals("G11", routeIds.get(routeIds.size() - 2));
        assertEquals("FT3-2A", routeIds.get(routeIds.size() - 1));
    }

    @Test
    void missingCsvFallsBackToSeedWithWarning(@TempDir File emptyDir) {
        DataStorage storage = new DataStorage(emptyDir.getAbsolutePath());
        List<Location> locations = storage.loadLocations();
        List<Path> paths = storage.loadPaths();

        assertEquals(11, locations.size());
        assertEquals(12, paths.size());
        assertFalse(storage.getWarnings().isEmpty());
    }

    @Test
    void malformedCsvRowsAreSkippedWithWarning(@TempDir File tempDir) throws IOException {
        File locFile = new File(tempDir, "locations.csv");
        try (FileWriter writer = new FileWriter(locFile, StandardCharsets.UTF_8)) {
            writer.write("id,type,name,description,floors,buildingId,roomType\n");
            writer.write("G01,BUILDING,Gedung Rektorat,3 lantai,3,,\n");
            writer.write("G02,BUILDING,Gedung Rusak,0 lantai,0,,\n");
            writer.write("INVALID_ROW\n");
        }

        File pathFile = new File(tempDir, "paths.csv");
        try (FileWriter writer = new FileWriter(pathFile, StandardCharsets.UTF_8)) {
            writer.write("from,to,distance\n");
            writer.write("G01,G02,abc\n");
        }

        DataStorage storage = new DataStorage(tempDir.getAbsolutePath());
        List<Location> locations = storage.loadLocations();
        List<Path> paths = storage.loadPaths();

        assertEquals(1, locations.size());
        assertEquals(0, paths.size());
        assertFalse(storage.getWarnings().isEmpty());
    }

    private void assertRoute(Optional<Route> result, List<String> expectedIds, double expectedDistance) {
        assertTrue(result.isPresent());
        Route route = result.get();
        assertEquals(expectedIds, route.getLocations().stream().map(Location::getId).toList());
        assertEquals(expectedDistance, route.getTotalDistance(), 0.001);
    }
}
