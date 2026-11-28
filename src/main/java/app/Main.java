package app;

import java.util.ArrayList;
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
 * Starts the Smart Campus Navigation desktop application (Pemilik: A3).
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        DataStorage storage = new DataStorage("data");
        LocationManager locations = new LocationManager();
        NavigationGraph graph = new NavigationGraph();
        List<String> messages = new ArrayList<>();

        for (Location location : storage.loadLocations()) {
            try {
                locations.addLocation(location);
            } catch (IllegalArgumentException exception) {
                messages.add(exception.getMessage());
            }
        }

        for (Path path : storage.loadPaths()) {
            boolean validEndpoints = locations.findById(path.getFromId()).isPresent()
                    && locations.findById(path.getToId()).isPresent();
            if (validEndpoints) {
                graph.addPath(path);
            } else {
                messages.add("Jalur " + path.getFromId() + "-" + path.getToId()
                        + " dilewati: lokasi tidak dikenal.");
            }
        }

        messages.addAll(storage.getWarnings());
        RouteFinder finder = new RouteFinder(graph, locations);

        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // Gunakan look and feel bawaan jika system look and feel gagal dimuat.
            }
            new MainFrame(locations, finder, messages).setVisible(true);
        });
    }
}
