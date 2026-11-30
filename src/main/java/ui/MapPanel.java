package ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.Timer;

import model.Location;
import model.Room;
import navigation.RoadNetwork;

/**
 * Interactive campus map canvas with zoom/pan controls, hoverable glass controls,
 * animated route flow, and smooth selection pulse.
 */
public class MapPanel extends JPanel {
    private static final String RESOURCE_PATH = "/images/campus-map.jpg";
    private static final Path FALLBACK_PATH = Path.of("src", "main", "resources", "images", "campus-map.jpg");

    private static final Color ROUTE_OUTLINE = new Color(255, 255, 255, 230);
    private static final Color ROUTE_PRIMARY = new Color(0x25, 0x63, 0xEB);
    private static final Color ROUTE_FLOW = new Color(0x38, 0xBD, 0xF8, 225);
    private static final Color START_PIN_COLOR = new Color(0x25, 0x63, 0xEB);
    private static final Color DEST_PIN_COLOR = new Color(0xEF, 0x44, 0x44);
    private static final Color SELECTED_PIN_COLOR = new Color(0x06, 0xB6, 0xD4);

    private static final Map<String, BuildingAnchor> BUILDING_ANCHORS = loadAnchors();
    private static final Map<String, List<Point2D.Double>> EDGE_WAYPOINTS = createEdgeWaypoints();

    private final BufferedImage mapImage;
    private final Timer animTimer;
    private final Color mapBg;

    private final Rectangle2D.Double resetBtnRect = new Rectangle2D.Double();
    private final Rectangle2D.Double zoomInBtnRect = new Rectangle2D.Double();
    private final Rectangle2D.Double zoomOutBtnRect = new Rectangle2D.Double();

    private List<String> activeBuildingPath = Collections.emptyList();
    private String startBuildingId;
    private String destinationBuildingId;
    private String highlightedBuildingId;

    private float dashPhase = 24f;
    private float pulsePhase = 0f;
    private double zoom = 1.0;
    private double panX = 0.0;
    private double panY = 0.0;
    private Point dragStart;
    private int hoveredControl = 0; // 0=none, 1=reset, 2=zoomIn, 3=zoomOut
    private boolean darkTheme = true;
    private boolean showBuildingLabels = false;

    // ── Rute berbasis jaringan jalan (RoadNetwork) ──
    private RoadNetwork roadNetwork;
    private List<RoadNetwork.Leg> roadLegs = Collections.emptyList();
    private boolean showRoadDebug = false; // Ctrl+D
    private String startPinKey;
    private String destinationPinKey;
    private String highlightedPinKey;

    // ── Alat bantu kalibrasi waypoint: Shift+klik di peta (Ctrl+Shift+klik = hapus titik) ──
    private Rectangle2D.Double lastDrawRect;
    private final List<Point2D.Double> debugPoints = new ArrayList<>(); // koordinat ternormalisasi kanvas

    public MapPanel() {
        this.mapImage = loadMapImage();
        // Latar kartu = warna latar gambar peta, supaya gambar menyatu dengan kartu
        this.mapBg = mapImage == null ? new Color(0xEE, 0xEF, 0xF1) : new Color(mapImage.getRGB(3, 3));
        setOpaque(false);
        setPreferredSize(new Dimension(720, 450));
        setMinimumSize(new Dimension(600, 380));
        this.animTimer = new Timer(40, event -> {
            boolean needsRepaint = false;
            if (activeBuildingPath.size() >= 2 || !roadLegs.isEmpty()) {
                dashPhase -= 1.5f;
                if (dashPhase < 0f) {
                    dashPhase += 24f;
                }
                needsRepaint = true;
            }
            if (highlightedBuildingId != null || startBuildingId != null || destinationBuildingId != null) {
                pulsePhase = (pulsePhase + 0.09f) % (float) (Math.PI * 2.0);
                needsRepaint = true;
            }
            if (needsRepaint) {
                repaint();
            }
        });
        this.animTimer.setCoalesce(true);

        registerInteractions();
        registerDebugKey();
    }

