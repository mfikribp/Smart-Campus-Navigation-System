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
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;

/**
 * Jaringan jalan kampus hasil tools/extract_roads.py (data/roads.csv).
 *
 * Satu mode universal: jalan aspal (ROAD) dan jalur setapak (WALK) sama-sama dapat dilalui.
 * Tipe ROAD/WALK di roads.csv hanya dipakai untuk tampilan debug (Ctrl+D).
 * Tiap pin lokasi ditempelkan ke titik jalan terdekat, lalu Dijkstra mencari rute terpendek.
 * Koordinat berupa pecahan lebar/tinggi gambar peta (0..1), jarak dalam meter.
 */
public class RoadNetwork {

    /** Satu bagian rute (garis yang digambar di peta). */
    public record Leg(List<Point2D.Double> points) { }

    public record Result(double totalMeters, List<Leg> legs) {
        /** Perkiraan waktu tempuh dalam menit (minimal 1), kecepatan rata-rata 5 km/jam. */
        public int minutes() {
            return (int) Math.max(1, Math.round(totalMeters / METERS_PER_MINUTE));
        }
    }

    /** Titik jalan terdekat dari sebuah pin dan jaraknya (meter). */
    public record Snap(Point2D.Double vertex, double meters) { }

    /** Ruas jalan apa adanya, untuk tampilan debug. */
    public record DebugEdge(boolean road, List<Point2D.Double> points) { }

    private static final class Arc {
        final int to;
        final double meters;

        Arc(int to, double meters) {
            this.to = to;
            this.meters = meters;
        }
    }

    private static final double METERS_PER_MINUTE = 5.0 * 1000.0 / 60.0;
    private static final double MAX_STEP_METERS = 4.0;
    private static final int MAX_CANDIDATES = 8;
    private static final double CANDIDATE_SLACK_METERS = 25.0;

    private double metersPerPixel = 1.0;
    private double imageWidth = 1.0;
    private double imageHeight = 1.0;

    private final List<Point2D.Double> vertices = new ArrayList<>();
    private final List<List<Arc>> adjacency = new ArrayList<>();
    private final List<DebugEdge> debugEdges = new ArrayList<>();
    private boolean[] eligible = new boolean[0];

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
        network.eligible = network.largestComponent();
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

    private void addArc(int a, int b, double meters) {
        adjacency.get(a).add(new Arc(b, meters));
        adjacency.get(b).add(new Arc(a, meters));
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
                addArc(previous, current, segment / steps);
                previous = current;
            }
        }
    }

    private double meters(Point2D.Double p, Point2D.Double q) {
        return Math.hypot((p.x - q.x) * imageWidth, (p.y - q.y) * imageHeight) * metersPerPixel;
    }

    /** Titik yang termasuk bagian jaringan terbesar (jalan aspal dan setapak sama-sama dilalui). */
    private boolean[] largestComponent() {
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

    /** Titik jalan terdekat dari sebuah titik peta, atau null bila tidak ada. */
    public Snap snap(Point2D.Double point) {
        boolean[] ok = eligible;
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
     * Titik awal/tujuan berupa pin lokasi; pin disambungkan ke titik jalan terdekat.
     */
    public Optional<Result> findRoute(Point2D.Double from, Point2D.Double to) {
        boolean[] ok = eligible;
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
            legs.add(new Leg(List.of(from, first)));
        }
        if (pathPoints.size() > 1) {
            legs.add(new Leg(pathPoints));
        }
        if (endConnector > 0.5) {
            legs.add(new Leg(List.of(last, to)));
        }

        double total = startConnector + pathMeters + endConnector;
        return Optional.of(new Result(total, Collections.unmodifiableList(legs)));
    }
}
