package navigation;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import manager.LocationManager;
import model.Building;
import model.Location;
import model.Path;
import model.Room;
import model.Route;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test RouteFinder (Pemilik: A2).
 * Fixture meniru data seed PRD.md §9 dan hasil rute PRD.md §10.
 */
public class RouteFinderTest {

    private NavigationGraph graph;
    private RouteFinder routeFinder;
    private LocationManager manager;

    @BeforeEach
    void setUp() {
        graph = new NavigationGraph();
        manager = new LocationManager();
        routeFinder = new RouteFinder(graph, manager);

        manager.addLocation(new Building("G01", "Gedung Rektorat", "3 lantai", 3));
        manager.addLocation(new Building("G02", "Gedung Fakultas Teknik", "4 lantai", 4));
        manager.addLocation(new Building("G03", "Perpustakaan Pusat", "3 lantai", 3));
        manager.addLocation(new Building("G04", "Kantin Pusat", "1 lantai", 1));
        manager.addLocation(new Building("G05", "Gedung Olahraga", "2 lantai", 2));
        manager.addLocation(new Room("R01", "Ruang Kelas A101", "Kelas", "G02", Room.RoomType.CLASSROOM));
        manager.addLocation(new Room("R02", "Ruang Kelas A102", "Kelas", "G02", Room.RoomType.CLASSROOM));
        manager.addLocation(new Room("R03", "Lab Komputer", "Laboratorium", "G02", Room.RoomType.LABORATORY));
        manager.addLocation(new Room("R04", "Lab Jaringan", "Laboratorium", "G02", Room.RoomType.LABORATORY));
        manager.addLocation(new Room("R05", "Lab Multimedia", "Laboratorium", "G03", Room.RoomType.LABORATORY));
        manager.addLocation(new Room("R06", "Ruang Kelas C101", "Kelas", "G01", Room.RoomType.CLASSROOM));

        graph.addPath(new Path("G01", "G02", 150));
        graph.addPath(new Path("G01", "G03", 200));
        graph.addPath(new Path("G01", "G04", 120));
        graph.addPath(new Path("G02", "G03", 100));
        graph.addPath(new Path("G02", "G04", 250));
        graph.addPath(new Path("G03", "G04", 90));
        graph.addPath(new Path("G01", "R06", 25));
        graph.addPath(new Path("G02", "R01", 30));
        graph.addPath(new Path("G02", "R02", 40));
        graph.addPath(new Path("G02", "R03", 60));
        graph.addPath(new Path("R03", "R04", 25));
        graph.addPath(new Path("G03", "R05", 20));
    }

    @Test
    void s08_routeFoundWhenPathExists() {
        Optional<Route> route = routeFinder.findShortestRoute("G01", "R03");
        assertTrue(route.isPresent());
        assertEquals(List.of("G01", "G02", "R03"),
                route.get().getLocations().stream().map(Location::getId).toList());
        assertEquals(210, route.get().getTotalDistance(), 0.001);
    }

    @Test
    void s09_unreachableDestinationIsEmpty() {
        assertTrue(routeFinder.findShortestRoute("G01", "G05").isEmpty());
    }

    @Test
    void x10_routePrefersIndirectShorterPath() {
        Optional<Route> route = routeFinder.findShortestRoute("G04", "R01");
        assertTrue(route.isPresent());
        assertEquals(List.of("G04", "G03", "G02", "R01"),
                route.get().getLocations().stream().map(Location::getId).toList());
        assertEquals(220, route.get().getTotalDistance(), 0.001);
    }

    @Test
    void x11_startEqualsDestination() {
        Optional<Route> route = routeFinder.findShortestRoute("G01", "G01");
        assertTrue(route.isPresent());
        assertEquals(List.of("G01"),
                route.get().getLocations().stream().map(Location::getId).toList());
        assertEquals(0, route.get().getTotalDistance(), 0.001);
    }

    @Test
    void x12_unknownIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> routeFinder.findShortestRoute("G01", "G99"));
        assertThrows(IllegalArgumentException.class, () -> routeFinder.findShortestRoute("G99", "G01"));
        assertThrows(IllegalArgumentException.class, () -> routeFinder.findShortestRoute(null, "G01"));
        assertThrows(IllegalArgumentException.class, () -> routeFinder.findShortestRoute("G01", "  "));
    }

    @Test
    void skipsOrphanNodeRemovedFromManager() {
        manager.removeLocation("G03");
        Optional<Route> route = routeFinder.findShortestRoute("G04", "R01");
        assertTrue(route.isPresent());
        // Tanpa G03, rute dari G04 ke R01 harus lewat G04 -> G02 -> R01 = 280 m
        assertEquals(List.of("G04", "G02", "R01"),
                route.get().getLocations().stream().map(Location::getId).toList());
        assertEquals(280, route.get().getTotalDistance(), 0.001);
    }
}
