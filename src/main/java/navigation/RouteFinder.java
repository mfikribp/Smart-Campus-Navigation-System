package navigation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

import manager.LocationManager;
import model.Location;
import model.Path;
import model.Route;

/**
 * Class RouteFinder (Pemilik: A2).
 */
public class RouteFinder {
    private record QueueEntry(String id, double distance) {
    }

    private final NavigationGraph graph;
    private final LocationManager locationManager;

    public RouteFinder(NavigationGraph graph, LocationManager locationManager) {
        this.graph = graph;
        this.locationManager = locationManager;
    }

    public Optional<Route> findShortestRoute(String startId, String destinationId) {
        if (startId == null || startId.trim().isEmpty()
                || destinationId == null || destinationId.trim().isEmpty()) {
            throw new IllegalArgumentException("ID awal atau tujuan tidak boleh kosong atau hanya spasi.");
        }

        Location startLocation = locationManager.findById(startId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Lokasi tidak ditemukan. Muat ulang data lalu coba lagi."));
        locationManager.findById(destinationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Lokasi tidak ditemukan. Muat ulang data lalu coba lagi."));

        if (startId.equals(destinationId)) {
            return Optional.of(new Route(Collections.singletonList(startLocation), 0.0));
        }

        Map<String, Double> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        PriorityQueue<QueueEntry> pq = new PriorityQueue<>(Comparator.comparingDouble(QueueEntry::distance));

        dist.put(startId, 0.0);
        pq.add(new QueueEntry(startId, 0.0));

        while (!pq.isEmpty()) {
            QueueEntry current = pq.poll();
            String u = current.id();
            double d = current.distance();

            if (d > dist.getOrDefault(u, Double.POSITIVE_INFINITY)) {
                continue;
            }
            if (u.equals(destinationId)) {
                break;
            }

            for (Path edge : graph.getNeighbors(u)) {
                String v = edge.getToId();
                if (locationManager.findById(v).isEmpty()) {
                    continue;
                }
                double nd = d + edge.getDistance();
                if (nd < dist.getOrDefault(v, Double.POSITIVE_INFINITY)) {
                    dist.put(v, nd);
                    prev.put(v, u);
                    pq.add(new QueueEntry(v, nd));
                }
            }
        }

        if (!dist.containsKey(destinationId)) {
            return Optional.empty();
        }

        List<String> idOrder = new ArrayList<>();
        for (String at = destinationId; at != null; at = prev.get(at)) {
            idOrder.add(at);
        }
        Collections.reverse(idOrder);

        List<Location> routeLocations = new ArrayList<>(idOrder.size());
        for (String id : idOrder) {
            locationManager.findById(id).ifPresent(routeLocations::add);
        }

        return Optional.of(new Route(routeLocations, dist.get(destinationId)));
    }
}
