package app;

import java.util.List;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

import manager.LocationManager;
import model.Location;
import model.Path;
import navigation.NavigationGraph;
import navigation.RouteFinder;
import storage.DataStorage;
import ui.MainFrame;

/**
 * Starts the Smart Campus Navigation desktop application.
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception exception) {
                throw new IllegalStateException("Tidak dapat mengatur tampilan aplikasi.", exception);
            }

            DataStorage storage = new DataStorage("data");
            LocationManager locations = new LocationManager();
            for (Location location : storage.loadLocations()) {
                locations.addLocation(location);
            }

            NavigationGraph graph = new NavigationGraph();
            for (Path path : storage.loadPaths()) {
                graph.addPath(path);
            }

            RouteFinder finder = new RouteFinder(graph, locations);
            List<String> startupMessages = storage.getWarnings();
            new MainFrame(locations, finder, startupMessages).setVisible(true);
        });
    }
}