    private void registerInteractions() {
        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.isShiftDown() && lastDrawRect != null) {
                    captureWaypoint(e);
                    return;
                }
                Point p = e.getPoint();
                if (resetBtnRect.contains(p)) {
                    resetView();
                    return;
                }
                if (zoomInBtnRect.contains(p)) {
                    adjustZoom(0.25);
                    return;
                }
                if (zoomOutBtnRect.contains(p)) {
                    adjustZoom(-0.25);
                    return;
                }
                if (zoom > 1.0) {
                    dragStart = p;
                    setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                dragStart = null;
                updateHoverControl(e.getPoint());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (dragStart != null && zoom > 1.0) {
                    int dx = e.getX() - dragStart.x;
                    int dy = e.getY() - dragStart.y;
                    dragStart = e.getPoint();
                    panX += dx;
                    panY += dy;
                    clampPan();
                    repaint();
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                updateHoverControl(e.getPoint());
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (hoveredControl != 0) {
                    hoveredControl = 0;
                    setCursor(Cursor.getDefaultCursor());
                    repaint();
                }
            }
        };

        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
        addMouseWheelListener(e -> adjustZoom(e.getWheelRotation() < 0 ? 0.15 : -0.15));
    }

    private void updateHoverControl(Point p) {
        int next = 0;
        if (resetBtnRect.contains(p)) {
            next = 1;
        } else if (zoomInBtnRect.contains(p)) {
            next = 2;
        } else if (zoomOutBtnRect.contains(p)) {
            next = 3;
        }
        if (next != hoveredControl) {
            hoveredControl = next;
            repaint();
        }
        if (next != 0) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        } else if (zoom > 1.0) {
            setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        } else {
            setCursor(Cursor.getDefaultCursor());
        }
    }

    private void adjustZoom(double delta) {
        double nextZoom = Math.max(1.0, Math.min(2.4, zoom + delta));
        if (Math.abs(nextZoom - zoom) < 0.001) {
            return;
        }
        zoom = nextZoom;
        if (zoom <= 1.01) {
            zoom = 1.0;
            panX = 0;
            panY = 0;
        } else {
            clampPan();
        }
        repaint();
    }

    private void resetView() {
        zoom = 1.0;
        panX = 0;
        panY = 0;
        repaint();
    }

    private void clampPan() {
        double maxPanX = getWidth() * (zoom - 1.0) * 0.55;
        double maxPanY = getHeight() * (zoom - 1.0) * 0.55;
        panX = Math.max(-maxPanX, Math.min(maxPanX, panX));
        panY = Math.max(-maxPanY, Math.min(maxPanY, panY));
    }

    public void setDarkTheme(boolean darkTheme) {
        this.darkTheme = darkTheme;
        repaint();
    }

    public void showRoute(List<Location> routeLocations) {
        if (routeLocations == null || routeLocations.isEmpty()) {
            clearRoute();
            return;
        }
        List<String> collapsed = new ArrayList<>();
        for (Location location : routeLocations) {
            String buildingId = resolveBuildingId(location);
            if (buildingId != null && (collapsed.isEmpty() || !collapsed.get(collapsed.size() - 1).equals(buildingId))) {
                collapsed.add(buildingId);
            }
        }
        if (collapsed.isEmpty()) {
            clearRoute();
            return;
        }
        this.activeBuildingPath = collapsed;
        this.startBuildingId = collapsed.get(0);
        this.destinationBuildingId = collapsed.get(collapsed.size() - 1);
        this.highlightedBuildingId = null;
        this.roadLegs = Collections.emptyList();
        this.startPinKey = resolvePinKey(routeLocations.get(0));
        this.destinationPinKey = resolvePinKey(routeLocations.get(routeLocations.size() - 1));
        this.highlightedPinKey = null;
        this.pulsePhase = 0f;
        animTimer.start();
        repaint();
    }

    public void showEndpointsOnly(Location start, Location destination) {
        this.activeBuildingPath = Collections.emptyList();
        this.startBuildingId = resolveBuildingId(start);
        this.destinationBuildingId = resolveBuildingId(destination);
        this.highlightedBuildingId = null;
        this.roadLegs = Collections.emptyList();
        this.startPinKey = resolvePinKey(start);
        this.destinationPinKey = resolvePinKey(destination);
        this.highlightedPinKey = null;
        this.pulsePhase = 0f;
        animTimer.start();
        repaint();
    }

    public void highlightLocation(Location location) {
        this.highlightedBuildingId = resolveBuildingId(location);
        this.highlightedPinKey = resolvePinKey(location);
        this.pulsePhase = 0f;
        if (this.highlightedBuildingId != null) {
            animTimer.start();
        }
        repaint();
    }

    public void clearRoute() {
        this.activeBuildingPath = Collections.emptyList();
        this.roadLegs = Collections.emptyList();
        this.startBuildingId = null;
        this.destinationBuildingId = null;
        this.startPinKey = null;
        this.destinationPinKey = null;
        if (highlightedBuildingId == null) {
            animTimer.stop();
        }
        repaint();
    }

    /** Pasang jaringan jalan (dipakai untuk tampilan debug Ctrl+D). */
    public void setRoadNetwork(RoadNetwork network) {
        this.roadNetwork = network;
        repaint();
    }

    /** Tampilkan rute hasil RoadNetwork. */
    public void showRoadRoute(Location start, Location destination, RoadNetwork.Result result) {
        this.roadLegs = result.legs();
        this.activeBuildingPath = Collections.emptyList();
        this.startBuildingId = resolveBuildingId(start);
        this.destinationBuildingId = resolveBuildingId(destination);
        this.startPinKey = resolvePinKey(start);
        this.destinationPinKey = resolvePinKey(destination);
        this.highlightedBuildingId = null;
        this.highlightedPinKey = null;
        this.pulsePhase = 0f;
        animTimer.start();
        repaint();
    }

    /** Posisi pin sebuah lokasi (pecahan gambar 0..1). Ruang tanpa pin sendiri memakai pin gedung induknya. */
    public static Point2D.Double pinPointOf(Location location) {
        BuildingAnchor anchor = BUILDING_ANCHORS.get(resolvePinKey(location));
        return anchor == null ? null : new Point2D.Double(anchor.pinX, anchor.pinY);
    }

    private static String resolvePinKey(Location location) {
        if (location == null) {
            return null;
        }
        if (BUILDING_ANCHORS.containsKey(location.getId())) {
            return location.getId();
        }
        if (location instanceof Room room && BUILDING_ANCHORS.containsKey(room.getBuildingId())) {
            return room.getBuildingId();
        }
        return location.getId();
    }

    private void registerDebugKey() {
        KeyStroke key = KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.CTRL_DOWN_MASK);
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(key, "toggleRoadDebug");
        getActionMap().put("toggleRoadDebug", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                showRoadDebug = !showRoadDebug;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int panelW = getWidth();
        int panelH = getHeight();
        if (panelW <= 0 || panelH <= 0) {
            g2.dispose();
            return;
        }

        if (mapImage == null) {
            drawMissingImageFallback(g2, panelW, panelH);
            g2.dispose();
            return;
        }

        // Kartu peta mengisi seluruh panel; gambar tetap proporsional di tengahnya
        Rectangle2D.Double cardRect = new Rectangle2D.Double(1, 1, panelW - 3, panelH - 3);
        RoundRectangle2D.Double card = new RoundRectangle2D.Double(
                cardRect.x, cardRect.y, cardRect.width, cardRect.height, 16, 16);
        Rectangle2D.Double frameRect = computeContainRect(panelW - 4, panelH - 4, mapImage.getWidth(), mapImage.getHeight());
        frameRect.x += 2;
        frameRect.y += 2;

        Shape previousClip = g2.getClip();
        g2.setClip(card);
        g2.setColor(mapBg);
        g2.fill(card);

        Rectangle2D.Double drawRect = new Rectangle2D.Double(
                frameRect.x + (frameRect.width * (1.0 - zoom) / 2.0) + panX,
                frameRect.y + (frameRect.height * (1.0 - zoom) / 2.0) + panY,
                frameRect.width * zoom,
                frameRect.height * zoom);
        lastDrawRect = drawRect;

        g2.drawImage(
                mapImage,
                (int) Math.round(drawRect.x),
                (int) Math.round(drawRect.y),
                (int) Math.round(drawRect.width),
                (int) Math.round(drawRect.height),
                null);

        if (showBuildingLabels) {
            drawBuildingLabels(g2, drawRect);
        }
        drawRoadDebug(g2, drawRect);
        drawRoutePath(g2, drawRect);
        drawDebugPoints(g2, drawRect);
        drawPins(g2, drawRect);
        drawFloatingControls(g2, cardRect);

        g2.setClip(previousClip);
        g2.setColor(darkTheme ? new Color(103, 232, 249, 95) : new Color(0xC5, 0xCF, 0xBD));
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(card);
        g2.dispose();
    }

    private void drawFloatingControls(Graphics2D g2, Rectangle2D.Double frameRect) {
        double btnSize = 30;
        double margin = 12;
        double rightX = frameRect.x + frameRect.width - margin - btnSize;

        // Top-right reset/center compass button
        resetBtnRect.setRect(rightX, frameRect.y + margin, btnSize, btnSize);
        drawGlassControlButton(g2, resetBtnRect, hoveredControl == 1, true, null);

        // Bottom-right zoom +/- pill
        double bottomY = frameRect.y + frameRect.height - margin - (btnSize * 2 + 4);
        zoomInBtnRect.setRect(rightX, bottomY, btnSize, btnSize);
        zoomOutBtnRect.setRect(rightX, bottomY + btnSize + 4, btnSize, btnSize);
        drawGlassControlButton(g2, zoomInBtnRect, hoveredControl == 2, false, "+");
        drawGlassControlButton(g2, zoomOutBtnRect, hoveredControl == 3, false, "−");
    }

    private void drawGlassControlButton(Graphics2D g2, Rectangle2D.Double r, boolean hovered, boolean compass, String label) {
        Color bg = hovered ? new Color(15, 23, 42, 225) : new Color(15, 23, 42, 175);
        Color border = hovered ? new Color(34, 211, 238, 190) : new Color(255, 255, 255, 75);

        g2.setColor(bg);
        g2.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 10, 10));
        g2.setColor(border);
        g2.setStroke(new BasicStroke(1.1f));
        g2.draw(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 10, 10));

        g2.setColor(Color.WHITE);
        if (compass) {
            double cx = r.getCenterX();
            double cy = r.getCenterY();
            Path2D.Double arrow = new Path2D.Double();
            arrow.moveTo(cx + 6, cy - 6);
            arrow.lineTo(cx - 6, cy - 1);
            arrow.lineTo(cx - 1, cy + 1);
            arrow.lineTo(cx + 1, cy + 6);
            arrow.closePath();
            g2.fill(arrow);
        } else if (label != null) {
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
            FontMetrics fm = g2.getFontMetrics();
            int tx = (int) Math.round(r.x + (r.width - fm.stringWidth(label)) / 2.0);
            int ty = (int) Math.round(r.y + ((r.height - fm.getHeight()) / 2.0) + fm.getAscent());
            g2.drawString(label, tx, ty);
        }
    }

    private void drawBuildingLabels(Graphics2D g2, Rectangle2D.Double rect) {
        Font labelFont = new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, (int) Math.round(rect.height * 0.025)));
        g2.setFont(labelFont);
        FontMetrics fm = g2.getFontMetrics();

        for (Map.Entry<String, BuildingAnchor> entry : BUILDING_ANCHORS.entrySet()) {
            String id = entry.getKey();
            BuildingAnchor anchor = entry.getValue();
            double cx = rect.x + anchor.labelX * rect.width;
            double cy = rect.y + anchor.labelY * rect.height;

            String text = id + " · " + anchor.shortName;
            int textW = fm.stringWidth(text);
            int padX = 9;
            int padY = 4;
            int boxW = textW + padX * 2;
            int boxH = fm.getHeight() + padY;
            double bx = cx - boxW / 2.0;
            double by = cy - boxH / 2.0;

            boolean isStart = id.equals(startBuildingId);
            boolean isDest = id.equals(destinationBuildingId);
            boolean isSelected = id.equals(highlightedBuildingId);

            Color pillBg = isStart || isDest || isSelected
                    ? new Color(11, 20, 42, 230)
                    : new Color(255, 255, 255, 220);
            Color pillFg = isStart || isDest || isSelected
                    ? Color.WHITE
                    : new Color(0x0F, 0x17, 0x2A);
            Color pillBorder = isStart || isDest || isSelected
                    ? new Color(34, 211, 238, 190)
                    : new Color(15, 23, 42, 35);

            g2.setColor(pillBg);
            g2.fill(new RoundRectangle2D.Double(bx, by, boxW, boxH, boxH, boxH));
            g2.setColor(pillBorder);
            g2.setStroke(new BasicStroke(1.1f));
            g2.draw(new RoundRectangle2D.Double(bx, by, boxW, boxH, boxH, boxH));

            g2.setColor(pillFg);
            int textX = (int) Math.round(bx + padX);
            int textY = (int) Math.round(by + ((boxH - fm.getHeight()) / 2.0) + fm.getAscent());
            g2.drawString(text, textX, textY);
        }
    }

    private void drawRoutePath(Graphics2D g2, Rectangle2D.Double rect) {
        if (!roadLegs.isEmpty()) {
            drawRoadLegs(g2, rect);
            return;
        }
        if (activeBuildingPath.size() < 2) {
            return;
        }

        List<Point2D.Double> polyline = new ArrayList<>();
        for (int i = 0; i < activeBuildingPath.size() - 1; i++) {
            String from = activeBuildingPath.get(i);
            String to = activeBuildingPath.get(i + 1);
            List<Point2D.Double> segment = getSegmentPoints(from, to);
            for (int j = 0; j < segment.size(); j++) {
                if (i > 0 && j == 0) {
                    continue;
                }
                Point2D.Double norm = segment.get(j);
                polyline.add(new Point2D.Double(rect.x + norm.x * rect.width, rect.y + norm.y * rect.height));
            }
        }

        if (polyline.size() < 2) {
            return;
        }

        Path2D.Double path = new Path2D.Double();
        path.moveTo(polyline.get(0).x, polyline.get(0).y);
        for (int i = 1; i < polyline.size(); i++) {
            path.lineTo(polyline.get(i).x, polyline.get(i).y);
        }

        float baseWidth = Math.max(4.0f, (float) (rect.height * 0.012));

        g2.setColor(ROUTE_OUTLINE);
        g2.setStroke(new BasicStroke(baseWidth + 4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);

        g2.setColor(ROUTE_PRIMARY);
        g2.setStroke(new BasicStroke(baseWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);

        g2.setColor(ROUTE_FLOW);
        g2.setStroke(new BasicStroke(
                Math.max(2.0f, baseWidth * 0.45f),
                BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND,
                10f,
                new float[] { 8f, 16f },
                dashPhase));
        g2.draw(path);
    }

    /** Shift+klik: cetak baris pt(x, y) ke konsol dan tandai titiknya di peta. Ctrl+Shift+klik: hapus semua titik. */
    private void captureWaypoint(MouseEvent e) {
        if (e.isControlDown()) {
            debugPoints.clear();
            System.out.println("// --- titik waypoint dihapus ---");
            repaint();
            return;
        }
        double nx = (e.getX() - lastDrawRect.x) / lastDrawRect.width;
        double ny = (e.getY() - lastDrawRect.y) / lastDrawRect.height;
        debugPoints.add(new Point2D.Double(nx, ny));
        double origX = (nx * 1280.0 - 36.0) / 648.0; // kebalikan dari mapX()
        System.out.printf(java.util.Locale.US, "pt(%.3f, %.3f),%n", origX, ny);
        repaint();
    }

    private void drawDebugPoints(Graphics2D g2, Rectangle2D.Double rect) {
        if (debugPoints.isEmpty()) {
            return;
        }
        Color debugColor = new Color(249, 115, 22, 220);
        Path2D.Double trace = new Path2D.Double();
        boolean first = true;
        for (Point2D.Double p : debugPoints) {
            double x = rect.x + p.x * rect.width;
            double y = rect.y + p.y * rect.height;
            if (first) {
                trace.moveTo(x, y);
                first = false;
            } else {
                trace.lineTo(x, y);
            }
        }
        g2.setColor(debugColor);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(trace);
        for (Point2D.Double p : debugPoints) {
            double x = rect.x + p.x * rect.width;
            double y = rect.y + p.y * rect.height;
            g2.fill(new Ellipse2D.Double(x - 3, y - 3, 6, 6));
        }
    }

    private void drawRoadLegs(Graphics2D g2, Rectangle2D.Double rect) {
        float baseWidth = Math.max(4.0f, (float) (rect.height * 0.012));
        for (RoadNetwork.Leg leg : roadLegs) {
            List<Point2D.Double> pts = leg.points();
            if (pts.size() < 2) {
                continue;
            }
            Path2D.Double path = new Path2D.Double();
            path.moveTo(rect.x + pts.get(0).x * rect.width, rect.y + pts.get(0).y * rect.height);
            for (int i = 1; i < pts.size(); i++) {
                path.lineTo(rect.x + pts.get(i).x * rect.width, rect.y + pts.get(i).y * rect.height);
            }

            g2.setColor(ROUTE_OUTLINE);
            g2.setStroke(new BasicStroke(baseWidth + 4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);
            g2.setColor(ROUTE_PRIMARY);
            g2.setStroke(new BasicStroke(baseWidth, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(path);
            g2.setColor(ROUTE_FLOW);
            g2.setStroke(new BasicStroke(Math.max(2.0f, baseWidth * 0.45f), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND, 10f, new float[] { 8f, 16f }, dashPhase));
            g2.draw(path);
        }
    }

    /** Ctrl+D: tampilkan jaringan jalan (biru = aspal, ungu = setapak) dan tautan pin ke jalan terdekat. */
    private void drawRoadDebug(Graphics2D g2, Rectangle2D.Double rect) {
        if (!showRoadDebug || roadNetwork == null) {
            return;
        }
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (RoadNetwork.DebugEdge edge : roadNetwork.getDebugEdges()) {
            List<Point2D.Double> pts = edge.points();
            if (pts.size() < 2) {
                continue;
            }
            Path2D.Double path = new Path2D.Double();
            path.moveTo(rect.x + pts.get(0).x * rect.width, rect.y + pts.get(0).y * rect.height);
            for (int i = 1; i < pts.size(); i++) {
                path.lineTo(rect.x + pts.get(i).x * rect.width, rect.y + pts.get(i).y * rect.height);
            }
            g2.setColor(edge.road() ? new Color(37, 99, 235, 200) : new Color(217, 70, 239, 210));
            g2.draw(path);
        }
        for (Map.Entry<String, BuildingAnchor> entry : BUILDING_ANCHORS.entrySet()) {
            BuildingAnchor anchor = entry.getValue();
            RoadNetwork.Snap snap = roadNetwork.snap(new Point2D.Double(anchor.pinX, anchor.pinY));
            if (snap == null) {
                continue;
            }
            g2.setColor(snap.meters() > 40 ? new Color(220, 38, 38) : new Color(16, 185, 129));
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    10f, new float[] { 4f, 4f }, 0f));
            g2.draw(new Line2D.Double(
                    rect.x + anchor.pinX * rect.width, rect.y + anchor.pinY * rect.height,
                    rect.x + snap.vertex().x * rect.width, rect.y + snap.vertex().y * rect.height));
        }
    }

    private void drawPins(Graphics2D g2, Rectangle2D.Double rect) {
        if (highlightedPinKey != null
                && !highlightedPinKey.equals(startPinKey)
                && !highlightedPinKey.equals(destinationPinKey)) {
            drawPinForBuilding(g2, rect, highlightedPinKey, SELECTED_PIN_COLOR, true);
        }

        if (startPinKey != null && startPinKey.equals(destinationPinKey)) {
            drawPinForBuilding(g2, rect, startPinKey, DEST_PIN_COLOR, true);
            return;
        }

        if (startPinKey != null) {
            drawPinForBuilding(g2, rect, startPinKey, START_PIN_COLOR, true);
        }
        if (destinationPinKey != null) {
            drawPinForBuilding(g2, rect, destinationPinKey, DEST_PIN_COLOR, true);
        }
    }

    private void drawPinForBuilding(Graphics2D g2, Rectangle2D.Double rect, String buildingId, Color pinColor, boolean pulse) {
        BuildingAnchor anchor = BUILDING_ANCHORS.get(buildingId);
        if (anchor == null) {
            return;
        }
        double px = rect.x + anchor.pinX * rect.width;
        double py = rect.y + anchor.pinY * rect.height;
        double radius = Math.max(7.0, rect.height * 0.022);

        if (pulse) {
            double wave = (Math.sin(pulsePhase) + 1.0) * 0.5;
            double ringR = radius * (1.1 + wave * 0.9);
            int alpha = (int) Math.round((1.0 - wave) * 140);
            g2.setColor(new Color(pinColor.getRed(), pinColor.getGreen(), pinColor.getBlue(), alpha));
            g2.setStroke(new BasicStroke(2.0f));
            g2.draw(new Ellipse2D.Double(px - ringR, py - ringR * 0.45, ringR * 2.0, ringR * 0.9));
        }

        g2.setColor(new Color(0, 0, 0, 60));
        g2.fill(new Ellipse2D.Double(px - radius * 0.6, py - radius * 0.25, radius * 1.2, radius * 0.5));

        double headCenterY = py - radius * 1.45;
        Path2D.Double pin = new Path2D.Double();
        pin.moveTo(px, py);
        pin.curveTo(px - radius * 0.9, py - radius * 0.65,
                px - radius, headCenterY + radius * 0.2,
                px - radius, headCenterY);
        pin.curveTo(px - radius, headCenterY - radius * 0.85,
                px - radius * 0.45, headCenterY - radius * 1.0,
                px, headCenterY - radius * 1.0);
        pin.curveTo(px + radius * 0.45, headCenterY - radius * 1.0,
                px + radius, headCenterY - radius * 0.85,
                px + radius, headCenterY);
        pin.curveTo(px + radius, headCenterY + radius * 0.2,
                px + radius * 0.9, py - radius * 0.65,
                px, py);
        pin.closePath();

        g2.setColor(pinColor);
        g2.fill(pin);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(1.6f));
        g2.draw(pin);

        double dotR = radius * 0.38;
        g2.fill(new Ellipse2D.Double(px - dotR, headCenterY - dotR, dotR * 2, dotR * 2));
    }

    private void drawMissingImageFallback(Graphics2D g2, int w, int h) {
        g2.setColor(darkTheme ? new Color(15, 23, 42, 180) : new Color(226, 232, 240, 180));
        g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
        g2.setColor(darkTheme ? new Color(220, 227, 236) : new Color(51, 65, 85));
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        String msg = "Gambar peta tidak ditemukan (" + RESOURCE_PATH + ")";
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(msg, (w - fm.stringWidth(msg)) / 2, (h + fm.getAscent()) / 2);
    }

    private static Rectangle2D.Double computeContainRect(int panelW, int panelH, int imgW, int imgH) {
        double scale = Math.min((double) panelW / imgW, (double) panelH / imgH);
        double drawW = imgW * scale;
        double drawH = imgH * scale;
        double x = (panelW - drawW) / 2.0;
        double y = (panelH - drawH) / 2.0;
        return new Rectangle2D.Double(x, y, drawW, drawH);
    }

    private static String resolveBuildingId(Location location) {
        if (location == null) {
            return null;
        }
        if (location instanceof Room room) {
            return room.getBuildingId();
        }
        return location.getId();
    }

    private static List<Point2D.Double> getSegmentPoints(String from, String to) {
        List<Point2D.Double> drawn = drawnSegment(from, to);
        if (drawn != null) {
            return drawn;
        }
        // Belum ada waypoint khusus untuk pasangan ini: sambungkan edge yang sudah digambar
        List<Point2D.Double> composed = composeViaDrawnEdges(from, to);
        if (!composed.isEmpty()) {
            return composed;
        }
        BuildingAnchor a = BUILDING_ANCHORS.get(from);
        BuildingAnchor b = BUILDING_ANCHORS.get(to);
        if (a != null && b != null) {
            return List.of(new Point2D.Double(a.pinX, a.pinY), new Point2D.Double(b.pinX, b.pinY));
        }
        return Collections.emptyList();
    }

    /** Waypoint edge langsung (arah mana pun), atau null jika belum dibuat. */
    private static List<Point2D.Double> drawnSegment(String from, String to) {
        List<Point2D.Double> direct = EDGE_WAYPOINTS.get(from + "->" + to);
        if (direct != null) {
            return direct;
        }
        List<Point2D.Double> reverse = EDGE_WAYPOINTS.get(to + "->" + from);
        if (reverse != null) {
            List<Point2D.Double> flipped = new ArrayList<>(reverse);
            Collections.reverse(flipped);
            return flipped;
        }
        return null;
    }

    /** Jalur terpendek di antara edge yang sudah punya waypoint, disambung jadi satu garis mengikuti jalan. */
    private static List<Point2D.Double> composeViaDrawnEdges(String from, String to) {
        java.util.Set<String> ids = new java.util.LinkedHashSet<>();
        for (String key : EDGE_WAYPOINTS.keySet()) {
            String[] ab = key.split("->");
            ids.add(ab[0]);
            ids.add(ab[1]);
        }
        if (!ids.contains(from) || !ids.contains(to)) {
            return Collections.emptyList();
        }

        Map<String, Double> dist = new java.util.HashMap<>();
        Map<String, String> prev = new java.util.HashMap<>();
        java.util.Set<String> done = new java.util.HashSet<>();
        dist.put(from, 0.0);
        while (true) {
            String u = null;
            for (String id : ids) {
                if (!done.contains(id) && dist.containsKey(id) && (u == null || dist.get(id) < dist.get(u))) {
                    u = id;
                }
            }
            if (u == null || u.equals(to)) {
                break;
            }
            done.add(u);
            for (String v : ids) {
                if (done.contains(v)) {
                    continue;
                }
                List<Point2D.Double> seg = drawnSegment(u, v);
                if (seg == null) {
                    continue;
                }
                double nd = dist.get(u) + polylineLength(seg);
                if (nd < dist.getOrDefault(v, Double.POSITIVE_INFINITY)) {
                    dist.put(v, nd);
                    prev.put(v, u);
                }
            }
        }
        if (!dist.containsKey(to)) {
            return Collections.emptyList();
        }

        List<String> order = new ArrayList<>();
        for (String at = to; at != null; at = prev.get(at)) {
            order.add(at);
        }
        Collections.reverse(order);

        List<Point2D.Double> result = new ArrayList<>();
        for (int i = 0; i < order.size() - 1; i++) {
            List<Point2D.Double> seg = drawnSegment(order.get(i), order.get(i + 1));
            result.addAll(i == 0 ? seg : seg.subList(1, seg.size()));
        }
        return result;
    }

    private static double polylineLength(List<Point2D.Double> pts) {
        double len = 0;
        for (int i = 0; i + 1 < pts.size(); i++) {
            len += Math.hypot((pts.get(i + 1).x - pts.get(i).x) * 1280.0, (pts.get(i + 1).y - pts.get(i).y) * 800.0);
        }
        return len;
    }

    private static BufferedImage loadMapImage() {
        try (InputStream stream = MapPanel.class.getResourceAsStream(RESOURCE_PATH)) {
            if (stream != null) {
                return ImageIO.read(stream);
            }
        } catch (IOException ignored) {
            // Fall through to filesystem fallback
        }
        try {
            if (Files.exists(FALLBACK_PATH)) {
                return ImageIO.read(FALLBACK_PATH.toFile());
            }
        } catch (IOException ignored) {
            // Return null so fallback message is drawn
        }
        return null;
    }

    private static BuildingAnchor anchor(String shortName, double origPinX, double origPinY, double origLabelX, double origLabelY) {
        return new BuildingAnchor(shortName, mapX(origPinX), origPinY, mapX(origLabelX), origLabelY);
    }

    private static double mapX(double origX) {
        return (36.0 + origX * 648.0) / 1280.0;
    }

    /** Pin bawaan di kode, ditimpa/ditambah oleh data/pins.csv (id,x,y,labelX,labelY) bila file ada. */
    private static Map<String, BuildingAnchor> loadAnchors() {
        Map<String, BuildingAnchor> anchors = new LinkedHashMap<>(createBuildingAnchors());
        File file = new File("data", "pins.csv");
        if (!file.isFile()) {
            return Collections.unmodifiableMap(anchors);
        }
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            boolean headerSeen = false;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                if (!headerSeen) {
                    headerSeen = true;
                    continue;
                }
                String[] cols = trimmed.split(",", -1);
                if (cols.length < 3) {
                    continue;
                }
                try {
                    String id = cols[0].trim();
                    double x = Double.parseDouble(cols[1].trim());
                    double y = Double.parseDouble(cols[2].trim());
                    double labelX = cols.length > 3 && !cols[3].isBlank() ? Double.parseDouble(cols[3].trim()) : x;
                    double labelY = cols.length > 4 && !cols[4].isBlank() ? Double.parseDouble(cols[4].trim()) : y - 0.045;
                    BuildingAnchor old = anchors.get(id);
                    anchors.put(id, anchor(old != null ? old.shortName : id, x, y, labelX, labelY));
                } catch (NumberFormatException ignored) {
                    // baris pin rusak dilewati
                }
            }
        } catch (IOException ignored) {
            // pakai pin bawaan
        }
        return Collections.unmodifiableMap(anchors);
    }

    private static Map<String, BuildingAnchor> createBuildingAnchors() {
        Map<String, BuildingAnchor> anchors = new LinkedHashMap<>();
        // Koordinat asal (peta 829x1024) otomatis dipetakan ke kanvas landscape 1280x800
        anchors.put("G01", anchor("Masjid",               0.160, 0.900, 0.160, 0.855));
        anchors.put("G02", anchor("Rektorat",             0.215, 0.725, 0.215, 0.680));
        anchors.put("G03", anchor("Faperta",              0.235, 0.625, 0.235, 0.580));
        anchors.put("G04", anchor("Lab Biometrik",        0.115, 0.600, 0.115, 0.555));
        anchors.put("G05", anchor("Powerhouse",           0.088, 0.715, 0.110, 0.670));
        anchors.put("G06", anchor("Data Center",          0.350, 0.425, 0.350, 0.380));
        anchors.put("G07", anchor("GD Labtek 1",          0.425, 0.415, 0.425, 0.370));
        anchors.put("G08", anchor("Gedung Informatika",   0.480, 0.440, 0.505, 0.395));
        anchors.put("G09", anchor("Gedung Sipil",         0.495, 0.475, 0.540, 0.445));
        anchors.put("G10", anchor("Labtek Sipil",         0.425, 0.525, 0.455, 0.565));
        anchors.put("G11", anchor("Gedung Elektro",       0.310, 0.525, 0.310, 0.480));
        anchors.put("G12", anchor("GD Labtek Elektro",    0.365, 0.470, 0.340, 0.435));
        anchors.put("G13", anchor("Rusunawa Unsil",       0.395, 0.165, 0.395, 0.120));
        return Collections.unmodifiableMap(anchors);
    }

    private static Map<String, List<Point2D.Double>> createEdgeWaypoints() {
        Map<String, List<Point2D.Double>> edges = new LinkedHashMap<>();

        // Waypoints mengikuti jalur jalan aspal & plaza yang terlihat pada peta
        edges.put("G01->G02", List.of(
                pt(0.233, 0.853),   // jalur Masjid (G01) ke Rektorat (G02)
                pt(0.222, 0.817),
                pt(0.222, 0.789),
                pt(0.243, 0.773),
                pt(0.301, 0.773),
                pt(0.363, 0.775),
                pt(0.361, 0.759)));

        edges.put("G01->G03", List.of(
                pt(0.231, 0.879),   // jalur Masjid (G01) ke Faperta (G03)
                pt(0.235, 0.848),
                pt(0.151, 0.854),
                pt(0.128, 0.840),
                pt(0.155, 0.805),
                pt(0.185, 0.744),
                pt(0.220, 0.666),
                pt(0.247, 0.628),
                pt(0.254, 0.612),
                pt(0.296, 0.622),
                pt(0.323, 0.612),
                pt(0.354, 0.614)));

        edges.put("G01->G04", List.of(
                pt(0.235, 0.871),   // jalur Masjid (G01) ke Lab Biometrik (G04)
                pt(0.239, 0.841),
                pt(0.162, 0.846),
                pt(0.136, 0.835),
                pt(0.151, 0.796),
                pt(0.182, 0.749),
                pt(0.208, 0.695),
                pt(0.250, 0.626),
                pt(0.247, 0.614),
                pt(0.189, 0.608)));

        edges.put("G01->G05", List.of(
                pt(0.236, 0.867),   // jalur Masjid (G01) ke Powerhouse (G05)
                pt(0.241, 0.847),
                pt(0.177, 0.847),
                pt(0.147, 0.848),
                pt(0.136, 0.835),
                pt(0.151, 0.809),
                pt(0.173, 0.767),
                pt(0.188, 0.729),
                pt(0.188, 0.718),
                pt(0.151, 0.718)));

        edges.put("G01->G06", List.of(
                pt(0.241, 0.880),   // jalur Masjid (G01) ke Data Center (G06)
                pt(0.249, 0.847),
                pt(0.201, 0.845),
                pt(0.149, 0.848),
                pt(0.133, 0.831),
                pt(0.144, 0.808),
                pt(0.171, 0.773),
                pt(0.195, 0.734),
                pt(0.232, 0.668),
                pt(0.254, 0.613),
                pt(0.276, 0.587),
                pt(0.304, 0.544),
                pt(0.372, 0.503),
                pt(0.453, 0.455),
                pt(0.538, 0.407),
                pt(0.569, 0.386),
                pt(0.593, 0.387),
                pt(0.619, 0.397),
                pt(0.641, 0.400)));

        edges.put("G01->G07", List.of(
                pt(0.238, 0.873),   // jalur Masjid (G01) ke GD Labtek 1 (G07)
                pt(0.236, 0.848),
                pt(0.182, 0.849),
                pt(0.131, 0.843),
                pt(0.133, 0.816),
                pt(0.157, 0.780),
                pt(0.197, 0.723),
                pt(0.243, 0.624),
                pt(0.276, 0.583),
                pt(0.302, 0.552),
                pt(0.398, 0.486),
                pt(0.462, 0.457),
                pt(0.505, 0.424),
                pt(0.556, 0.386),
                pt(0.599, 0.364),
                pt(0.624, 0.341),
                pt(0.670, 0.353),
                pt(0.707, 0.370),
                pt(0.735, 0.385),
                pt(0.750, 0.389),
                pt(0.790, 0.396)));

        edges.put("G01->G08", List.of(
                pt(0.238, 0.881),   // jalur Masjid (G01) ke Gedung Informatika (G08)
                pt(0.254, 0.854),
                pt(0.243, 0.843),
                pt(0.151, 0.849),
                pt(0.131, 0.831),
                pt(0.151, 0.801),
                pt(0.182, 0.742),
                pt(0.217, 0.681),
                pt(0.267, 0.596),
                pt(0.295, 0.557),
                pt(0.370, 0.510),
                pt(0.429, 0.470),
                pt(0.481, 0.438),
                pt(0.540, 0.402),
                pt(0.593, 0.362),
                pt(0.643, 0.344),
                pt(0.689, 0.362),
                pt(0.737, 0.382),
                pt(0.748, 0.389),
                pt(0.707, 0.405),
                pt(0.674, 0.418),
                pt(0.702, 0.434),
                pt(0.740, 0.447),
                pt(0.777, 0.443),
                pt(0.799, 0.429),
                pt(0.834, 0.418),
                pt(0.864, 0.425)));

        edges.put("G01->G09", List.of(
                pt(0.234, 0.881),   // jalur Masjid (G01) ke Gedung Sipil (G09)
                pt(0.249, 0.852),
                pt(0.195, 0.850),
                pt(0.125, 0.841),
                pt(0.147, 0.812),
                pt(0.186, 0.754),
                pt(0.203, 0.706),
                pt(0.234, 0.648),
                pt(0.267, 0.605),
                pt(0.289, 0.569),
                pt(0.339, 0.516),
                pt(0.407, 0.486),
                pt(0.459, 0.456),
                pt(0.545, 0.494),
                pt(0.584, 0.517),
                pt(0.641, 0.538),
                pt(0.659, 0.542),
                pt(0.812, 0.477),
                pt(0.864, 0.454),
                pt(0.915, 0.439),
                pt(0.939, 0.448)));

        edges.put("G01->G10", List.of(
                pt(0.234, 0.881),   // jalur Masjid (G01) ke Labtek Sipil (G10)
                pt(0.252, 0.845),
                pt(0.195, 0.845),
                pt(0.131, 0.840),
                pt(0.140, 0.815),
                pt(0.197, 0.714),
                pt(0.256, 0.612),
                pt(0.287, 0.558),
                pt(0.368, 0.509),
                pt(0.444, 0.461),
                pt(0.462, 0.456),
                pt(0.575, 0.510),
                pt(0.652, 0.542),
                pt(0.733, 0.511),
                pt(0.768, 0.517)));

        edges.put("G01->G12", List.of(
                pt(0.237, 0.876),   // jalur Masjid (G01) ke GD Labtek Elektro (G12)
                pt(0.239, 0.848),
                pt(0.166, 0.847),
                pt(0.134, 0.838),
                pt(0.134, 0.816),
                pt(0.213, 0.678),
                pt(0.283, 0.577),
                pt(0.309, 0.536),
                pt(0.436, 0.468),
                pt(0.458, 0.452),
                pt(0.503, 0.477),
                pt(0.555, 0.500),
                pt(0.591, 0.513),
                pt(0.644, 0.492),
                pt(0.660, 0.483),
                pt(0.680, 0.491)));

        edges.put("G01->G11", List.of(
                pt(0.241, 0.879),   // jalur Masjid (G01) ke Gedung Elektro (G11)
                pt(0.247, 0.849),
                pt(0.190, 0.845),
                pt(0.132, 0.843),
                pt(0.144, 0.819),
                pt(0.168, 0.785),
                pt(0.186, 0.738),
                pt(0.211, 0.690),
                pt(0.247, 0.635),
                pt(0.273, 0.594),
                pt(0.295, 0.557),
                pt(0.336, 0.522),
                pt(0.384, 0.498),
                pt(0.432, 0.467),
                pt(0.454, 0.455),
                pt(0.487, 0.475),
                pt(0.521, 0.488),
                pt(0.543, 0.475),
                pt(0.596, 0.458),
                pt(0.620, 0.464)));

        edges.put("G01->G13", List.of(
                pt(0.242, 0.876),   // jalur Masjid (G01) ke Rusunawa (G13)
                pt(0.247, 0.853),
                pt(0.242, 0.843),
                pt(0.189, 0.849),
                pt(0.142, 0.846),
                pt(0.136, 0.838),
                pt(0.136, 0.828),
                pt(0.147, 0.812),
                pt(0.165, 0.779),
                pt(0.231, 0.672),
                pt(0.255, 0.621),
                pt(0.287, 0.572),
                pt(0.324, 0.536),
                pt(0.400, 0.495),
                pt(0.485, 0.427),
                pt(0.559, 0.394),
                pt(0.599, 0.357),
                pt(0.643, 0.330),
                pt(0.707, 0.297),
                pt(0.741, 0.261),
                pt(0.762, 0.224),
                pt(0.778, 0.185),
                pt(0.789, 0.168),
                pt(0.757, 0.168)));

        edges.put("G02->G05", List.of(
                pt(0.364, 0.753),   // jalur Rektorat (G02) ke Powerhouse (G05)
                pt(0.366, 0.772),
                pt(0.293, 0.776),
                pt(0.251, 0.776),
                pt(0.243, 0.777),
                pt(0.239, 0.782),
                pt(0.231, 0.838),
                pt(0.229, 0.847),
                pt(0.205, 0.849),
                pt(0.180, 0.849),
                pt(0.148, 0.846),
                pt(0.142, 0.840),
                pt(0.138, 0.835),
                pt(0.140, 0.828),
                pt(0.166, 0.772),
                pt(0.190, 0.741),
                pt(0.205, 0.723),
                pt(0.194, 0.719),
                pt(0.176, 0.719),
                pt(0.150, 0.714)));

        edges.put("G02->G06", List.of(
                pt(0.362, 0.756),   // jalur Rektorat (G02) ke Data Center (G06)
                pt(0.364, 0.772),
                pt(0.489, 0.775),
                pt(0.497, 0.752),
                pt(0.503, 0.746),
                pt(0.531, 0.743),
                pt(0.537, 0.737),
                pt(0.535, 0.710),
                pt(0.537, 0.628),
                pt(0.529, 0.619),
                pt(0.513, 0.610),
                pt(0.477, 0.605),
                pt(0.279, 0.586),
                pt(0.291, 0.554),
                pt(0.305, 0.539),
                pt(0.338, 0.526),
                pt(0.388, 0.495),
                pt(0.432, 0.467),
                pt(0.477, 0.435),
                pt(0.529, 0.409),
                pt(0.559, 0.389),
                pt(0.575, 0.379),
                pt(0.593, 0.377),
                pt(0.618, 0.391),
                pt(0.642, 0.404)));

        edges.put("G02->G07", List.of(
                pt(0.362, 0.756),   // jalur Rektorat (G02) ke GD Labtek 1 (G07)
                pt(0.364, 0.772),
                pt(0.489, 0.775),
                pt(0.497, 0.752),
                pt(0.503, 0.746),
                pt(0.531, 0.743),
                pt(0.537, 0.737),
                pt(0.535, 0.710),
                pt(0.537, 0.628),
                pt(0.529, 0.619),
                pt(0.513, 0.610),
                pt(0.477, 0.605),
                pt(0.279, 0.586),
                pt(0.291, 0.554),
                pt(0.305, 0.539),
                pt(0.338, 0.526),
                pt(0.388, 0.495),
                pt(0.432, 0.467),
                pt(0.477, 0.435),
                pt(0.529, 0.409),
                pt(0.559, 0.389),
                pt(0.575, 0.379),
                pt(0.579, 0.377),
                pt(0.601, 0.360),
                pt(0.634, 0.338),
                pt(0.655, 0.346),
                pt(0.690, 0.366),
                pt(0.709, 0.372),
                pt(0.732, 0.383),
                pt(0.765, 0.390),
                pt(0.788, 0.399)));

        edges.put("G02->G08", List.of(
                pt(0.362, 0.756),   // jalur Rektorat (G02) ke Gedung Informatika (G08)
                pt(0.364, 0.772),
                pt(0.489, 0.775),
                pt(0.497, 0.752),
                pt(0.503, 0.746),
                pt(0.531, 0.743),
                pt(0.537, 0.737),
                pt(0.535, 0.710),
                pt(0.537, 0.628),
                pt(0.529, 0.619),
                pt(0.513, 0.610),
                pt(0.477, 0.605),
                pt(0.279, 0.586),
                pt(0.291, 0.554),
                pt(0.305, 0.539),
                pt(0.338, 0.526),
                pt(0.388, 0.495),
                pt(0.432, 0.467),
                pt(0.477, 0.435),
                pt(0.529, 0.409),
                pt(0.559, 0.389),
                pt(0.575, 0.379),
                pt(0.579, 0.373),
                pt(0.615, 0.351),
                pt(0.635, 0.336),
                pt(0.656, 0.353),
                pt(0.697, 0.369),
                pt(0.757, 0.382),
                pt(0.676, 0.419),
                pt(0.758, 0.458),
                pt(0.835, 0.414),
                pt(0.865, 0.425)));

        edges.put("G02->G09", List.of(
                pt(0.362, 0.756),   // jalur Rektorat (G02) ke Gedung Sipil (G09)
                pt(0.364, 0.772),
                pt(0.489, 0.775),
                pt(0.497, 0.752),
                pt(0.503, 0.746),
                pt(0.531, 0.743),
                pt(0.537, 0.737),
                pt(0.535, 0.710),
                pt(0.537, 0.628),
                pt(0.529, 0.619),
                pt(0.513, 0.610),
                pt(0.477, 0.605),
                pt(0.279, 0.586),
                pt(0.291, 0.554),
                pt(0.305, 0.539),
                pt(0.338, 0.526),
                pt(0.388, 0.495),
                pt(0.432, 0.467),
                pt(0.477, 0.435),
                pt(0.529, 0.409),
                pt(0.559, 0.389),
                pt(0.575, 0.379),
                pt(0.579, 0.379),
                pt(0.598, 0.356),
                pt(0.633, 0.342),
                pt(0.663, 0.353),
                pt(0.704, 0.373),
                pt(0.738, 0.385),
                pt(0.747, 0.389),
                pt(0.717, 0.406),
                pt(0.680, 0.418),
                pt(0.687, 0.429),
                pt(0.728, 0.444),
                pt(0.760, 0.457),
                pt(0.796, 0.473),
                pt(0.814, 0.477),
                pt(0.841, 0.467),
                pt(0.876, 0.452),
                pt(0.904, 0.438),
                pt(0.936, 0.448)));

        edges.put("G02->G10", List.of(
                pt(0.359, 0.752),   // jalur Rektorat (G02) ke Labtek Sipil (G10)
                pt(0.359, 0.758),
                pt(0.364, 0.771),
                pt(0.362, 0.775),
                pt(0.430, 0.775),
                pt(0.482, 0.775),
                pt(0.493, 0.774),
                pt(0.495, 0.768),
                pt(0.493, 0.755),
                pt(0.493, 0.752),
                pt(0.501, 0.748),
                pt(0.504, 0.745),
                pt(0.510, 0.744),
                pt(0.519, 0.744),
                pt(0.525, 0.743),
                pt(0.530, 0.741),
                pt(0.532, 0.737),
                pt(0.538, 0.729),
                pt(0.538, 0.692),
                pt(0.538, 0.660),
                pt(0.538, 0.642),
                pt(0.536, 0.628),
                pt(0.536, 0.628),
                pt(0.532, 0.622),
                pt(0.529, 0.619),
                pt(0.523, 0.616),
                pt(0.517, 0.612),
                pt(0.514, 0.611),
                pt(0.504, 0.609),
                pt(0.499, 0.609),
                pt(0.458, 0.605),
                pt(0.385, 0.599),
                pt(0.318, 0.592),
                pt(0.275, 0.585),
                pt(0.287, 0.558),
                pt(0.368, 0.509),
                pt(0.444, 0.461),
                pt(0.462, 0.456),
                pt(0.575, 0.510),
                pt(0.652, 0.542),
                pt(0.733, 0.511),
                pt(0.768, 0.517)));

        edges.put("G02->G11", List.of(
                pt(0.362, 0.756),   // jalur Rektorat (G02) ke Gedung Elektro (G11)
                pt(0.364, 0.772),
                pt(0.489, 0.775),
                pt(0.497, 0.752),
                pt(0.503, 0.746),
                pt(0.531, 0.743),
                pt(0.537, 0.737),
                pt(0.535, 0.710),
                pt(0.537, 0.628),
                pt(0.529, 0.619),
                pt(0.513, 0.610),
                pt(0.477, 0.605),
                pt(0.279, 0.586),
                pt(0.281, 0.588),
                pt(0.279, 0.576),
                pt(0.307, 0.546),
                pt(0.327, 0.529),
                pt(0.368, 0.505),
                pt(0.392, 0.492),
                pt(0.418, 0.475),
                pt(0.448, 0.461),
                pt(0.456, 0.457),
                pt(0.483, 0.468),
                pt(0.519, 0.481),
                pt(0.537, 0.481),
                pt(0.581, 0.462),
                pt(0.608, 0.449),
                pt(0.628, 0.461)));

        edges.put("G02->G12", List.of(
                pt(0.362, 0.756),   // jalur Rektorat (G02) ke GD Labtek Elektro (G12)
                pt(0.364, 0.772),
                pt(0.489, 0.775),
                pt(0.497, 0.752),
                pt(0.503, 0.746),
                pt(0.531, 0.743),
                pt(0.537, 0.737),
                pt(0.535, 0.710),
                pt(0.537, 0.628),
                pt(0.529, 0.619),
                pt(0.513, 0.610),
                pt(0.477, 0.605),
                pt(0.279, 0.586),
                pt(0.281, 0.588),
                pt(0.279, 0.576),
                pt(0.307, 0.546),
                pt(0.327, 0.529),
                pt(0.368, 0.505),
                pt(0.362, 0.507),
                pt(0.402, 0.481),
                pt(0.452, 0.460),
                pt(0.474, 0.462),
                pt(0.508, 0.479),
                pt(0.535, 0.493),
                pt(0.567, 0.504),
                pt(0.583, 0.511),
                pt(0.595, 0.514),
                pt(0.613, 0.509),
                pt(0.643, 0.498),
                pt(0.662, 0.487),
                pt(0.690, 0.491)));

        edges.put("G02->G13", List.of(
                pt(0.362, 0.754),   // jalur Rektorat (G02) ke Rusunawa (G13)
                pt(0.360, 0.770),
                pt(0.296, 0.776),
                pt(0.235, 0.773),
                pt(0.230, 0.786),
                pt(0.226, 0.814),
                pt(0.226, 0.842),
                pt(0.203, 0.852),
                pt(0.156, 0.851),
                pt(0.142, 0.846),
                pt(0.136, 0.838),
                pt(0.136, 0.828),
                pt(0.147, 0.812),
                pt(0.165, 0.779),
                pt(0.231, 0.672),
                pt(0.255, 0.621),
                pt(0.287, 0.572),
                pt(0.324, 0.536),
                pt(0.400, 0.495),
                pt(0.485, 0.427),
                pt(0.559, 0.394),
                pt(0.599, 0.357),
                pt(0.643, 0.330),
                pt(0.707, 0.297),
                pt(0.741, 0.261),
                pt(0.762, 0.224),
                pt(0.778, 0.185),
                pt(0.789, 0.168),
                pt(0.757, 0.168)));

        // Jalur langsung Rektorat -> Lab Biometrik lewat jalan barat (tanpa mampir Powerhouse/Faperta)
        edges.put("G02->G04", List.of(
                pt(0.364, 0.756),   // jalur Rektorat (G02) ke Lab Biometrik (G04)
                pt(0.360, 0.773),
                pt(0.446, 0.774),
                pt(0.495, 0.772),
                pt(0.499, 0.751),
                pt(0.505, 0.744),
                pt(0.527, 0.740),
                pt(0.535, 0.733),
                pt(0.535, 0.628),
                pt(0.535, 0.622),
                pt(0.527, 0.614),
                pt(0.517, 0.610),
                pt(0.495, 0.606),
                pt(0.394, 0.598),
                pt(0.309, 0.588),
                pt(0.275, 0.584),
                pt(0.257, 0.610),
                pt(0.186, 0.604)));

        edges.put("G02->G03", List.of(
                pt(0.366, 0.760),   // jalur Rektorat (G02) ke Faperta (G03)
                pt(0.364, 0.773),
                pt(0.495, 0.772),
                pt(0.497, 0.752),
                pt(0.503, 0.744),
                pt(0.521, 0.741),
                pt(0.535, 0.735),
                pt(0.537, 0.630),
                pt(0.533, 0.620),
                pt(0.527, 0.615),
                pt(0.519, 0.611),
                pt(0.509, 0.609),
                pt(0.462, 0.605),
                pt(0.414, 0.600),
                pt(0.382, 0.594),
                pt(0.334, 0.591),
                pt(0.297, 0.589),
                pt(0.279, 0.588),
                pt(0.275, 0.596),
                pt(0.297, 0.597),
                pt(0.325, 0.602),
                pt(0.329, 0.607),
                pt(0.325, 0.614),
                pt(0.358, 0.614)));

        edges.put("G03->G04", List.of(
                pt(0.360, 0.615),   // jalur Faperta (G03) ke Lab Biometrik (G04)
                pt(0.325, 0.614),
                pt(0.325, 0.619),
                pt(0.319, 0.622),
                pt(0.320, 0.624),
                pt(0.306, 0.624),
                pt(0.300, 0.622),
                pt(0.279, 0.620),
                pt(0.265, 0.619),
                pt(0.254, 0.617),
                pt(0.237, 0.613),
                pt(0.227, 0.610),
                pt(0.206, 0.609),
                pt(0.183, 0.607)));

        edges.put("G03->G05", List.of(
                pt(0.367, 0.620),   // jalur Faperta (G03) ke Powerhouse (G05)
                pt(0.322, 0.617),
                pt(0.304, 0.625),
                pt(0.255, 0.618),
                pt(0.231, 0.653),
                pt(0.211, 0.689),
                pt(0.197, 0.723),
                pt(0.142, 0.719)));

        edges.put("G03->G06", List.of(
                pt(0.364, 0.620),   // jalur Faperta (G03) ke Data Center (G06)
                pt(0.324, 0.615),
                pt(0.328, 0.605),
                pt(0.270, 0.599),
                pt(0.283, 0.575),
                pt(0.292, 0.555),
                pt(0.321, 0.532),
                pt(0.571, 0.384),
                pt(0.594, 0.392),
                pt(0.637, 0.408)));

        edges.put("G03->G07", List.of(
                pt(0.363, 0.618),
                pt(0.324, 0.612),
                pt(0.324, 0.604),
                pt(0.294, 0.600),
                pt(0.271, 0.596),
                pt(0.283, 0.573),
                pt(0.298, 0.549),
                pt(0.332, 0.526),
                pt(0.375, 0.499),
                pt(0.425, 0.468),
                pt(0.375, 0.499),
                pt(0.375, 0.499),
                pt(0.425, 0.468),
                pt(0.474, 0.442),
                pt(0.508, 0.417),
                pt(0.540, 0.397),
                pt(0.566, 0.378),
                pt(0.598, 0.360),
                pt(0.622, 0.344),
                pt(0.660, 0.356),
                pt(0.692, 0.368),
                pt(0.728, 0.382),
                pt(0.748, 0.396),
                pt(0.791, 0.409)
        ));
        edges.put("G03->G08", List.of(
                pt(0.341, 0.609),
                pt(0.269, 0.599),
                pt(0.297, 0.550),
                pt(0.378, 0.501),
                pt(0.628, 0.345),
                pt(0.761, 0.389),
                pt(0.679, 0.417),
                pt(0.762, 0.450),
                pt(0.838, 0.418),
                pt(0.879, 0.426)
        ));
        edges.put("G03->G09", List.of(
                pt(0.362, 0.619),
                pt(0.325, 0.616),
                pt(0.330, 0.604),
                pt(0.269, 0.597),
                pt(0.284, 0.570),
                pt(0.300, 0.553),
                pt(0.330, 0.532),
                pt(0.367, 0.509),
                pt(0.398, 0.484),
                pt(0.423, 0.473),
                pt(0.444, 0.461),
                pt(0.475, 0.468),
                pt(0.500, 0.479),
                pt(0.516, 0.487),
                pt(0.601, 0.452),
                pt(0.647, 0.432),
                pt(0.677, 0.419),
                pt(0.742, 0.446),
                pt(0.785, 0.462),
                pt(0.814, 0.477),
                pt(0.862, 0.457),
                pt(0.903, 0.442),
                pt(0.935, 0.453)
        ));
        edges.put("G05->G04", List.of(
                pt(0.165, 0.721),
                pt(0.199, 0.722),
                pt(0.237, 0.649),
                pt(0.193, 0.643),
                pt(0.213, 0.621),
                pt(0.188, 0.618)));
        edges.put("G05->G06", List.of(
                pt(0.170, 0.721),
                pt(0.199, 0.722),
                pt(0.299, 0.549),
                pt(0.576, 0.381),
                pt(0.645, 0.408)));
        edges.put("G05->G07", List.of(
                pt(0.168, 0.722),
                pt(0.198, 0.724),
                pt(0.301, 0.545),
                pt(0.603, 0.363),
                pt(0.632, 0.340),
                pt(0.749, 0.385),
                pt(0.796, 0.402)));
        edges.put("G05->G08", List.of(
                pt(0.170, 0.721),
                pt(0.198, 0.723),
                pt(0.302, 0.547),
                pt(0.632, 0.342),
                pt(0.762, 0.389),
                pt(0.678, 0.420),
                pt(0.751, 0.449),
                pt(0.842, 0.416),
                pt(0.877, 0.428)));
        edges.put("G05->G09", List.of(
                pt(0.164, 0.724),
                pt(0.201, 0.726),
                pt(0.308, 0.546),
                pt(0.636, 0.343),
                pt(0.758, 0.393),
                pt(0.678, 0.421),
                pt(0.831, 0.483),
                pt(0.905, 0.443),
                pt(0.945, 0.454)));
        edges.put("G05->G10", List.of(
                pt(0.170, 0.722),
                pt(0.192, 0.722),
                pt(0.308, 0.538),
                pt(0.452, 0.459),
                pt(0.667, 0.549),
                pt(0.728, 0.516),
                pt(0.767, 0.522)));
        edges.put("G05->G11", List.of(
                pt(0.166, 0.723),
                pt(0.196, 0.726),
                pt(0.297, 0.549),
                pt(0.465, 0.461),
                pt(0.531, 0.491),
                pt(0.592, 0.463),
                pt(0.627, 0.472)));
        edges.put("G05->G12", List.of(
                pt(0.164, 0.721),
                pt(0.194, 0.724),
                pt(0.308, 0.543),
                pt(0.461, 0.461),
                pt(0.610, 0.525),
                pt(0.664, 0.490),
                pt(0.692, 0.502)));
        edges.put("G05->G13", List.of(
                pt(0.170, 0.721),
                pt(0.196, 0.723),
                pt(0.297, 0.551),
                pt(0.452, 0.464),
                pt(0.707, 0.287),
                pt(0.782, 0.179),
                pt(0.746, 0.170)));
        edges.put("G06->G05", List.of(
                pt(0.643, 0.404),
                pt(0.570, 0.384),
                pt(0.305, 0.541),
                pt(0.198, 0.723),
                pt(0.150, 0.721)));
        edges.put("G06->G07", List.of(
                pt(0.612, 0.397),
                pt(0.703, 0.372),
                pt(0.799, 0.401)));
        edges.put("G06->G08", List.of(
                pt(0.609, 0.396),
                pt(0.694, 0.368),
                pt(0.750, 0.394),
                pt(0.683, 0.422),
                pt(0.762, 0.448),
                pt(0.843, 0.418),
                pt(0.865, 0.429)));
        edges.put("G06->G09", List.of(
                pt(0.614, 0.397),
                pt(0.692, 0.367),
                pt(0.750, 0.393),
                pt(0.679, 0.421),
                pt(0.825, 0.479),
                pt(0.903, 0.445),
                pt(0.927, 0.452)));
        edges.put("G06->G10", List.of(
                pt(0.617, 0.397),
                pt(0.548, 0.421),
                pt(0.599, 0.448),
                pt(0.529, 0.483),
                pt(0.670, 0.543),
                pt(0.737, 0.513),
                pt(0.775, 0.521)));
        edges.put("G06->G11", List.of(
                pt(0.617, 0.397),
                pt(0.540, 0.425),
                pt(0.610, 0.449),
                pt(0.583, 0.462),
                pt(0.620, 0.470)));
        edges.put("G06->G12", List.of(
                pt(0.617, 0.397),
                pt(0.548, 0.420),
                pt(0.615, 0.451),
                pt(0.529, 0.487),
                pt(0.609, 0.516),
                pt(0.658, 0.493),
                pt(0.689, 0.500)));
        edges.put("G06->G13", List.of(
                pt(0.614, 0.398),
                pt(0.698, 0.370),
                pt(0.631, 0.338),
                pt(0.734, 0.265),
                pt(0.759, 0.216),
                pt(0.790, 0.164),
                pt(0.738, 0.163)));
        edges.put("G07->G06", List.of(
                pt(0.793, 0.402),
                pt(0.761, 0.391),
                pt(0.687, 0.365),
                pt(0.622, 0.393),
                pt(0.646, 0.407)));
        edges.put("G07->G08", List.of(
                pt(0.790, 0.406),
                pt(0.822, 0.422),
                pt(0.863, 0.431)));
        edges.put("G07->G09", List.of(
                pt(0.798, 0.402),
                pt(0.836, 0.416),
                pt(0.754, 0.449),
                pt(0.823, 0.476),
                pt(0.906, 0.444),
                pt(0.943, 0.455)));
        edges.put("G07->G10", List.of(
                pt(0.801, 0.402),
                pt(0.839, 0.419),
                pt(0.758, 0.447),
                pt(0.820, 0.480),
                pt(0.726, 0.516),
                pt(0.766, 0.523)));
        edges.put("G07->G11", List.of(
                pt(0.764, 0.392),
                pt(0.583, 0.460)));
        edges.put("G07->G12", List.of(
                pt(0.761, 0.392),
                pt(0.681, 0.424),
                pt(0.761, 0.457),
                pt(0.657, 0.489),
                pt(0.694, 0.499)));
        edges.put("G07->G13", List.of(
                pt(0.789, 0.402),
                pt(0.683, 0.361),
                pt(0.640, 0.343),
                pt(0.696, 0.294),
                pt(0.753, 0.240),
                pt(0.784, 0.176),
                pt(0.751, 0.168)));
        edges.put("G08->G07", List.of(
                pt(0.878, 0.431),
                pt(0.840, 0.422),
                pt(0.806, 0.407)));
        edges.put("G08->G09", List.of(
                pt(0.868, 0.433),
                pt(0.896, 0.443),
                pt(0.931, 0.454)));
        edges.put("G08->G10", List.of(
                pt(0.886, 0.437),
                pt(0.904, 0.445),
                pt(0.824, 0.473),
                pt(0.731, 0.511),
                pt(0.774, 0.523)));
        edges.put("G08->G11", List.of(
                pt(0.840, 0.420),
                pt(0.755, 0.454),
                pt(0.678, 0.426),
                pt(0.587, 0.458),
                pt(0.619, 0.471)));
        edges.put("G08->G12", List.of(
                pt(0.840, 0.419),
                pt(0.763, 0.449),
                pt(0.718, 0.468),
                pt(0.659, 0.490),
                pt(0.689, 0.499)));
        edges.put("G08->G13", List.of(
                pt(0.836, 0.418),
                pt(0.756, 0.449),
                pt(0.678, 0.420),
                pt(0.745, 0.393),
                pt(0.638, 0.342),
                pt(0.686, 0.303),
                pt(0.747, 0.252),
                pt(0.780, 0.174),
                pt(0.740, 0.166)));
        edges.put("G09->G08", List.of(
                pt(0.948, 0.457),
                pt(0.916, 0.448),
                pt(0.870, 0.433)));
        edges.put("G09->G10", List.of(
                pt(0.911, 0.444),
                pt(0.726, 0.512),
                pt(0.775, 0.525)));
        edges.put("G09->G11", List.of(
                pt(0.906, 0.443),
                pt(0.818, 0.479),
                pt(0.774, 0.462),
                pt(0.719, 0.438),
                pt(0.684, 0.424),
                pt(0.591, 0.457),
                pt(0.630, 0.469)));
        edges.put("G09->G12", List.of(
                pt(0.913, 0.442),
                pt(0.817, 0.475),
                pt(0.758, 0.453),
                pt(0.655, 0.492),
                pt(0.687, 0.500)));
        edges.put("G09->G13", List.of(
                pt(0.910, 0.443),
                pt(0.815, 0.476),
                pt(0.671, 0.423),
                pt(0.751, 0.393),
                pt(0.636, 0.343),
                pt(0.708, 0.285),
                pt(0.758, 0.221),
                pt(0.780, 0.172),
                pt(0.743, 0.168)));
        edges.put("G10->G08", List.of(
                pt(0.735, 0.512),
                pt(0.806, 0.489),
                pt(0.897, 0.450),
                pt(0.921, 0.441),
                pt(0.886, 0.435)));
        edges.put("G10->G09", List.of(
                pt(0.729, 0.514),
                pt(0.807, 0.483),
                pt(0.866, 0.460),
                pt(0.913, 0.443),
                pt(0.942, 0.454)));
        edges.put("G10->G11", List.of(
                pt(0.735, 0.513),
                pt(0.828, 0.480),
                pt(0.770, 0.457),
                pt(0.678, 0.427),
                pt(0.586, 0.458),
                pt(0.620, 0.471)));
        edges.put("G10->G12", List.of(
                pt(0.772, 0.522),
                pt(0.740, 0.513),
                pt(0.700, 0.503)));
        edges.put("G10->G13", List.of(
                pt(0.729, 0.513),
                pt(0.831, 0.477),
                pt(0.676, 0.422),
                pt(0.751, 0.392),
                pt(0.633, 0.342),
                pt(0.710, 0.287),
                pt(0.748, 0.239),
                pt(0.780, 0.170),
                pt(0.737, 0.166)));
        edges.put("G11->G10", List.of(
                pt(0.625, 0.469),
                pt(0.670, 0.485),
                pt(0.750, 0.458),
                pt(0.823, 0.481),
                pt(0.726, 0.513),
                pt(0.772, 0.519)));
        edges.put("G11->G12", List.of(
                pt(0.626, 0.471),
                pt(0.657, 0.483),
                pt(0.690, 0.496)));
        edges.put("G11->G13", List.of(
                pt(0.593, 0.460),
                pt(0.750, 0.393),
                pt(0.634, 0.342),
                pt(0.716, 0.279),
                pt(0.780, 0.188),
                pt(0.788, 0.170),
                pt(0.751, 0.168)));
        edges.put("G12->G06", List.of(
                pt(0.663, 0.488),
                pt(0.764, 0.462),
                pt(0.676, 0.426),
                pt(0.759, 0.394),
                pt(0.689, 0.366),
                pt(0.612, 0.393),
                pt(0.646, 0.408)));
        edges.put("G12->G08", List.of(
                pt(0.655, 0.493),
                pt(0.754, 0.454),
                pt(0.828, 0.423),
                pt(0.866, 0.432)));
        edges.put("G12->G11", List.of(
                pt(0.702, 0.498),
                pt(0.662, 0.489),
                pt(0.622, 0.474)));
        edges.put("G12->G13", List.of(
                pt(0.662, 0.491),
                pt(0.764, 0.457),
                pt(0.676, 0.422),
                pt(0.753, 0.390),
                pt(0.630, 0.342),
                pt(0.706, 0.295),
                pt(0.746, 0.248),
                pt(0.790, 0.166),
                pt(0.748, 0.165)));
        edges.put("G13->G07", List.of(
                pt(0.750, 0.164),
                pt(0.788, 0.169),
                pt(0.756, 0.221),
                pt(0.675, 0.306),
                pt(0.638, 0.344),
                pt(0.728, 0.378),
                pt(0.795, 0.397)));
        edges.put("G13->G06", List.of(
                pt(0.629, 0.401),
                pt(0.611, 0.395),
                pt(0.692, 0.371),
                pt(0.638, 0.343),
                pt(0.741, 0.256),
                pt(0.787, 0.164),
                pt(0.741, 0.164)));
        edges.put("G06->G09", List.of(
                pt(0.614, 0.397),
                pt(0.692, 0.367),
                pt(0.750, 0.393),
                pt(0.679, 0.421),
                pt(0.825, 0.479),
                pt(0.903, 0.445),
                pt(0.927, 0.452)));
        edges.put("G06->G10", List.of(
                pt(0.617, 0.397),
                pt(0.548, 0.421),
                pt(0.599, 0.448),
                pt(0.529, 0.483),
                pt(0.670, 0.543),
                pt(0.737, 0.513),
                pt(0.775, 0.521)));
        edges.put("G06->G11", List.of(
                pt(0.617, 0.397),
                pt(0.540, 0.425),
                pt(0.610, 0.449),
                pt(0.583, 0.462),
                pt(0.620, 0.470)));
        edges.put("G06->G12", List.of(
                pt(0.617, 0.397),
                pt(0.548, 0.420),
                pt(0.615, 0.451),
                pt(0.529, 0.487),
                pt(0.609, 0.516),
                pt(0.658, 0.493),
                pt(0.689, 0.500)));
        edges.put("G06->G13", List.of(
                pt(0.614, 0.398),
                pt(0.698, 0.370),
                pt(0.631, 0.338),
                pt(0.734, 0.265),
                pt(0.759, 0.216),
                pt(0.790, 0.164),
                pt(0.738, 0.163)));
        edges.put("G07->G06", List.of(
                pt(0.793, 0.402),
                pt(0.761, 0.391),
                pt(0.687, 0.365),
                pt(0.622, 0.393),
                pt(0.646, 0.407)));
        edges.put("G07->G08", List.of(
                pt(0.790, 0.406),
                pt(0.822, 0.422),
                pt(0.863, 0.431)));
        edges.put("G07->G09", List.of(
                pt(0.798, 0.402),
                pt(0.836, 0.416),
                pt(0.754, 0.449),
                pt(0.823, 0.476),
                pt(0.906, 0.444),
                pt(0.943, 0.455)));
        edges.put("G07->G10", List.of(
                pt(0.801, 0.402),
                pt(0.839, 0.419),
                pt(0.758, 0.447),
                pt(0.820, 0.480),
                pt(0.726, 0.516),
                pt(0.766, 0.523)));
        edges.put("G07->G11", List.of(
                pt(0.764, 0.392),
                pt(0.583, 0.460)));
        edges.put("G07->G12", List.of(
                pt(0.761, 0.392),
                pt(0.681, 0.424),
                pt(0.761, 0.457),
                pt(0.657, 0.489),
                pt(0.694, 0.499)));
        edges.put("G07->G13", List.of(
                pt(0.789, 0.402),
                pt(0.683, 0.361),
                pt(0.640, 0.343),
                pt(0.696, 0.294),
                pt(0.753, 0.240),
                pt(0.784, 0.176),
                pt(0.751, 0.168)));
        edges.put("G08->G07", List.of(
                pt(0.878, 0.431),
                pt(0.840, 0.422),
                pt(0.806, 0.407)));
        edges.put("G08->G09", List.of(
                pt(0.868, 0.433),
                pt(0.896, 0.443),
                pt(0.931, 0.454)));
        edges.put("G08->G10", List.of(
                pt(0.886, 0.437),
                pt(0.904, 0.445),
                pt(0.824, 0.473),
                pt(0.731, 0.511),
                pt(0.774, 0.523)));
        edges.put("G08->G11", List.of(
                pt(0.840, 0.420),
                pt(0.755, 0.454),
                pt(0.678, 0.426),
                pt(0.587, 0.458),
                pt(0.619, 0.471)));
        edges.put("G08->G12", List.of(
                pt(0.840, 0.419),
                pt(0.763, 0.449),
                pt(0.718, 0.468),
                pt(0.659, 0.490),
                pt(0.689, 0.499)));
        edges.put("G08->G13", List.of(
                pt(0.836, 0.418),
                pt(0.756, 0.449),
                pt(0.678, 0.420),
                pt(0.745, 0.393),
                pt(0.638, 0.342),
                pt(0.686, 0.303),
                pt(0.747, 0.252),
                pt(0.780, 0.174),
                pt(0.740, 0.166)));
        edges.put("G09->G08", List.of(
                pt(0.948, 0.457),
                pt(0.916, 0.448),
                pt(0.870, 0.433)));
        edges.put("G09->G10", List.of(
                pt(0.911, 0.444),
                pt(0.726, 0.512),
                pt(0.775, 0.525)));
        edges.put("G09->G11", List.of(
                pt(0.906, 0.443),
                pt(0.818, 0.479),
                pt(0.774, 0.462),
                pt(0.719, 0.438),
                pt(0.684, 0.424),
                pt(0.591, 0.457),
                pt(0.630, 0.469)));
        edges.put("G09->G12", List.of(
                pt(0.913, 0.442),
                pt(0.817, 0.475),
                pt(0.758, 0.453),
                pt(0.655, 0.492),
                pt(0.687, 0.500)));
        edges.put("G09->G13", List.of(
                pt(0.910, 0.443),
                pt(0.815, 0.476),
                pt(0.671, 0.423),
                pt(0.751, 0.393),
                pt(0.636, 0.343),
                pt(0.708, 0.285),
                pt(0.758, 0.221),
                pt(0.780, 0.172),
                pt(0.743, 0.168)));
        edges.put("G10->G08", List.of(
                pt(0.735, 0.512),
                pt(0.806, 0.489),
                pt(0.897, 0.450),
                pt(0.921, 0.441),
                pt(0.886, 0.435)));
        edges.put("G10->G09", List.of(
                pt(0.729, 0.514),
                pt(0.807, 0.483),
                pt(0.866, 0.460),
                pt(0.913, 0.443),
                pt(0.942, 0.454)));
        edges.put("G10->G11", List.of(
                pt(0.735, 0.513),
                pt(0.828, 0.480),
                pt(0.770, 0.457),
                pt(0.678, 0.427),
                pt(0.586, 0.458),
                pt(0.620, 0.471)));
        edges.put("G10->G12", List.of(
                pt(0.772, 0.522),
                pt(0.740, 0.513),
                pt(0.700, 0.503)));
        edges.put("G10->G13", List.of(
                pt(0.729, 0.513),
                pt(0.831, 0.477),
                pt(0.676, 0.422),
                pt(0.751, 0.392),
                pt(0.633, 0.342),
                pt(0.710, 0.287),
                pt(0.748, 0.239),
                pt(0.780, 0.170),
                pt(0.737, 0.166)));
        edges.put("G11->G10", List.of(
                pt(0.625, 0.469),
                pt(0.670, 0.485),
                pt(0.750, 0.458),
                pt(0.823, 0.481),
                pt(0.726, 0.513),
                pt(0.772, 0.519)));
        edges.put("G11->G12", List.of(
                pt(0.626, 0.471),
                pt(0.657, 0.483),
                pt(0.690, 0.496)));
        edges.put("G11->G13", List.of(
                pt(0.593, 0.460),
                pt(0.750, 0.393),
                pt(0.634, 0.342),
                pt(0.716, 0.279),
                pt(0.780, 0.188),
                pt(0.788, 0.170),
                pt(0.751, 0.168)));
        edges.put("G12->G06", List.of(
                pt(0.663, 0.488),
                pt(0.764, 0.462),
                pt(0.676, 0.426),
                pt(0.759, 0.394),
                pt(0.689, 0.366),
                pt(0.612, 0.393),
                pt(0.646, 0.408)));
        edges.put("G12->G08", List.of(
                pt(0.655, 0.493),
                pt(0.754, 0.454),
                pt(0.828, 0.423),
                pt(0.866, 0.432)));
        edges.put("G12->G11", List.of(
                pt(0.702, 0.498),
                pt(0.662, 0.489),
                pt(0.622, 0.474)));
        edges.put("G12->G13", List.of(
                pt(0.662, 0.491),
                pt(0.764, 0.457),
                pt(0.676, 0.422),
                pt(0.753, 0.390),
                pt(0.630, 0.342),
                pt(0.706, 0.295),
                pt(0.746, 0.248),
                pt(0.790, 0.166),
                pt(0.748, 0.165)));
        edges.put("G13->G07", List.of(
                pt(0.750, 0.164),
                pt(0.788, 0.169),
                pt(0.756, 0.221),
                pt(0.675, 0.306),
                pt(0.638, 0.344),
                pt(0.728, 0.378),
                pt(0.795, 0.397)));
        edges.put("G13->G06", List.of(
                pt(0.629, 0.401),
                pt(0.611, 0.395),
                pt(0.692, 0.371),
                pt(0.638, 0.343),
                pt(0.741, 0.256),
                pt(0.787, 0.164),
                pt(0.741, 0.164)));

        edges.put("G03->G10", List.of(
                pt(0.327, 0.613),
                pt(0.327, 0.606),
                pt(0.274, 0.602),
                pt(0.309, 0.538),
                pt(0.455, 0.458),
                pt(0.535, 0.490),
                pt(0.586, 0.514),
                pt(0.668, 0.547),
                pt(0.724, 0.517),
                pt(0.742, 0.513)
        ));
        edges.put("G03->G11", List.of(
                pt(0.362, 0.619),
                pt(0.326, 0.615),
                pt(0.325, 0.605),
                pt(0.287, 0.601),
                pt(0.271, 0.599),
                pt(0.279, 0.583),
                pt(0.292, 0.559),
                pt(0.310, 0.537),
                pt(0.343, 0.523),
                pt(0.375, 0.502),
                pt(0.405, 0.484),
                pt(0.429, 0.471),
                pt(0.449, 0.458),
                pt(0.480, 0.470),
                pt(0.516, 0.485),
                pt(0.556, 0.470),
                pt(0.583, 0.455),
                pt(0.628, 0.470)
        ));
        edges.put("G03->G12", List.of(
                pt(0.367, 0.621),
                pt(0.323, 0.615),
                pt(0.326, 0.605),
                pt(0.271, 0.597),
                pt(0.280, 0.579),
                pt(0.295, 0.555),
                pt(0.320, 0.538),
                pt(0.343, 0.520),
                pt(0.375, 0.500),
                pt(0.405, 0.485),
                pt(0.423, 0.472),
                pt(0.447, 0.459),
                pt(0.518, 0.486),
                pt(0.557, 0.500),
                pt(0.590, 0.517),
                pt(0.623, 0.503),
                pt(0.647, 0.490),
                pt(0.685, 0.502)
        ));
        edges.put("G03->G13", List.of(
                pt(0.363, 0.618),
                pt(0.327, 0.611),
                pt(0.327, 0.601),
                pt(0.291, 0.599),
                pt(0.271, 0.597),
                pt(0.281, 0.578),
                pt(0.302, 0.547),
                pt(0.340, 0.523),
                pt(0.384, 0.500),
                pt(0.425, 0.475),
                pt(0.458, 0.452),
                pt(0.497, 0.424),
                pt(0.538, 0.400),
                pt(0.579, 0.374),
                pt(0.622, 0.346),
                pt(0.663, 0.317),
                pt(0.702, 0.292),
                pt(0.733, 0.259),
                pt(0.753, 0.232),
                pt(0.771, 0.194),
                pt(0.779, 0.179),
                pt(0.743, 0.172)
        ));
        edges.put("G04->G02", List.of(
                pt(0.186, 0.604),
                pt(0.214, 0.613),
                pt(0.195, 0.638),
                pt(0.238, 0.642),
                pt(0.142, 0.822),
                pt(0.146, 0.846),
                pt(0.229, 0.849),
                pt(0.235, 0.845),
                pt(0.238, 0.781),
                pt(0.250, 0.775),
                pt(0.359, 0.775),
                pt(0.364, 0.756)
        ));
        edges.put("G04->G05", List.of(
                pt(0.216, 0.609),
                pt(0.199, 0.636),
                pt(0.235, 0.642),
                pt(0.193, 0.724),
                pt(0.154, 0.720)
        ));
        edges.put("G04->G06", List.of(
                pt(0.217, 0.610),
                pt(0.201, 0.634),
                pt(0.237, 0.639),
                pt(0.305, 0.544),
                pt(0.578, 0.382),
                pt(0.641, 0.405)
        ));
        edges.put("G04->G07", List.of(
                pt(0.218, 0.612),
                pt(0.199, 0.639),
                pt(0.238, 0.640),
                pt(0.304, 0.538),
                pt(0.564, 0.390),
                pt(0.578, 0.378),
                pt(0.608, 0.393),
                pt(0.672, 0.371),
                pt(0.744, 0.383),
                pt(0.777, 0.392),
                pt(0.790, 0.396)
        ));
        edges.put("G04->G08", List.of(
                pt(0.219, 0.612),
                pt(0.204, 0.636),
                pt(0.239, 0.642),
                pt(0.301, 0.549),
                pt(0.503, 0.422),
                pt(0.575, 0.382),
                pt(0.611, 0.397),
                pt(0.677, 0.368),
                pt(0.752, 0.388),
                pt(0.685, 0.415),
                pt(0.752, 0.447),
                pt(0.839, 0.419),
                pt(0.859, 0.424)
        ));
        edges.put("G04->G09", List.of(
                pt(0.214, 0.613),
                pt(0.197, 0.639),
                pt(0.241, 0.641),
                pt(0.296, 0.553),
                pt(0.382, 0.503),
                pt(0.510, 0.426),
                pt(0.626, 0.342),
                pt(0.754, 0.386),
                pt(0.677, 0.417),
                pt(0.830, 0.477),
                pt(0.920, 0.438),
                pt(0.944, 0.450)
        ));
        edges.put("G04->G10", List.of(
                pt(0.219, 0.609),
                pt(0.197, 0.638),
                pt(0.241, 0.639),
                pt(0.324, 0.531),
                pt(0.472, 0.441),
                pt(0.629, 0.340),
                pt(0.752, 0.386),
                pt(0.682, 0.419),
                pt(0.821, 0.476),
                pt(0.741, 0.509),
                pt(0.774, 0.522)
        ));
        edges.put("G04->G11", List.of(
                pt(0.216, 0.612),
                pt(0.201, 0.636),
                pt(0.240, 0.642),
                pt(0.298, 0.543),
                pt(0.463, 0.459),
                pt(0.519, 0.486),
                pt(0.604, 0.455),
                pt(0.626, 0.468)
        ));
        edges.put("G04->G12", List.of(
                pt(0.219, 0.614),
                pt(0.196, 0.639),
                pt(0.241, 0.645),
                pt(0.307, 0.540),
                pt(0.455, 0.458),
                pt(0.602, 0.520),
                pt(0.660, 0.491),
                pt(0.688, 0.499)
        ));
        edges.put("G04->G13", List.of(
                pt(0.214, 0.614),
                pt(0.202, 0.641),
                pt(0.241, 0.645),
                pt(0.292, 0.550),
                pt(0.479, 0.441),
                pt(0.711, 0.282),
                pt(0.783, 0.175),
                pt(0.743, 0.168)
        ));

        edges.put("G11->G12", List.of(
                pt(0.310, 0.525),
                pt(0.340, 0.495),
                pt(0.365, 0.470)));

        edges.put("G11->G10", List.of(
                pt(0.310, 0.525),
                pt(0.275, 0.575),
                pt(0.305, 0.595),
                pt(0.355, 0.625),
                pt(0.415, 0.575),
                pt(0.425, 0.525)));

        edges.put("G12->G06", List.of(
                pt(0.365, 0.470),
                pt(0.345, 0.445),
                pt(0.350, 0.425)));

        edges.put("G06->G07", List.of(
                pt(0.616, 0.398),   // jalur Data Center (G06) ke GD Labtek 1 (G07)
                pt(0.641, 0.383),
                pt(0.677, 0.371),
                pt(0.700, 0.366),
                pt(0.728, 0.380),
                pt(0.747, 0.390),
                pt(0.762, 0.392)));

        edges.put("G06->G12", List.of(
                pt(0.651, 0.410),   // jalur Data Center (G06) ke GD Labtek Elektro (G12)
                pt(0.747, 0.449),
                pt(0.667, 0.481),
                pt(0.686, 0.491)));

        edges.put("G07->G08", List.of(
                pt(0.765, 0.389),   // jalur GD Labtek 1 (G07) ke Gedung Informatika (G08)
                pt(0.721, 0.404),
                pt(0.683, 0.421),
                pt(0.747, 0.451),
                pt(0.841, 0.414),
                pt(0.860, 0.426)));

        edges.put("G12->G08", List.of(
                pt(0.683, 0.494),   // jalur GD Labtek Elektro (G12) ke Gedung Informatika (G08)
                pt(0.654, 0.487),
                pt(0.830, 0.416),
                pt(0.860, 0.428)));

        edges.put("G08->G09", List.of(
                pt(0.875, 0.426),   // jalur Gedung Informatika (G08) ke Gedung Sipil (G09)
                pt(0.938, 0.449)));

        edges.put("G09->G10", List.of(
                pt(0.775, 0.515),   // jalur Gedung Sipil (G09) ke Labtek Sipil (G10)
                pt(0.748, 0.502),
                pt(0.871, 0.452),
                pt(0.905, 0.440),
                pt(0.940, 0.452)));

        edges.put("G08->G10", List.of(
                pt(0.875, 0.426),   // jalur Gedung Informatika (G08) ke Labtek Sipil (G10)
                pt(0.902, 0.438),
                pt(0.822, 0.473),
                pt(0.726, 0.512),
                pt(0.765, 0.519)));

        edges.put("G06->G13", List.of(
                pt(0.638, 0.398),   // jalur Data Center (G06) ke Rusunawa (G13)
                pt(0.627, 0.390),
                pt(0.605, 0.381),
                pt(0.589, 0.373),
                pt(0.617, 0.355),
                pt(0.640, 0.331),
                pt(0.676, 0.311),
                pt(0.701, 0.292),
                pt(0.725, 0.269),
                pt(0.746, 0.243),
                pt(0.765, 0.211),
                pt(0.779, 0.184),
                pt(0.784, 0.166),
                pt(0.748, 0.161)));

        edges.put("G07->G13", List.of(
                pt(0.774, 0.393),   // jalur GD Labtek 1 (G07) ke Rusunawa (G13)
                pt(0.755, 0.387),
                pt(0.717, 0.375),
                pt(0.634, 0.340),
                pt(0.691, 0.297),
                pt(0.715, 0.278),
                pt(0.744, 0.255),
                pt(0.755, 0.230),
                pt(0.774, 0.201),
                pt(0.784, 0.174),
                pt(0.787, 0.164),
                pt(0.742, 0.160)));

        return Collections.unmodifiableMap(edges);
    }

    private static Point2D.Double pt(double origX, double origY) {
        return new Point2D.Double(mapX(origX), origY);
    }

    private static final class BuildingAnchor {
        private final String shortName;
        private final double pinX;
        private final double pinY;
        private final double labelX;
        private final double labelY;

        private BuildingAnchor(String shortName, double pinX, double pinY, double labelX, double labelY) {
            this.shortName = shortName;
            this.pinX = pinX;
            this.pinY = pinY;
            this.labelX = labelX;
            this.labelY = labelY;
        }
    }
}
