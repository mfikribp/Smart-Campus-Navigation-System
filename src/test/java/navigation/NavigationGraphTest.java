package navigation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.Assertions;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import model.Path;

/**
 * Test NavigationGraph (Pemilik: A2).
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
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
    void x01_pathBidirectional() {
        graph.addPath(new Path("G01", "G02", 150));
        List<Path> neighborsG02 = graph.getNeighbors("G02");
        assertEquals(1, neighborsG02.size());
        assertEquals("G01", neighborsG02.get(0).getToId());
    }

    @Test
    void x02_duplicatePairReplacesDistance() {
        graph.addPath(new Path("G01", "G02", 150));
        graph.addPath(new Path("G01", "G02", 200));
        List<Path> neighborsG01 = graph.getNeighbors("G01");
        assertEquals(1, neighborsG01.size());
        assertEquals(200, neighborsG01.get(0).getDistance(), 0.001);
    }

    @Test
    void x03_zeroDistanceAllowed() {
        graph.addPath(new Path("G01", "G02", 0));
        assertEquals(0, graph.getNeighbors("G01").get(0).getDistance(), 0.001);
    }

    @Test
    void x04_negativeDistanceRejected() {
        assertThrows(IllegalArgumentException.class, () -> graph.addPath(new Path("G01", "G02", -1)));
    }

    @Test
    void x05_nanDistanceRejected() {
        assertThrows(IllegalArgumentException.class, () -> graph.addPath(new Path("G01", "G02", Double.NaN)));
    }

    @Test
    void x06_infiniteDistanceRejected() {
        assertThrows(IllegalArgumentException.class, () -> graph.addPath(new Path("G01", "G02", Double.POSITIVE_INFINITY)));
    }

    @Test
    void x07_fromIdEmptyRejected() {
        assertThrows(IllegalArgumentException.class, () -> graph.addPath(new Path(" ", "G02", 10)));
    }

    @Test
    void x08_toIdEmptyRejected() {
        assertThrows(IllegalArgumentException.class, () -> graph.addPath(new Path("G01", " ", 10)));
    }

    @Test
    void x09_sameIdsRejected() {
        assertThrows(IllegalArgumentException.class, () -> graph.addPath(new Path("G01", "G01", 10)));
    }

    @Test
    void x10_getNeighborsEmptyIfNoPath() {
        assertEquals(0, graph.getNeighbors("G01").size());
    }

    @Test
    void x11_containsNode() {
        graph.addPath(new Path("G01", "G02", 150));
        assertTrue(graph.containsNode("G01"));
        assertTrue(graph.containsNode("G02"));
        assertFalse(graph.containsNode("G03"));
    }

    @Test
    void x12_removeNodeDropsItsPaths() {
        graph.addPath(new Path("G01", "G02", 150));
        graph.removeNode("G01");
        assertFalse(graph.containsNode("G01"));
        assertEquals(0, graph.getNeighbors("G02").size());
    }
}