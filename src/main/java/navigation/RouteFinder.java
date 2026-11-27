package navigation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import manager.LocationManager;
import model.Location;
import model.Path;
import model.Route;

/**
 * Class RouteFinder (Pemilik: A2).
 */
public class RouteFinder {
    private final NavigationGraph graph;
    private final LocationManager locationManager;

    public RouteFinder(NavigationGraph graph, LocationManager locationManager) {
        this.graph = graph;
        this.locationManager = locationManager;
    }

    public Optional<Route> findShortestRoute(String startId, String destinationId) {
        if (startId == null || startId.trim().isEmpty() || destinationId == null || destinationId.trim().isEmpty()) {
            throw new IllegalArgumentException("ID awal atau tujuan tidak boleh kosong atau hanya spasi.");
        }
        if (!locationManager.findById(startId).isPresent()) {
            throw new IllegalArgumentException("Lokasi awal '" + startId + "' tidak ditemukan.");
        }
        if (!locationManager.findById(destinationId).isPresent()) {
            throw new IllegalArgumentException("Lokasi tujuan '" + destinationId + "' tidak ditemukan.");
        }
        if (startId.equals(destinationId)) {
            List<Location> single = Collections.singletonList(locationManager.findById(startId).orElseThrow());
            return Optional.of(new Route(single, 0));
        }

        Map<String, Double> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        Set<String> visited = new HashSet<>();
        dist.put(startId, 0.0);

        while (!visited.contains(destinationId)) {
            String u = null;
            double min = Double.MAX_VALUE;
            for (Map.Entry<String, Double> e : dist.entrySet()) {
                if (!visited.contains(e.getKey()) && e.getValue() < min) {
                    min = e.getValue();
                    u = e.getKey();
                }
            }
            if (u == null) {
                return Optional.empty();
            }
            visited.add(u);

            List<Path> neighbors = graph.getNeighbors(u);
            for (Path path : neighbors) {
                String v = path.getToId();
                if (!visited.contains(v)) {
                    double alt = dist.getOrDefault(u, Double.MAX_VALUE) + path.getDistance();
                    if (alt < dist.getOrDefault(v, Double.MAX_VALUE)) {
                        dist.put(v, alt);
                        prev.put(v, u);
                    }
                }
            }
        }

        if (!dist.containsKey(destinationId)) {
            return Optional.empty();
        }

        List<String> path = new ArrayList<>();
        for (String at = destinationId; at != null && !at.equals(startId); at = prev.get(at)) {
            path.add(at);
        }
        path.add(startId);
        Collections.reverse(path);

        List<Location> locs = new ArrayList<>();
        for (String id : path) {
            locationManager.findById(id).ifPresent(l -> locs.add(l));
        }

        return Optional.of(new Route(locs, dist.get(destinationId)));
    }
}