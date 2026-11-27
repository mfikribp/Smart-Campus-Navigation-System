package model;

/**
 * Class Route (Pemilik: A2).
 */
import java.util.List;
import java.util.Collections;
import java.util.ArrayList;

/**
 * Immutable list of locations forming a route.
 */
public class Route {
    private final List<Location> locations;
    private final double totalDistance;

    public Route(List<Location> locations, double totalDistance) {
        this.locations = new ArrayList<>(locations);
        this.totalDistance = totalDistance;
    }

    public List<Location> getLocations() {
        return Collections.unmodifiableList(locations);
    }

    public double getTotalDistance() {
        return totalDistance;
    }
}