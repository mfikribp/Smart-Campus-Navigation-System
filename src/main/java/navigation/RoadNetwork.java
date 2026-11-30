package navigation;

import java.awt.geom.Point2D;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

import navigation.RoadNetwork.DebugEdge;
import navigation.RoadNetwork.Leg;
import navigation.RoadNetwork.Snap;

/**
 * Jaringan jalan kampus hasil tools/extract_roads.py (data/roads.csv).
 *
 * Jalan aspal (ROAD) dilalui kendaraan dan pejalan kaki, jalur setapak (WALK) hanya pejalan kaki.
 * Tiap pin lokasi ditempelkan ke titik jalan terdekat, lalu Dijkstra mencari rute terpendek.
 * Koordinat berupa pecahan lebar/tinggi gambar peta (0..1), jarak dalam meter.
 */
public class RoadNetwork {

    /** Satu bagian rute. onFoot = ditempuh dengan jalan kaki. */
    public record Leg(boolean onFoot, List<Point2D.Double> points) { }

    public record Result(TravelMode mode, double totalMeters, double walkMeters, double vehicleMeters,
                         List<Leg> legs) {
        /** Perkiraan waktu tempuh dalam menit (minimal 1). */
        public int minutes() {
            double minutes = walkMeters / TravelMode.WALK.metersPerMinute()
                    + vehicleMeters / TravelMode.VEHICLE.metersPerMinute();
            return (int) Math.max(1, Math.round(minutes));
        }
    }

    /** Titik jalan terdekat dari sebuah pin dan jaraknya (meter). */
    public record Snap(Point2D.Double vertex, double meters) { }

    /** Ruas jalan apa adanya, untuk tampilan debug. */
    public record DebugEdge(boolean road, List<Point2D.Double> points) { }

    private static final class Arc {
        final int to;
        final double meters;
        final boolean road;

        Arc(int to, double meters, boolean road) {
            this.to = to;
            this.meters = meters;
            this.road = road;
        }
    }

    private static final double MAX_STEP_METERS = 4.0;
    private static final int MAX_CANDIDATES = 8;
    private static final double CANDIDATE_SLACK_METERS = 25.0;

    private double metersPerPixel = 1.0;
    private double imageWidth = 1.0;
    private double imageHeight = 1.0;

    private final List<Point2D.Double> vertices = new ArrayList<>();
    private final List<List<Arc>> adjacency = new ArrayList<>();
    private final List<DebugEdge> debugEdges = new ArrayList<>();
    private final Map<TravelMode, boolean[]> eligible = new EnumMap<>(TravelMode.class);
    private boolean[] roadVertex = new boolean[0];

    private RoadNetwork() {
    }

    // ── Memuat data ───────────────────────────────────────────────────────

