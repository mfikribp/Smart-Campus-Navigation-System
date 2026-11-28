package ui;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.Timer;

import model.Location;
import model.Room;

/**
 * Schematic vector campus map — draws buildings, paths and greenery as
 * lightweight 2-D shapes. No raster image dependency.
 *
 * Visual language: archival-academic / spatial-hardware.
 * Reference: Apple HIG (clarity + depth), IBM Carbon (accessibility).
 */
public class SchematicMapPanel extends JPanel {

    // ── Palette (light only; dark is toggled via setDarkMode) ──────────────
    private static final Color BG_LIGHT       = new Color(0xF4, 0xF5, 0xF0);
    private static final Color BG_DARK        = new Color(0x1A, 0x20, 0x1A);
    private static final Color BUILDING_FILL  = new Color(0xD6, 0xDD, 0xD0);
    private static final Color BUILDING_FILL_D= new Color(0x2E, 0x3A, 0x2E);
    private static final Color BUILDING_STROKE= new Color(0xAA, 0xB5, 0xA4);
    private static final Color BUILDING_STROKE_D = new Color(0x4A, 0x5A, 0x4A);
    private static final Color PATH_COLOR     = new Color(0xE8, 0xEB, 0xE2);
    private static final Color PATH_COLOR_D   = new Color(0x28, 0x33, 0x28);
    private static final Color TREE_FILL      = new Color(0xC8, 0xD5, 0xBE);
    private static final Color TREE_FILL_D    = new Color(0x2A, 0x3D, 0x2A);
    private static final Color TREE_STROKE    = new Color(0xA8, 0xBB, 0x9C);
    private static final Color LABEL_DARK     = new Color(0x1C, 0x24, 0x1C);
    private static final Color LABEL_DARK_D   = new Color(0xD0, 0xDC, 0xD0);
    private static final Color LABEL_MUTED    = new Color(0x6B, 0x7A, 0x65);
    private static final Color LABEL_MUTED_D  = new Color(0x7A, 0x92, 0x7A);

    private static final Color ROUTE_COLOR    = new Color(0x2D, 0x5A, 0x27);
    private static final Color ROUTE_DASH     = new Color(0x5A, 0xA0, 0x52, 200);
    private static final Color PIN_START      = new Color(0x2D, 0x5A, 0x27);
    private static final Color PIN_DEST       = new Color(0xC0, 0x39, 0x2B);
    private static final Color SELECTED_FILL  = new Color(0x2D, 0x5A, 0x27);
    private static final Color SELECTED_LABEL_BG = new Color(0x2D, 0x5A, 0x27);

    // ── Zoom / pan state ───────────────────────────────────────────────────
    private double zoom  = 1.0;
    private double panX  = 0.0;
    private double panY  = 0.0;
    private Point  dragStart;

    // ── Route / selection state ────────────────────────────────────────────
    private List<String> activePath = Collections.emptyList();
    private String startId;
    private String destId;
    private String highlightId;
    private float  dashPhase = 0f;
    private float  pulse     = 0f;

    private final Timer animTimer;
    private boolean dark = false;

    // ── Zoom buttons ───────────────────────────────────────────────────────
    private final Rectangle2D.Double btnZoomIn  = new Rectangle2D.Double();
    private final Rectangle2D.Double btnZoomOut = new Rectangle2D.Double();
    private final Rectangle2D.Double btnReset   = new Rectangle2D.Double();
    private int hoveredBtn = 0; // 1=in, 2=out, 3=reset

    // ── Building definitions (normalised 0..1 within schematic canvas) ─────
    private static final Map<String, Building> BUILDINGS = buildBuildings();
    // ── Tree cluster positions ─────────────────────────────────────────────
    private static final List<double[]> TREES = buildTrees();
    // ── Path edge waypoints ────────────────────────────────────────────────
    private static final Map<String, List<double[]>> EDGES = buildEdges();

