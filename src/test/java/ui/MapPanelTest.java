package ui;

import java.awt.geom.Point2D;
import java.lang.reflect.Method;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MapPanelTest {
    @Test
    void everyBuildingPathUsesRoadWaypointsInBothDirections() throws Exception {
        Method getSegmentPoints = MapPanel.class.getDeclaredMethod("getSegmentPoints", String.class, String.class);
        getSegmentPoints.setAccessible(true);

        String[][] edges = {
                {"G01", "G02"},
                {"G01", "G03"},
                {"G01", "G04"},
                {"G02", "G03"},
                {"G02", "G04"},
                {"G02", "G05"},
                {"G03", "G04"},
                {"G03", "G05"}
        };

        for (String[] edge : edges) {
            List<?> forward = (List<?>) getSegmentPoints.invoke(null, edge[0], edge[1]);
            List<?> reverse = (List<?>) getSegmentPoints.invoke(null, edge[1], edge[0]);

            assertTrue(forward.size() > 2, edge[0] + "->" + edge[1] + " should follow road waypoints");
            assertEquals(forward.get(0), reverse.get(reverse.size() - 1));
            assertEquals(forward.get(forward.size() - 1), reverse.get(0));
            assertTrue(forward.get(1) instanceof Point2D.Double);
        }
    }
}