    public static RoadNetwork load(File file) throws IOException {
        RoadNetwork network = new RoadNetwork();
        Map<String, Integer> nodeVertex = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String text = line.trim();
                if (text.isEmpty() || text.startsWith("#")) {
                    continue;
                }
                String[] cols = text.split(",", 5);
                try {
                    switch (cols[0]) {
                        case "M" -> {
                            network.metersPerPixel = Double.parseDouble(cols[1]);
                            network.imageWidth = Double.parseDouble(cols[2]);
                            network.imageHeight = Double.parseDouble(cols[3]);
                        }
                        case "N" -> nodeVertex.put(cols[1], network.addVertex(
                                new Point2D.Double(Double.parseDouble(cols[2]), Double.parseDouble(cols[3]))));
                        case "E" -> network.addEdge(nodeVertex.get(cols[1]), nodeVertex.get(cols[2]),
                                "ROAD".equals(cols[3]), parsePolyline(cols[4]));
                        default -> { }
                    }
                } catch (RuntimeException ignored) {
                    // baris rusak dilewati
                }
            }
        }
        if (network.vertices.isEmpty()) {
            throw new IOException("roads.csv tidak berisi jaringan jalan.");
        }
        network.roadVertex = new boolean[network.vertices.size()];
        for (int v = 0; v < network.roadVertex.length; v++) {
            for (Arc arc : network.adjacency.get(v)) {
                network.roadVertex[v] |= arc.road;
            }
        }
        network.eligible.put(TravelMode.WALK, network.largestComponent(TravelMode.WALK));
        network.eligible.put(TravelMode.VEHICLE, network.largestComponent(TravelMode.VEHICLE));
        return network;
    }

    private static List<Point2D.Double> parsePolyline(String text) {
        List<Point2D.Double> points = new ArrayList<>();
        for (String pair : text.split(";")) {
            String[] xy = pair.trim().split("\\s+");
            points.add(new Point2D.Double(Double.parseDouble(xy[0]), Double.parseDouble(xy[1])));
        }
        return points;
    }

    private int addVertex(Point2D.Double point) {
        vertices.add(point);
        adjacency.add(new ArrayList<>());
        return vertices.size() - 1;
    }

    private void addArc(int a, int b, double meters, boolean road) {
        adjacency.get(a).add(new Arc(b, meters, road));
        adjacency.get(b).add(new Arc(a, meters, road));
    }

    private void addEdge(int from, int to, boolean road, List<Point2D.Double> points) {
        debugEdges.add(new DebugEdge(road, Collections.unmodifiableList(points)));
        int previous = from;
        for (int i = 0; i + 1 < points.size(); i++) {
            Point2D.Double p = points.get(i);
            Point2D.Double q = points.get(i + 1);
            double segment = meters(p, q);
            int steps = Math.max(1, (int) Math.ceil(segment / MAX_STEP_METERS));
            for (int s = 1; s <= steps; s++) {
                boolean last = i + 2 == points.size() && s == steps;
                int current = last ? to : addVertex(new Point2D.Double(
                        p.x + (q.x - p.x) * s / steps, p.y + (q.y - p.y) * s / steps));
                addArc(previous, current, segment / steps, road);
                previous = current;
            }
        }
    }

    private double meters(Point2D.Double p, Point2D.Double q) {
        return Math.hypot((p.x - q.x) * imageWidth, (p.y - q.y) * imageHeight) * metersPerPixel;
    }

    /** Titik yang termasuk bagian jaringan terbesar yang bisa dilalui moda ini. */
    private boolean[] largestComponent(TravelMode mode) {
        int n = vertices.size();
        int[] component = new int[n];
        Arrays.fill(component, -1);
        int best = -1;
        int bestSize = 0;
        int count = 0;
        for (int start = 0; start < n; start++) {
            if (component[start] != -1) {
                continue;
            }
            int size = 0;
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.add(start);
            component[start] = count;
            while (!queue.isEmpty()) {
                int u = queue.poll();
                size++;
                for (Arc arc : adjacency.get(u)) {
                    if (mode == TravelMode.VEHICLE && !arc.road) {
                        continue;
                    }
                    if (component[arc.to] == -1) {
                        component[arc.to] = count;
                        queue.add(arc.to);
                    }
                }
            }
            if (size > bestSize) {
                bestSize = size;
                best = count;
            }
            count++;
        }
        boolean[] result = new boolean[n];
        for (int v = 0; v < n; v++) {
            result[v] = component[v] == best;
        }
        return result;
    }

    // ── Pencarian rute ────────────────────────────────────────────────────

    public double getMetersPerPixel() {
        return metersPerPixel;
    }

    public List<DebugEdge> getDebugEdges() {
        return Collections.unmodifiableList(debugEdges);
    }

    /** Titik jalan terdekat untuk moda ini, atau null bila tidak ada. */
    public Snap snap(Point2D.Double point, TravelMode mode) {
        boolean[] ok = eligible.get(mode);
        int best = -1;
        double bestMeters = Double.POSITIVE_INFINITY;
        for (int v = 0; v < vertices.size(); v++) {
            if (!ok[v]) {
                continue;
            }
            double d = meters(point, vertices.get(v));
            if (d < bestMeters) {
                bestMeters = d;
                best = v;
            }
        }
        return best < 0 ? null : new Snap(vertices.get(best), bestMeters);
    }

    private int[] candidates(Point2D.Double point, boolean[] ok) {
        List<int[]> order = new ArrayList<>();
        List<Double> distances = new ArrayList<>();
        for (int v = 0; v < vertices.size(); v++) {
            if (ok[v]) {
                order.add(new int[] { v });
                distances.add(meters(point, vertices.get(v)));
            }
        }
        if (order.isEmpty()) {
            return new int[0];
        }
        Integer[] idx = new Integer[order.size()];
        for (int i = 0; i < idx.length; i++) {
            idx[i] = i;
        }
        Arrays.sort(idx, Comparator.comparingDouble(distances::get));
        double limit = distances.get(idx[0]) + CANDIDATE_SLACK_METERS;
        List<Integer> picked = new ArrayList<>();
        for (int i = 0; i < idx.length && picked.size() < MAX_CANDIDATES; i++) {
            if (distances.get(idx[i]) <= limit) {
                picked.add(order.get(idx[i])[0]);
            }
        }
        return picked.stream().mapToInt(Integer::intValue).toArray();
    }

    /**
     * Rute terpendek (Dijkstra) dari satu titik peta ke titik lain.
     * Titik awal/tujuan berupa pin lokasi; bagian dari pin ke jalan ditempuh dengan jalan kaki.
     */
    public Optional<Result> findRoute(Point2D.Double from, Point2D.Double to, TravelMode mode) {
        if (mode == TravelMode.VEHICLE) {
            return findVehicleRoute(from, to);
        }
        boolean[] ok = eligible.get(mode);
        int[] starts = candidates(from, ok);
        int[] ends = candidates(to, ok);
        if (starts.length == 0 || ends.length == 0) {
            return Optional.empty();
        }

        int n = vertices.size();
        double[] dist = new double[n];
        int[] prev = new int[n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(prev, -1);
        PriorityQueue<double[]> queue = new PriorityQueue<>(Comparator.comparingDouble(a -> a[0]));
        for (int s : starts) {
            double c = meters(from, vertices.get(s));
            if (c < dist[s]) {
                dist[s] = c;
                queue.add(new double[] { c, s });
            }
        }
        while (!queue.isEmpty()) {
            double[] top = queue.poll();
            int u = (int) top[1];
            if (top[0] > dist[u]) {
                continue;
            }
            for (Arc arc : adjacency.get(u)) {
                if (mode == TravelMode.VEHICLE && !arc.road) {
                    continue;
                }
                double nd = top[0] + arc.meters;
                if (nd < dist[arc.to]) {
                    dist[arc.to] = nd;
                    prev[arc.to] = u;
                    queue.add(new double[] { nd, arc.to });
                }
            }
        }

        int best = -1;
        double bestTotal = Double.POSITIVE_INFINITY;
        for (int e : ends) {
            if (dist[e] == Double.POSITIVE_INFINITY) {
                continue;
            }
            double total = dist[e] + meters(vertices.get(e), to);
            if (total < bestTotal) {
                bestTotal = total;
                best = e;
            }
        }
        if (best < 0) {
            return Optional.empty();
        }

        LinkedList<Integer> path = new LinkedList<>();
        for (int v = best; v != -1; v = prev[v]) {
            path.addFirst(v);
        }
        Point2D.Double first = vertices.get(path.getFirst());
        Point2D.Double last = vertices.get(path.getLast());
        double startConnector = meters(from, first);
        double endConnector = meters(last, to);
        double pathMeters = dist[best] - startConnector;

        List<Point2D.Double> pathPoints = new ArrayList<>(path.size());
        for (int v : path) {
            pathPoints.add(vertices.get(v));
        }
        List<Leg> legs = new ArrayList<>();
        if (startConnector > 0.5) {
            legs.add(new Leg(true, List.of(from, first)));
        }
        if (pathPoints.size() > 1) {
            legs.add(new Leg(mode == TravelMode.WALK, pathPoints));
        }
        if (endConnector > 0.5) {
            legs.add(new Leg(true, List.of(last, to)));
        }

        double walk = startConnector + endConnector + (mode == TravelMode.WALK ? pathMeters : 0.0);
        double vehicle = mode == TravelMode.VEHICLE ? pathMeters : 0.0;
        return Optional.of(new Result(mode, walk + vehicle, walk, vehicle, Collections.unmodifiableList(legs)));
    }

    /**
     * Rute kendaraan: jalan kaki dari pin ke jalan aspal, berkendara hanya lewat jalan aspal,
     * lalu jalan kaki lagi (lewat jalan/jalur setapak) sampai pin tujuan.
     * Dijkstra berjalan pada tiga lapis (jalan kaki, kendaraan, jalan kaki) dengan biaya waktu,
     * sehingga kendaraan dipakai selama menguntungkan.
     */
    private Optional<Result> findVehicleRoute(Point2D.Double from, Point2D.Double to) {
        boolean[] walkOk = eligible.get(TravelMode.WALK);
        int[] starts = candidates(from, walkOk);
        int[] ends = candidates(to, walkOk);
        if (starts.length == 0 || ends.length == 0) {
            return Optional.empty();
        }

        int n = vertices.size();
        double walkSpeed = TravelMode.WALK.metersPerMinute();
        double driveSpeed = TravelMode.VEHICLE.metersPerMinute();
        double[] dist = new double[3 * n];
        int[] prev = new int[3 * n];
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arrays.fill(prev, -1);
        PriorityQueue<double[]> queue = new PriorityQueue<>(Comparator.comparingDouble(a -> a[0]));
        for (int s : starts) {
            double cost = meters(from, vertices.get(s)) / walkSpeed;
            if (cost < dist[s]) {
                dist[s] = cost;
                queue.add(new double[] { cost, s });
            }
        }
        while (!queue.isEmpty()) {
            double[] top = queue.poll();
            int state = (int) top[1];
            if (top[0] > dist[state]) {
                continue;
            }
            int layer = state / n;
            int v = state % n;
            if (layer < 2 && roadVertex[v]) {
                int next = (layer + 1) * n + v;
                if (top[0] < dist[next]) {
                    dist[next] = top[0];
                    prev[next] = state;
                    queue.add(new double[] { top[0], next });
                }
            }
            for (Arc arc : adjacency.get(v)) {
                if (layer == 1 && !arc.road) {
                    continue;
                }
                int next = layer * n + arc.to;
                double nd = top[0] + arc.meters / (layer == 1 ? driveSpeed : walkSpeed);
                if (nd < dist[next]) {
                    dist[next] = nd;
                    prev[next] = state;
                    queue.add(new double[] { nd, next });
                }
            }
        }

        int best = -1;
        double bestCost = Double.POSITIVE_INFINITY;
        for (int e : ends) {
            int state = 2 * n + e;
            if (dist[state] == Double.POSITIVE_INFINITY) {
                continue;
            }
            double cost = dist[state] + meters(vertices.get(e), to) / walkSpeed;
            if (cost < bestCost) {
                bestCost = cost;
                best = state;
            }
        }
        if (best < 0) {
            return Optional.empty();
        }

        LinkedList<Integer> states = new LinkedList<>();
        for (int st = best; st != -1; st = prev[st]) {
            states.addFirst(st);
        }
        Point2D.Double first = vertices.get(states.getFirst() % n);
        Point2D.Double last = vertices.get(states.getLast() % n);
        double walk = meters(from, first) + meters(last, to);
        double vehicle = 0.0;

        List<Leg> legs = new ArrayList<>();
        if (meters(from, first) > 0.5) {
            legs.add(new Leg(true, List.of(from, first)));
        }
        int currentLayer = states.getFirst() / n;
        List<Point2D.Double> points = new ArrayList<>();
        Point2D.Double previousPoint = null;
        boolean firstState = true;
        for (int st : states) {
            int layer = st / n;
            Point2D.Double p = vertices.get(st % n);
            if (!firstState && layer != currentLayer) {
                flushLeg(legs, points, currentLayer);
                points = new ArrayList<>();
                currentLayer = layer;
            }
            if (!firstState) {
                double step = meters(previousPoint, p);
                if (layer == 1) {
                    vehicle += step;
                } else {
                    walk += step;
                }
            }
            points.add(p);
            previousPoint = p;
            firstState = false;
        }
        flushLeg(legs, points, currentLayer);
        if (meters(last, to) > 0.5) {
            legs.add(new Leg(true, List.of(last, to)));
        }
        return Optional.of(new Result(TravelMode.VEHICLE, walk + vehicle, walk, vehicle,
                Collections.unmodifiableList(legs)));
    }

    private static void flushLeg(List<Leg> legs, List<Point2D.Double> points, int layer) {
        if (points.size() > 1) {
            legs.add(new Leg(layer != 1, points));
        }
    }
}