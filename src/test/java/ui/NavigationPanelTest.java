package ui;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.Test;

import manager.LocationManager;
import model.Location;
import model.Path;
import navigation.NavigationGraph;
import navigation.RouteFinder;
import storage.DataStorage;

import static org.junit.jupiter.api.Assertions.*;

class NavigationPanelTest {
    @Test
    void selectedLocationTextIsPaintedInClosedComboBox() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try {
                NavigationPanel panel = createPanel();
                JComboBox<?> destBox = comboBox(panel, "destBox");
                destBox.setSelectedIndex(1);
                destBox.setSize(360, 42);

                BufferedImage image = new BufferedImage(360, 42, BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = image.createGraphics();
                destBox.paint(graphics);
                graphics.dispose();

                boolean hasTextPixel = false;
                for (int x = 12; x < 180 && !hasTextPixel; x++) {
                    for (int y = 8; y < 34; y++) {
                        Color pixel = new Color(image.getRGB(x, y), true);
                        if (pixel.getRed() < 180 && pixel.getGreen() < 190 && pixel.getBlue() < 180) {
                            hasTextPixel = true;
                            break;
                        }
                    }
                }
                assertTrue(hasTextPixel, "selected location text should be visible");
            } catch (ReflectiveOperationException exception) {
                throw new AssertionError(exception);
            }
        });
    }

    private NavigationPanel createPanel() {
        LocationManager locations = new LocationManager();
        NavigationGraph graph = new NavigationGraph();
        for (Location location : DataStorage.seedLocations()) {
            locations.addLocation(location);
        }
        for (Path path : DataStorage.seedPaths()) {
            graph.addPath(path);
        }
        return new NavigationPanel(locations, new RouteFinder(graph, locations));
    }

    private JComboBox<?> comboBox(NavigationPanel panel, String fieldName) throws ReflectiveOperationException {
        Field field = NavigationPanel.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return (JComboBox<?>) field.get(panel);
    }
}