    public SchematicMapPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(620, 400));

        animTimer = new Timer(40, e -> {
            boolean repaint = false;
            if (activePath.size() >= 2) {
                dashPhase -= 1.2f;
                if (dashPhase < 0f) dashPhase += 24f;
                repaint = true;
            }
            if (highlightId != null || startId != null || destId != null) {
                pulse = (pulse + 0.08f) % (float)(Math.PI * 2);
                repaint = true;
            }
            if (repaint) this.repaint();
        });
        animTimer.setCoalesce(true);

        MouseAdapter ma = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                Point p = e.getPoint();
                if (btnZoomIn.contains(p))  { adjustZoom(+0.25); return; }
                if (btnZoomOut.contains(p)) { adjustZoom(-0.25); return; }
                if (btnReset.contains(p))   { resetView(); return; }
                if (zoom > 1.01) { dragStart = p; setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR)); }
            }
            @Override public void mouseReleased(MouseEvent e) { dragStart = null; updateCursor(e.getPoint()); }
            @Override public void mouseDragged(MouseEvent e) {
                if (dragStart != null) {
                    panX += e.getX() - dragStart.x;
                    panY += e.getY() - dragStart.y;
                    clampPan(); dragStart = e.getPoint(); repaint();
                }
            }
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getPoint()); }
            @Override public void mouseExited(MouseEvent e) { if (hoveredBtn != 0) { hoveredBtn = 0; repaint(); } }
        };
        addMouseListener(ma);
        addMouseMotionListener(ma);
        addMouseWheelListener(e -> adjustZoom(e.getWheelRotation() < 0 ? 0.15 : -0.15));
    }

    // ── Public API ─────────────────────────────────────────────────────────

    public void setDarkMode(boolean dark) { this.dark = dark; repaint(); }

    public void showRoute(List<Location> locations) {
        List<String> ids = new ArrayList<>();
        for (Location l : locations) {
            String bid = resolve(l);
            if (bid != null && (ids.isEmpty() || !ids.get(ids.size()-1).equals(bid))) ids.add(bid);
        }
        activePath = ids;
        startId    = ids.isEmpty() ? null : ids.get(0);
        destId     = ids.size() < 2 ? null : ids.get(ids.size()-1);
        highlightId = null;
        if (ids.size() >= 2) animTimer.start(); else { animTimer.stop(); repaint(); }
        repaint();
    }

    public void showEndpoints(Location s, Location d) {
        activePath = Collections.emptyList();
        startId  = resolve(s);
        destId   = resolve(d);
        highlightId = null;
        pulse = 0f;
        animTimer.start();
        repaint();
    }

    public void highlight(Location l) {
        highlightId = resolve(l);
        activePath = Collections.emptyList();
        startId = null; destId = null;
        pulse = 0f;
        if (highlightId != null) animTimer.start();
        repaint();
    }

    public void clear() {
        activePath = Collections.emptyList();
        startId = destId = highlightId = null;
        animTimer.stop(); repaint();
    }

    // ── Painting ───────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        int W = getWidth(), H = getHeight();
        if (W <= 0 || H <= 0) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Panel background
        g2.setColor(dark ? new Color(0x14, 0x1A, 0x14) : new Color(0xF6, 0xF7, 0xF2));
        g2.fillRoundRect(0, 0, W - 1, H - 1, 12, 12);

        // Border
        g2.setColor(dark ? new Color(0x2E, 0x3E, 0x2E) : new Color(0xCC, 0xD5, 0xC4));
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, W - 1, H - 1, 12, 12);

        // Clipped schematic area
        Shape oldClip = g2.getClip();
        g2.setClip(new RoundRectangle2D.Double(1, 1, W - 2, H - 2, 12, 12));

        // Transform: schematic canvas is 1000×650 logical units
        double scaleX = (W - 2) / 1000.0 * zoom;
        double scaleY = (H - 2) / 650.0  * zoom;
        double offX   = (W - 1000.0 * scaleX) / 2.0 + panX;
        double offY   = (H - 650.0  * scaleY) / 2.0 + panY;

        drawTrees(g2, scaleX, scaleY, offX, offY);
        drawPaths(g2, scaleX, scaleY, offX, offY);
        drawBuildings(g2, scaleX, scaleY, offX, offY);
        drawRoute(g2, scaleX, scaleY, offX, offY);
        drawPins(g2, scaleX, scaleY, offX, offY);

        g2.setClip(oldClip);

        // Legend
        drawLegend(g2, W, H);
        // Controls
        drawControls(g2, W, H);

        g2.dispose();
    }

    private void drawTrees(Graphics2D g2, double sx, double sy, double ox, double oy) {
        Color fill   = dark ? TREE_FILL_D   : TREE_FILL;
        Color stroke = dark ? new Color(0x3A, 0x52, 0x3A) : TREE_STROKE;
        g2.setStroke(new BasicStroke(1f));
        for (double[] t : TREES) {
            double cx = ox + t[0] * sx;
            double cy = oy + t[1] * sy;
            double r  = t[2] * Math.min(sx, sy);
            g2.setColor(fill);
            g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
            g2.setColor(stroke);
            g2.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        }
    }

    private void drawPaths(Graphics2D g2, double sx, double sy, double ox, double oy) {
        Color pc = dark ? PATH_COLOR_D : PATH_COLOR;
        // Central roundabout
        double cx = ox + 500 * sx, cy = oy + 340 * sy;
        double r  = 28 * Math.min(sx, sy);
        g2.setColor(pc);
        g2.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g2.setColor(dark ? new Color(0x38, 0x4A, 0x38) : new Color(0xD8, 0xDD, 0xD0));
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));

        // Path spokes
        g2.setColor(pc);
        float pw = (float)(14 * Math.min(sx, sy));
        g2.setStroke(new BasicStroke(pw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        // Top path: G01 entrance → roundabout
        drawPathLine(g2, sx, sy, ox, oy, 230, 290, 230, 340, 500, 340);
        // G02 path → roundabout
        drawPathLine(g2, sx, sy, ox, oy, 630, 320, 540, 340, 500, 340);
        // G03 path
        drawPathLine(g2, sx, sy, ox, oy, 475, 490, 475, 420, 500, 340);
        // G04 path
        drawPathLine(g2, sx, sy, ox, oy, 190, 490, 230, 490, 230, 420, 350, 390, 500, 340);
        // top horizontal corridor
        drawPathLine(g2, sx, sy, ox, oy, 230, 290, 310, 230, 490, 230, 630, 320);
    }

    private void drawPathLine(Graphics2D g2, double sx, double sy, double ox, double oy, double... coords) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(ox + coords[0]*sx, oy + coords[1]*sy);
        for (int i = 2; i < coords.length; i += 2)
            p.lineTo(ox + coords[i]*sx, oy + coords[i+1]*sy);
        g2.draw(p);
    }

    private void drawBuildings(Graphics2D g2, double sx, double sy, double ox, double oy) {
        for (Map.Entry<String, Building> e : BUILDINGS.entrySet()) {
            String id = e.getKey();
            Building b = e.getValue();
            boolean selected   = id.equals(highlightId);
            boolean isStart    = id.equals(startId);
            boolean isDest     = id.equals(destId);
            boolean highlighted = selected || isStart || isDest;

            double bx = ox + b.x * sx;
            double by = oy + b.y * sy;
            double bw = b.w * sx;
            double bh = b.h * sy;
            RoundRectangle2D.Double rect = new RoundRectangle2D.Double(bx, by, bw, bh, 6, 6);

            if (highlighted) {
                g2.setColor(dark ? new Color(0x2D, 0x5A, 0x27, 50) : new Color(0x2D, 0x5A, 0x27, 30));
                g2.fill(new RoundRectangle2D.Double(bx - 3, by - 3, bw + 6, bh + 6, 10, 10));
            }

            g2.setColor(dark ? BUILDING_FILL_D : BUILDING_FILL);
            g2.fill(rect);

            if (highlighted) {
                g2.setColor(new Color(0x2D, 0x5A, 0x27, 180));
                g2.setStroke(new BasicStroke(1.8f));
            } else {
                g2.setColor(dark ? BUILDING_STROKE_D : BUILDING_STROKE);
                g2.setStroke(new BasicStroke(1f));
            }
            g2.draw(rect);

            // Label chip
            drawBuildingLabel(g2, id, b, highlighted, isStart, isDest, ox, oy, sx, sy);
        }
    }

    private void drawBuildingLabel(Graphics2D g2, String id, Building b,
                                   boolean highlighted, boolean isStart, boolean isDest,
                                   double ox, double oy, double sx, double sy) {
        double cx = ox + (b.x + b.w / 2.0) * sx;
        double labelY;
        boolean above = b.labelAbove;
        if (above) {
            labelY = oy + b.y * sy - 8;
        } else {
            labelY = oy + (b.y + b.h / 2.0) * sy;
        }

        String text = id + "  " + b.shortName;
        Font f = new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, (int)(11 * Math.min(sx, sy) * 1.8)));
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text);
        int th = fm.getHeight();
        int px = 8, py = 4;
        double bx = cx - (tw + px * 2) / 2.0;
        double by = above ? labelY - th - py : labelY - th / 2.0;

        Color chipBg = (isStart || isDest)
                ? SELECTED_LABEL_BG
                : (highlighted ? new Color(0x2D, 0x5A, 0x27) : (dark ? new Color(0x28, 0x35, 0x28, 230) : new Color(0xFF, 0xFF, 0xFF, 240)));
        Color chipFg = (highlighted || isStart || isDest)
                ? Color.WHITE
                : (dark ? LABEL_DARK_D : LABEL_DARK);
        Color chipBorder = (isStart || isDest || highlighted)
                ? new Color(0x2D, 0x5A, 0x27, 100)
                : (dark ? new Color(0x40, 0x55, 0x40, 100) : new Color(0xCC, 0xD4, 0xC2, 160));

        g2.setColor(chipBg);
        g2.fill(new RoundRectangle2D.Double(bx, by, tw + px * 2, th + py, th + py, th + py));
        g2.setColor(chipBorder);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(bx, by, tw + px * 2, th + py, th + py, th + py));
        g2.setColor(chipFg);
        g2.drawString(text, (int)(bx + px), (int)(by + py / 2.0 + fm.getAscent()));
    }

    private void drawRoute(Graphics2D g2, double sx, double sy, double ox, double oy) {
        if (activePath.size() < 2) return;
        List<double[]> pts = new ArrayList<>();
        for (int i = 0; i < activePath.size() - 1; i++) {
            String from = activePath.get(i), to = activePath.get(i + 1);
            List<double[]> seg = getEdge(from, to);
            for (int j = 0; j < seg.size(); j++) {
                if (i > 0 && j == 0) continue;
                pts.add(seg.get(j));
            }
        }
        if (pts.size() < 2) return;

        Path2D.Double path = new Path2D.Double();
        path.moveTo(ox + pts.get(0)[0]*sx, oy + pts.get(0)[1]*sy);
        for (int i = 1; i < pts.size(); i++)
            path.lineTo(ox + pts.get(i)[0]*sx, oy + pts.get(i)[1]*sy);

        float lw = Math.max(3f, (float)(6 * Math.min(sx, sy)));

        // white halo
        g2.setColor(new Color(255, 255, 255, 200));
        g2.setStroke(new BasicStroke(lw + 4, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);

        // solid green route
        g2.setColor(ROUTE_COLOR);
        g2.setStroke(new BasicStroke(lw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(path);

        // animated dash
        g2.setColor(ROUTE_DASH);
        g2.setStroke(new BasicStroke(Math.max(1.5f, lw * 0.4f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[]{6f, 14f}, dashPhase));
        g2.draw(path);
    }

    private void drawPins(Graphics2D g2, double sx, double sy, double ox, double oy) {
        if (highlightId != null && !highlightId.equals(startId) && !highlightId.equals(destId))
            drawPin(g2, highlightId, new Color(0x1A, 0x7A, 0x4A), sx, sy, ox, oy);
        if (startId != null && startId.equals(destId)) { drawPin(g2, startId, PIN_DEST, sx, sy, ox, oy); return; }
        if (startId != null) drawPin(g2, startId, PIN_START, sx, sy, ox, oy);
        if (destId   != null) drawPin(g2, destId,  PIN_DEST,  sx, sy, ox, oy);
    }

    private void drawPin(Graphics2D g2, String id, Color color, double sx, double sy, double ox, double oy) {
        Building b = BUILDINGS.get(id);
        if (b == null) return;
        double px = ox + (b.x + b.w / 2.0) * sx;
        double py = oy + b.y * sy;
        double r  = Math.max(6.5, 10 * Math.min(sx, sy));

        // pulse ring
        double wave = (Math.sin(pulse) + 1) * 0.5;
        double rr = r * (1.1 + wave * 0.8);
        int alpha = (int)((1.0 - wave) * 130);
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), alpha));
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(new Ellipse2D.Double(px - rr, py - rr * 0.5, rr * 2, rr));

        // shadow
        g2.setColor(new Color(0, 0, 0, 40));
        g2.fill(new Ellipse2D.Double(px - r * 0.5, py - r * 0.22, r, r * 0.44));

        double headY = py - r * 1.4;
        Path2D.Double pin = new Path2D.Double();
        pin.moveTo(px, py);
        pin.curveTo(px - r*0.9, py - r*0.65, px - r, headY + r*0.2, px - r, headY);
        pin.curveTo(px - r, headY - r*0.85, px - r*0.45, headY - r, px, headY - r);
        pin.curveTo(px + r*0.45, headY - r, px + r, headY - r*0.85, px + r, headY);
        pin.curveTo(px + r, headY + r*0.2, px + r*0.9, py - r*0.65, px, py);
        pin.closePath();

        g2.setColor(color);
        g2.fill(pin);
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(pin);
        double dr = r * 0.35;
        g2.fill(new Ellipse2D.Double(px - dr, headY - dr, dr * 2, dr * 2));
    }

    private void drawLegend(Graphics2D g2, int W, int H) {
        int x = 16, y = H - 28;
        Color fg = dark ? new Color(0x8A, 0xA0, 0x8A) : new Color(0x8A, 0x9A, 0x82);
        Font f = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();

        Object[][] items = {
            {dark ? BUILDING_FILL_D : BUILDING_FILL, dark ? BUILDING_STROKE_D : BUILDING_STROKE, "Gedung"},
            {dark ? PATH_COLOR_D : PATH_COLOR,       dark ? new Color(0x38,0x4A,0x38) : new Color(0xCC,0xD5,0xC4), "Jalur pejalan kaki"},
            {dark ? TREE_FILL_D : TREE_FILL,         dark ? new Color(0x3A,0x52,0x3A) : TREE_STROKE, "Area hijau"},
        };
        for (Object[] item : items) {
            g2.setColor((Color) item[0]);
            g2.fillRect(x, y - 8, 12, 10);
            g2.setColor((Color) item[1]);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRect(x, y - 8, 12, 10);
            g2.setColor(fg);
            g2.drawString((String) item[2], x + 15, y);
            x += fm.stringWidth((String) item[2]) + 36;
        }
        // Note
        g2.setColor(fg);
        String note = "Denah disederhanakan";
        g2.drawString(note, W - g2.getFontMetrics().stringWidth(note) - 12, H - 12);
    }

    private void drawControls(Graphics2D g2, int W, int H) {
        double bSize = 28;
        double margin = 12;
        double bx = W - margin - bSize;

        // North indicator (top-right)
        double nX = bx, nY = margin;
        Color btnBg = dark ? new Color(0x20, 0x2C, 0x20, 230) : new Color(0xFF, 0xFF, 0xFF, 240);
        Color btnBorder = dark ? new Color(0x3A, 0x50, 0x3A) : new Color(0xCC, 0xD5, 0xC4);
        g2.setColor(btnBg);
        g2.fill(new RoundRectangle2D.Double(nX, nY, bSize, bSize, 8, 8));
        g2.setColor(btnBorder);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(nX, nY, bSize, bSize, 8, 8));
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g2.setColor(dark ? new Color(0xC0, 0xD0, 0xC0) : new Color(0x2D, 0x5A, 0x27));
        g2.drawString("N", (int)(nX + 9), (int)(nY + 18));

        // Zoom + / -
        btnZoomIn.setRect(bx, H - margin - bSize * 2 - 4, bSize, bSize);
        btnZoomOut.setRect(bx, H - margin - bSize, bSize, bSize);
        btnReset.setRect(nX, nY, bSize, bSize);

        drawIconBtn(g2, btnZoomIn,  btnBg, hoveredBtn == 1 ? new Color(0x2D,0x5A,0x27,80) : btnBg, btnBorder, "+", dark);
        drawIconBtn(g2, btnZoomOut, btnBg, hoveredBtn == 2 ? new Color(0x2D,0x5A,0x27,80) : btnBg, btnBorder, "−", dark);

        // reset/locate
        double rstX = bx, rstY = H - margin - bSize * 3 - 8;
        btnReset.setRect(rstX, rstY, bSize, bSize);
        g2.setColor(hoveredBtn == 3 ? new Color(0x2D,0x5A,0x27,80) : btnBg);
        g2.fill(new RoundRectangle2D.Double(rstX, rstY, bSize, bSize, 8, 8));
        g2.setColor(btnBorder);
        g2.draw(new RoundRectangle2D.Double(rstX, rstY, bSize, bSize, 8, 8));
        g2.setColor(dark ? new Color(0xC0,0xD0,0xC0) : new Color(0x2D,0x5A,0x27));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        double rstCx = rstX + bSize/2.0, rstCy = rstY + bSize/2.0;
        double rr2 = 5;
        g2.draw(new Ellipse2D.Double(rstCx - rr2, rstCy - rr2, rr2*2, rr2*2));
        g2.drawLine((int)rstCx, (int)(rstCy - rr2 - 3), (int)rstCx, (int)(rstCy - rr2 + 1));
        g2.drawLine((int)rstCx, (int)(rstCy + rr2 - 1), (int)rstCx, (int)(rstCy + rr2 + 3));
        g2.drawLine((int)(rstCx - rr2 - 3), (int)rstCy, (int)(rstCx - rr2 + 1), (int)rstCy);
        g2.drawLine((int)(rstCx + rr2 - 1), (int)rstCy, (int)(rstCx + rr2 + 3), (int)rstCy);
    }

    private void drawIconBtn(Graphics2D g2, Rectangle2D.Double r,
            Color bg, Color hoverBg, Color border, String symbol, boolean dk) {
        g2.setColor(hoverBg);
        g2.fill(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 8, 8));
        g2.setColor(border);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(r.x, r.y, r.width, r.height, 8, 8));
        g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(dk ? new Color(0xC0,0xD0,0xC0) : new Color(0x2D,0x5A,0x27));
        g2.drawString(symbol,
                (int)(r.x + (r.width - fm.stringWidth(symbol)) / 2.0),
                (int)(r.y + (r.height - fm.getHeight()) / 2.0 + fm.getAscent()));
    }

    // ── Interactions ───────────────────────────────────────────────────────

    private void adjustZoom(double delta) {
        zoom = Math.max(1.0, Math.min(2.8, zoom + delta));
        if (zoom <= 1.01) { zoom = 1.0; panX = 0; panY = 0; }
        else clampPan();
        repaint();
    }

    private void resetView() { zoom = 1.0; panX = 0; panY = 0; repaint(); }

    private void clampPan() {
        double mx = getWidth()  * (zoom - 1) * 0.55;
        double my = getHeight() * (zoom - 1) * 0.55;
        panX = Math.max(-mx, Math.min(mx, panX));
        panY = Math.max(-my, Math.min(my, panY));
    }

    private void updateHover(Point p) {
        int next = 0;
        if (btnZoomIn.contains(p))  next = 1;
        else if (btnZoomOut.contains(p)) next = 2;
        else if (btnReset.contains(p))   next = 3;
        if (next != hoveredBtn) { hoveredBtn = next; repaint(); }
        updateCursor(p);
    }

    private void updateCursor(Point p) {
        if (btnZoomIn.contains(p) || btnZoomOut.contains(p) || btnReset.contains(p))
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        else if (zoom > 1.01)
            setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        else
            setCursor(Cursor.getDefaultCursor());
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private static String resolve(Location l) {
        if (l == null) return null;
        if (l instanceof Room r) return r.getBuildingId();
        return l.getId();
    }

    private static List<double[]> getEdge(String from, String to) {
        List<double[]> d = EDGES.get(from + ">" + to);
        if (d != null) return d;
        List<double[]> r = EDGES.get(to + ">" + from);
        if (r != null) { List<double[]> rev = new ArrayList<>(r); Collections.reverse(rev); return rev; }
        Building a = BUILDINGS.get(from), b = BUILDINGS.get(to);
        if (a != null && b != null)
            return List.of(new double[]{a.x+a.w/2, a.y+a.h/2}, new double[]{b.x+b.w/2, b.y+b.h/2});
        return Collections.emptyList();
    }

    // ── Static data ────────────────────────────────────────────────────────

    private static Map<String, Building> buildBuildings() {
        Map<String, Building> m = new LinkedHashMap<>();
        // G01 Rektorat — top-left
        m.put("G01", new Building(90, 115, 220, 140, "Rektorat", false));
        // G02 Fak.Teknik — top-right, L-shaped approximated as rectangle
        m.put("G02", new Building(530, 60, 390, 230, "Fak. Teknik", false));
        // G03 Perpustakaan — center-bottom
        m.put("G03", new Building(380, 460, 200, 110, "Perpustakaan", true));
        // G04 Kantin — bottom-left
        m.put("G04", new Building(90, 440, 160, 100, "Kantin", false));
        // G05 GOR — far right bottom
        m.put("G05", new Building(810, 450, 155, 110, "GOR", false));
        return Collections.unmodifiableMap(m);
    }

    private static List<double[]> buildTrees() {
        List<double[]> t = new ArrayList<>();
        // top-left cluster
        double[][] tl = {{40,60,20},{60,120,16},{30,200,18},{70,260,15},{50,320,17},
                {40,380,14},{60,440,16},{35,520,18},{70,570,15},{50,620,17}};
        // top-right cluster
        double[][] tr = {{970,60,20},{950,160,16},{970,250,18},{955,340,14},{965,430,17},
                {945,520,15},{970,580,18}};
        // top center
        double[][] tc = {{180,60,16},{260,70,14},{340,65,18},{420,55,15},{510,50,17},
                {600,55,14},{690,45,18},{760,55,15}};
        // mid scattered
        double[][] mid = {{350,160,15},{450,120,13},{460,320,14},{350,310,13},
                {600,290,12},{650,170,14},{700,320,13},{730,410,12}};
        // bottom
        double[][] bot = {{160,590,15},{260,610,14},{350,590,16},{640,580,14},
                {740,595,16},{830,575,15},{890,615,13}};
        for (double[][] arr : new double[][][]{tl, tr, tc, mid, bot})
            for (double[] row : arr) t.add(row);
        return Collections.unmodifiableList(t);
    }

    private static Map<String, List<double[]>> buildEdges() {
        Map<String, List<double[]>> e = new LinkedHashMap<>();
        // G01 → G02 (top corridor)
        e.put("G01>G02", List.of(pt(200,185), pt(200,230), pt(310,230), pt(530,175)));
        // G01 → G04 (left vertical)
        e.put("G01>G04", List.of(pt(200,255), pt(200,340), pt(200,440)));
        // G04 → G03 (bottom horizontal)
        e.put("G04>G03", List.of(pt(200,490), pt(290,490), pt(380,510)));
        // G01 → G03 (diagonal via roundabout)
        e.put("G01>G03", List.of(pt(200,255), pt(230,290), pt(350,370), pt(475,420), pt(480,460)));
        // G02 → G03 (right vertical)
        e.put("G02>G03", List.of(pt(630,290), pt(540,370), pt(500,340), pt(475,420), pt(480,460)));
        // G02 → G04 (diagonal)
        e.put("G02>G04", List.of(pt(630,290), pt(540,340), pt(500,340), pt(350,380), pt(230,430), pt(200,440)));
        return Collections.unmodifiableMap(e);
    }

    private static double[] pt(double x, double y) { return new double[]{x, y}; }

    private static final class Building {
        final double x, y, w, h;
        final String shortName;
        final boolean labelAbove;
        Building(double x, double y, double w, double h, String shortName, boolean labelAbove) {
            this.x = x; this.y = y; this.w = w; this.h = h;
            this.shortName = shortName; this.labelAbove = labelAbove;
        }
    }
}
