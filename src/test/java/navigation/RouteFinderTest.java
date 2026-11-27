package navigation;

import model.Building;
import manager.LocationManager;
import model.Path;
import model.Room;
import model.Route;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test RouteFinder (Pemilik: A2).
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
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
        manager.addLocation(new Room("R01", "Ruang Kelas A101", "Kelas", "G02", Room.RoomType.CLASSROOM));

        graph.addPath(new Path("G01", "G02", 150));
        graph.addPath(new Path("G02", "R01", 30));
    }

    @Test
    void x10_routePrefersIndirectShorterPath() {
        Optional<Route> route = routeFinder.findShortestRoute("G01", "R01");
        assertTrue(route.isPresent());
        assertEquals(180, route.get().getTotalDistance(), 0.001);
    }

    @Test
    void x11_startEqualsDestination() {
        Optional<Route> route = routeFinder.findShortestRoute("G01", "G01");
        assertTrue(route.isPresent());
        assertEquals(0, route.get().getTotalDistance(), 0.001);
    }

    @Test
    void x12_unknownIdThrows() {
        assertThrows(IllegalArgumentException.class, () -> routeFinder.findShortestRoute("G01", "G99"));
    }

    @Test
    void x13_pathIsBidirectional() {
        Optional<Route> route = routeFinder.findShortestRoute("R01", "G02");
        assertTrue(route.isPresent());
        assertEquals(30, route.get().getTotalDistance(), 0.001);
    }

    @Test
    void x14_unreachableDestinationIsEmpty() {
        manager.addLocation(new Building("G05", "Gedung Olahraga", "2 lantai", 2));
        assertTrue(routeFinder.findShortestRoute("G01", "G05").isEmpty());
    }

    @Test
    void x15_zeroDistanceAllowed() {
        Optional<Route> route = routeFinder.findShortestRoute("G01", "G01");
        assertEquals(0, route.get().getTotalDistance(), 0.001);
    }
}