package navigation;

import java.util.*;
import model.Path;

/**
 * Class NavigationGraph (Pemilik: A2).
 */
public class NavigationGraph {
    private final Map<String, List<Path>> adjacency = new HashMap<>();

    public NavigationGraph() {
    }

    public void addPath(Path path) {
        replaceBidirectional(path);
    }

    private void replaceBidirectional(Path path) {
        List<Path> fromNeighbors = adjacency.computeIfAbsent(path.getFromId(), k -> new ArrayList<>());
        List<Path> toNeighbors = adjacency.computeIfAbsent(path.getToId(), k -> new ArrayList<>());
        fromNeighbors.removeIf(p -> p.getToId().equals(path.getToId()));
        toNeighbors.removeIf(p -> p.getToId().equals(path.getFromId()));
        fromNeighbors.add(path);
        toNeighbors.add(new Path(path.getToId(), path.getFromId(), path.getDistance()));
    }

    public List<Path> getNeighbors(String locationId) {
        return adjacency.getOrDefault(locationId, Collections.emptyList());
    }

    public boolean containsNode(String locationId) {
        return adjacency.containsKey(locationId);
    }

    public void removeNode(String locationId) {
        adjacency.remove(locationId);
        adjacency.values().forEach(list -> list.removeIf(p -> p.getToId().equals(locationId)));
    }
}