package navigation;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import model.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test NavigationGraph (Pemilik: A2).
 */
public class NavigationGraphTest {

    private NavigationGraph graph;

    @BeforeEach
    void setUp() {
        graph = new NavigationGraph();
    }

    @Test
    void s06_addValidPath() {
        graph.addPath(new Path("G01", "G02", 150));
        assertEquals(1, graph.getNeighbors("G01").size());
        assertEquals("G02", graph.getNeighbors("G01").get(0).getToId());
        assertEquals(150, graph.getNeighbors("G01").get(0).getDistance(), 0.001);
    }

    @Test
    void s07_negativeDistanceRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Path("G01", "G02", -1));
    }

    @Test
    void x13_pathIsBidirectional() {
        graph.addPath(new Path("G01", "G02", 150));
        List<Path> neighborsG02 = graph.getNeighbors("G02");
        assertEquals(1, neighborsG02.size());
        assertEquals("G01", neighborsG02.get(0).getToId());
        assertEquals(150, neighborsG02.get(0).getDistance(), 0.001);
    }

    @Test
    void x14_duplicatePairReplacesDistance() {
        graph.addPath(new Path("G01", "G02", 150));
        graph.addPath(new Path("G01", "G02", 200));
        List<Path> neighborsG01 = graph.getNeighbors("G01");
        assertEquals(1, neighborsG01.size());
        assertEquals(200, neighborsG01.get(0).getDistance(), 0.001);
        assertEquals(200, graph.getNeighbors("G02").get(0).getDistance(), 0.001);
    }

    @Test
    void x15_zeroDistanceAllowed() {
        graph.addPath(new Path("G01", "G02", 0));
        assertEquals(0, graph.getNeighbors("G01").get(0).getDistance(), 0.001);
    }

    @Test
    void x16_removeNodeDropsItsPaths() {
        graph.addPath(new Path("G01", "G02", 150));
        graph.removeNode("G01");
        assertFalse(graph.containsNode("G01"));
        assertEquals(0, graph.getNeighbors("G02").size());
    }

    @Test
    void invalidPathArgumentsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Path("G01", "G02", Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new Path("G01", "G02", Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class, () -> new Path(" ", "G02", 10));
        assertThrows(IllegalArgumentException.class, () -> new Path("G01", " ", 10));
        assertThrows(IllegalArgumentException.class, () -> new Path("G01", "G01", 10));
    }

    @Test
    void unknownNodeReturnsEmptyNeighbors() {
        assertTrue(graph.getNeighbors("G99").isEmpty());
        assertFalse(graph.containsNode("G99"));
    }
}
