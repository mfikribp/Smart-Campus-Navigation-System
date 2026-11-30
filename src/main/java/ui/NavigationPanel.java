package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Point2D;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.ComboPopup;

import manager.LocationManager;
import model.Building;
import model.Location;
import model.Room;
import model.Route;
import navigation.RoadNetwork;
import navigation.RouteFinder;
import navigation.TravelMode;

/**
 * Main application panel — light-first, compact design.
 *
 * Layout: top bar, location sidebar (left), route toolbar (top of the main area),
 * map (centre) and an info rail (right) holding the route result and the
 * selected-location detail.
 */
public class NavigationPanel extends JPanel {

    // ── Colour tokens ──────────────────────────────────────────────────────
    private static final Color[] LIGHT = {
        /* 0  bg-app      */ new Color(0xF8, 0xF9, 0xF5),
        /* 1  bg-sidebar  */ new Color(0xFF, 0xFF, 0xFF),
        /* 2  bg-card     */ new Color(0xFF, 0xFF, 0xFF),
        /* 3  bg-inset    */ new Color(0xF4, 0xF5, 0xF0),
        /* 4  border      */ new Color(0xC5, 0xCF, 0xBD),
        /* 5  text-pri    */ new Color(0x1C, 0x24, 0x1C),
        /* 6  text-muted  */ new Color(0x6B, 0x7A, 0x65),
        /* 7  primary     */ new Color(0x2D, 0x5A, 0x27),
        /* 8  primary-fg  */ Color.WHITE,
        /* 9  badge-green */ new Color(0xDC, 0xEB, 0xD5),
        /* 10 badge-blue  */ new Color(0xD5, 0xE5, 0xF5),
        /* 11 badge-amber */ new Color(0xF5, 0xEC, 0xD5),
        /* 12 sel-bg      */ new Color(0xEB, 0xF4, 0xE5),
        /* 13 sel-border  */ new Color(0x2D, 0x5A, 0x27, 80),
        /* 14 hover-bg    */ new Color(0xF2, 0xF7, 0xEE),
        /* 15 shadow      */ new Color(0, 0, 0, 12),
    };
    private static final Color[] C = LIGHT;

    private static final int SIDEBAR_WIDTH = 272;
    private static final int RAIL_WIDTH    = 280;

    // ── Components ─────────────────────────────────────────────────────────
    private final LocationManager locations;
    private final RouteFinder finder;

    private final List<Location> allLocations = new ArrayList<>();
    private final DefaultListModel<Location> listModel = new DefaultListModel<>();
    private final JList<Location> locationList;

    private final JComboBox<LocItem> startBox   = new JComboBox<>();
    private final JComboBox<LocItem> destBox    = new JComboBox<>();
    private final JTextField searchField;
    private final JLabel     searchPlaceholder  = new JLabel("Cari gedung atau ruangan");

    private final JLabel     detailTitleLabel   = new JLabel("");
    private final JLabel     detailSubLabel     = new JLabel();
    private final JLabel     detailBadge        = new JLabel() {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    };
    private final JButton    setStartBtn        = pillButton("Jadikan awal");
    private final JButton    setDestBtn         = pillButton("Jadikan tujuan");
    private final JLabel     statusFooter       = new JLabel("● Data kampus siap digunakan");
    private JPanel           detailCard;

    private final JTextArea  resultText         = new JTextArea("Pilih lokasi tujuan, lalu tekan Cari rute untuk melihat jalur terpendek.");
    private final JLabel     resultTitle        = new JLabel("HASIL RUTE");
    private final JLabel     resultHeadline     = new JLabel("Perjalananmu dimulai di sini");

    private final MapPanel mapPanel             = new MapPanel();

    // jaringan jalan (data/roads.csv) dan moda perjalanan
    private final RoadNetwork roadNetwork;
    private TravelMode travelMode = TravelMode.WALK;
    private final JButton[] modeBtns = new JButton[TravelMode.values().length];

    // filter buttons
    private final String[] FILTERS = {"Semua","Gedung","Kelas","Lab"};
    private final JButton[] filterBtns = new JButton[FILTERS.length];
    private int activeFilter = 0;

    // count badge on sidebar
    private final JLabel countBadge = new JLabel();

    // hover index for location list
    private int hoveredIdx = -1;

    // current selected location
    private Location selectedLoc = null;

    // ── Constructor ────────────────────────────────────────────────────────

    public NavigationPanel(LocationManager lm, RouteFinder rf) {
        super(new BorderLayout());
        this.locations = lm;
        this.finder    = rf;
        this.roadNetwork = loadRoadNetwork();
        mapPanel.setRoadNetwork(roadNetwork);

        for (Location l : lm.getAllLocations()) {
            allLocations.add(l);
            listModel.addElement(l);
        }

        // Build list with custom renderer and empty-state
        locationList = new JList<>(listModel) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (listModel.isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                            RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                    g2.setColor(C[6]);
                    g2.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 12));
                    String msg = "Tidak ada lokasi yang cocok.";
                    int tx = Math.max(8, (getWidth()-g2.getFontMetrics().stringWidth(msg))/2);
                    g2.drawString(msg, tx, Math.max(28, getHeight()/3));
                    g2.dispose();
                }
            }
        };
        locationList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        locationList.setFixedCellHeight(42);

        // Search field with placeholder
        searchField = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
            }
        };

        buildLayout();
        populateComboBoxes();
        registerEvents();
        applyTheme();
    }

    /** Muat data/roads.csv; null bila belum ada (aplikasi memakai RouteFinder lama). */
    private static RoadNetwork loadRoadNetwork() {
        File file = new File("data", "roads.csv");
        if (!file.isFile()) {
            return null;
        }
        try {
            return RoadNetwork.load(file);
        } catch (IOException | RuntimeException ex) {
            System.err.println("roads.csv tidak bisa dimuat: " + ex.getMessage());
            return null;
        }
    }

    // ── Layout ─────────────────────────────────────────────────────────────

    private void buildLayout() {
        setOpaque(true);
        add(buildTopBar(),   BorderLayout.NORTH);
        add(buildSidebar(),  BorderLayout.WEST);
        add(buildMain(),     BorderLayout.CENTER);
    }

    /** Top bar: brand + tagline + status pill */
    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout(0,0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(C[2]);
                g.fillRect(0,0,getWidth(),getHeight());
            }
        };
        bar.setOpaque(false);
        bar.setBorder(new CompoundBorder(
                new MatteBorder(0,0,1,0, new Color(0,0,0,0)) {
                    @Override public void paintBorder(Component c,Graphics g,int x,int y,int w,int h){
                        g.setColor(C[4]); g.fillRect(x,y+h-1,w,1);
                    }
                },
                new EmptyBorder(6,16,6,16)));
        bar.setPreferredSize(new Dimension(0, 52));

        // Brand
        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setOpaque(false);
        JLabel logo = new JLabel(new BrandIcon());
        JPanel brandText = new JPanel(new BorderLayout(0,1));
        brandText.setOpaque(false);
        JLabel brandName = new JLabel("Smart Campus");
        brandName.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        JLabel brandSub  = new JLabel("NAVIGATION");
        brandSub.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 9));
        brandSub.setForeground(C[6]);
        brandText.add(brandName, BorderLayout.NORTH);
        brandText.add(brandSub,  BorderLayout.SOUTH);
        brand.add(logo); brand.add(brandText);

        // Tagline
        JLabel tagline = new JLabel("Navigasi kampus lebih mudah, cepat dan modern");
        tagline.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        tagline.setForeground(C[6]);
        tagline.setHorizontalAlignment(SwingConstants.CENTER);

        // Right actions
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);

        JLabel statusPill = new JLabel("● " + allLocations.size() + " lokasi aktif") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(C[9]);
                g2.fillRoundRect(0,0,getWidth()-1,getHeight()-1,getHeight(),getHeight());
                g2.setColor(C[4]);
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,getHeight(),getHeight());
                g2.dispose();
                super.paintComponent(g);
            }
        };
        statusPill.setOpaque(false);
        statusPill.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        statusPill.setBorder(new EmptyBorder(4,12,4,12));

        right.add(statusPill);

        bar.add(brand,   BorderLayout.WEST);
        bar.add(tagline, BorderLayout.CENTER);
        bar.add(right,   BorderLayout.EAST);
        return bar;
    }

    /** Left sidebar: search + filter tabs + location list */
    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0,0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(C[1]);
                g.fillRect(0,0,getWidth(),getHeight());
                g.setColor(C[4]);
                g.fillRect(getWidth()-1,0,1,getHeight());
            }
        };
        sidebar.setOpaque(false);
        sidebar.setPreferredSize(new Dimension(SIDEBAR_WIDTH, 0));

        // ── Top section: title + search + filters ──
        JPanel top = new JPanel(new BorderLayout(0,8));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(12,12,8,12));

        // Header row
        JPanel header = new JPanel(new BorderLayout(0,0));
        header.setOpaque(false);
        JLabel title = new JLabel("Daftar lokasi");
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));

        countBadge.setText(String.valueOf(allLocations.size()));
        countBadge.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        countBadge.setBorder(new EmptyBorder(2,8,2,8));
        header.add(title,      BorderLayout.WEST);
        header.add(countBadge, BorderLayout.EAST);

        // Search box
        JPanel searchBox = new JPanel(new BorderLayout(6,0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(C[3]);
                g2.fillRoundRect(1,1,getWidth()-3,getHeight()-3,10,10);
                g2.setColor(C[4]);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1,1,getWidth()-3,getHeight()-3,10,10);
                g2.dispose();
            }
        };
        searchBox.setOpaque(false);
        searchBox.setBorder(new EmptyBorder(4,10,4,10));

        JLabel searchIcon = new JLabel(new SearchIcon());
        searchField.setOpaque(false);
        searchField.setBorder(null);
        searchField.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));

        // stack field + placeholder
        JLayeredPane searchLayer = new JLayeredPane();
        searchLayer.setOpaque(false);
        searchLayer.setPreferredSize(new Dimension(0, 22));
        searchPlaceholder.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        searchLayer.add(searchField,       JLayeredPane.DEFAULT_LAYER);
        searchLayer.add(searchPlaceholder, JLayeredPane.PALETTE_LAYER);
        searchLayer.addComponentListener(new ComponentAdapter(){
            @Override public void componentResized(ComponentEvent e){
                searchField.setBounds(0,0,searchLayer.getWidth(),searchLayer.getHeight());
                searchPlaceholder.setBounds(2,0,searchLayer.getWidth()-2,searchLayer.getHeight());
            }
        });

        searchBox.add(searchIcon,  BorderLayout.WEST);
        searchBox.add(searchLayer, BorderLayout.CENTER);
        searchBox.setPreferredSize(new Dimension(0,34));

        // Filter tabs
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filters.setOpaque(false);
        for (int i = 0; i < FILTERS.length; i++) {
            final int idx = i;
            filterBtns[i] = new JButton(FILTERS[i]) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    boolean active = (idx == activeFilter);
                    g2.setColor(active ? C[7] : C[3]);
                    g2.fillRoundRect(1,1,getWidth()-3,getHeight()-3,8,8);
                    if (!active) {
                        g2.setColor(C[4]);
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawRoundRect(1,1,getWidth()-3,getHeight()-3,8,8);
                    }
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            filterBtns[i].setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            filterBtns[i].setContentAreaFilled(false);
            filterBtns[i].setBorderPainted(false);
            filterBtns[i].setFocusPainted(false);
            filterBtns[i].setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            filterBtns[i].setBorder(new EmptyBorder(4, 10, 4, 10));
            filterBtns[i].addActionListener(e -> { activeFilter = idx; applyFilter(); });
            filters.add(filterBtns[i]);
        }

        top.add(header,  BorderLayout.NORTH);
        JPanel searchAndFilter = new JPanel(new BorderLayout(0,8));
        searchAndFilter.setOpaque(false);
        searchAndFilter.add(searchBox, BorderLayout.NORTH);
        searchAndFilter.add(filters,   BorderLayout.SOUTH);
        top.add(searchAndFilter, BorderLayout.CENTER);

        // ── List ──
        locationList.setOpaque(false);
        locationList.setCellRenderer(new LocRenderer());
        locationList.addMouseMotionListener(new MouseMotionAdapter(){
            @Override public void mouseMoved(MouseEvent e){
                int i = locationList.locationToIndex(e.getPoint());
                Rectangle r = i>=0 ? locationList.getCellBounds(i,i) : null;
                int next = (r!=null && r.contains(e.getPoint())) ? i : -1;
                if (next != hoveredIdx){ hoveredIdx=next; locationList.repaint(); }
            }
        });
        locationList.addMouseListener(new MouseAdapter(){
            @Override public void mouseExited(MouseEvent e){ hoveredIdx=-1; locationList.repaint(); }
        });
        JScrollPane listScroll = transparentScroll(locationList);
        listScroll.setBorder(new MatteBorder(1,0,1,0, new Color(0,0,0,0)){
            @Override public void paintBorder(Component c,Graphics g,int x,int y,int w,int h){
                g.setColor(C[4]); g.fillRect(x,y,w,1); g.fillRect(x,y+h-1,w,1);
            }
        });

        // Status footer
        JPanel footerBar = new JPanel(new BorderLayout());
        footerBar.setOpaque(false);
        footerBar.setBorder(new EmptyBorder(5,14,6,14));
        statusFooter.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        footerBar.add(statusFooter, BorderLayout.CENTER);

        sidebar.add(top,        BorderLayout.NORTH);
        sidebar.add(listScroll, BorderLayout.CENTER);
        sidebar.add(footerBar,  BorderLayout.SOUTH);
        return sidebar;
    }

    /** Main area: route toolbar on top, map in the centre, info rail on the right. */
    private JPanel buildMain() {
        JPanel main = new JPanel(new BorderLayout(0,10)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(C[0]); g.fillRect(0,0,getWidth(),getHeight());
            }
        };
        main.setOpaque(false);
        main.setBorder(new EmptyBorder(10, 12, 12, 12));

        // Right rail: result card + selected-location detail (top aligned)
        JPanel detailHolder = new JPanel(new BorderLayout());
        detailHolder.setOpaque(false);
        detailHolder.add(buildDetailCard(), BorderLayout.NORTH);

        JPanel rail = new JPanel(new BorderLayout(0,10));
        rail.setOpaque(false);
        rail.setPreferredSize(new Dimension(RAIL_WIDTH, 0));
        rail.add(buildResultCard(), BorderLayout.NORTH);
        rail.add(detailHolder,      BorderLayout.CENTER);

        JPanel workspace = new JPanel(new BorderLayout(10, 0));
        workspace.setOpaque(false);
        workspace.add(mapPanel, BorderLayout.CENTER);
        workspace.add(rail,     BorderLayout.EAST);

        main.add(buildRouteBar(), BorderLayout.NORTH);
        main.add(workspace,       BorderLayout.CENTER);
        return main;
    }

    /** Single-row route finder: [icon] Dari [combo] [swap] Ke [combo] [Cari rute] */
    private JPanel buildRouteBar() {
        JPanel card = roundedCard(new GridBagLayout());
        card.setBorder(new EmptyBorder(10, 14, 10, 14));

        configureCombo(startBox);
        configureCombo(destBox);

        // Swap button
        JButton swapBtn = new JButton(new SwapIcon()) {
            @Override protected void paintComponent(Graphics g2) {
                Graphics2D g3 = (Graphics2D) g2.create();
                g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g3.setColor(C[3]); g3.fillOval(0,0,getWidth()-1,getHeight()-1);
                g3.setColor(C[4]); g3.drawOval(0,0,getWidth()-1,getHeight()-1);
                g3.dispose();
                super.paintComponent(g2);
            }
        };
        swapBtn.setPreferredSize(new Dimension(32,32));
        swapBtn.setContentAreaFilled(false); swapBtn.setBorderPainted(false);
        swapBtn.setFocusPainted(false); swapBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        swapBtn.addActionListener(e -> swapLocations());
        swapBtn.setToolTipText("Tukar lokasi awal dan tujuan");

        // Cari rute button (primary)
        JButton findBtn = new JButton("Cari rute") {
            @Override protected void paintComponent(Graphics g2) {
                Graphics2D g3 = (Graphics2D) g2.create();
                g3.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g3.setColor(C[7]);
                g3.fillRoundRect(0,0,getWidth()-1,getHeight()-1,getHeight(),getHeight());
                g3.dispose();
                super.paintComponent(g2);
            }
        };
        findBtn.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        findBtn.setForeground(C[8]);
        findBtn.setContentAreaFilled(false); findBtn.setBorderPainted(false);
        findBtn.setFocusPainted(false); findBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        findBtn.setBorder(new EmptyBorder(9,20,9,14));
        findBtn.setIcon(new ArrowIcon());
        findBtn.setHorizontalTextPosition(SwingConstants.LEFT);
        findBtn.addActionListener(e -> findRoute());

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.gridy = 0;

        g.gridx = 0; g.weightx = 0; g.insets = new Insets(0, 0, 0, 12);
        card.add(new JLabel(new RouteIcon()), g);
        g.gridx = 1; g.insets = new Insets(0, 0, 0, 6);
        card.add(routeLabel("Dari"), g);
        g.gridx = 2; g.weightx = 1; g.insets = new Insets(0, 0, 0, 8);
        card.add(startBox, g);
        g.gridx = 3; g.weightx = 0; g.insets = new Insets(0, 0, 0, 8);
        card.add(swapBtn, g);
        g.gridx = 4; g.insets = new Insets(0, 0, 0, 6);
        card.add(routeLabel("Ke"), g);
        g.gridx = 5; g.weightx = 1; g.insets = new Insets(0, 0, 0, 12);
        card.add(destBox, g);
        int nextX = 6;
        if (roadNetwork != null) {
            g.gridx = nextX++; g.weightx = 0; g.insets = new Insets(0, 0, 0, 10);
            card.add(buildModeSelector(), g);
        }
        g.gridx = nextX; g.weightx = 0; g.insets = new Insets(0, 0, 0, 0);
        card.add(findBtn, g);
        return card;
    }

    /** Pilihan moda: Jalan kaki / Kendaraan. */
    private JPanel buildModeSelector() {
        JPanel box = new JPanel(new GridLayout(1, TravelMode.values().length, 0, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(C[3]);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.setColor(C[4]);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.dispose();
            }
        };
        box.setOpaque(false);
        box.setBorder(new EmptyBorder(3, 3, 3, 3));
        TravelMode[] modes = TravelMode.values();
        for (int i = 0; i < modes.length; i++) {
            final TravelMode mode = modes[i];
            JButton b = new JButton(mode.getLabel()) {
                @Override protected void paintComponent(Graphics g) {
                    if (travelMode == mode) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(C[7]);
                        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                        g2.dispose();
                    }
                    super.paintComponent(g);
                }
            };
            b.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setFocusPainted(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.setBorder(new EmptyBorder(5, 12, 5, 12));
            b.addActionListener(e -> {
                travelMode = mode;
                refreshModeButtons();
                if (locOf(startBox) != null && locOf(destBox) != null) {
                    findRoute();
                }
            });
            modeBtns[i] = b;
            box.add(b);
        }
        refreshModeButtons();
        return box;
    }

    private void refreshModeButtons() {
        TravelMode[] modes = TravelMode.values();
        for (int i = 0; i < modes.length; i++) {
            if (modeBtns[i] == null) continue;
            modeBtns[i].setForeground(modes[i] == travelMode ? C[8] : C[5]);
            modeBtns[i].repaint();
        }
    }

    private static JLabel routeLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        l.setForeground(C[6]);
        return l;
    }

    private JPanel buildResultCard() {
        JPanel card = roundedCard(new BorderLayout(0,8));
        card.setBorder(new EmptyBorder(12,14,14,14));

        JLabel icon = new JLabel(new ResultIcon());
        icon.setVerticalAlignment(SwingConstants.TOP);

        resultHeadline.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        resultText.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        resultText.setEditable(false);
        resultText.setFocusable(false);
        resultText.setOpaque(false);
        resultText.setLineWrap(true);
        resultText.setWrapStyleWord(true);
        resultText.setBorder(null);

        JPanel textBlock = new JPanel(new BorderLayout(0,4));
        textBlock.setOpaque(false);
        textBlock.add(resultHeadline, BorderLayout.NORTH);
        textBlock.add(resultText,     BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout(10, 0));
        body.setOpaque(false);
        body.add(icon,      BorderLayout.WEST);
        body.add(textBlock, BorderLayout.CENTER);

        resultTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));

        card.add(resultTitle, BorderLayout.NORTH);
        card.add(body,        BorderLayout.CENTER);
        return card;
    }

    /** Selected-location detail; hidden until a location is picked from the list. */
    private JPanel buildDetailCard() {
        detailCard = roundedCard(new BorderLayout(0,10));
        detailCard.setBorder(new EmptyBorder(12,14,14,14));
        detailCard.setVisible(false);

        JLabel section = new JLabel("LOKASI DIPILIH");
        section.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
        section.setForeground(C[6]);

        detailTitleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        detailBadge.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        detailBadge.setBorder(new EmptyBorder(2,8,2,8));
        detailSubLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

        JPanel nameRow = new JPanel(new BorderLayout(6,0));
        nameRow.setOpaque(false);
        nameRow.add(detailTitleLabel, BorderLayout.CENTER);
        nameRow.add(detailBadge,      BorderLayout.EAST);

        JPanel info = new JPanel(new BorderLayout(0,2));
        info.setOpaque(false);
        info.add(nameRow,        BorderLayout.NORTH);
        info.add(detailSubLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new GridLayout(1, 2, 8, 0));
        buttons.setOpaque(false);
        buttons.add(setStartBtn);
        buttons.add(setDestBtn);

        detailCard.add(section, BorderLayout.NORTH);
        detailCard.add(info,    BorderLayout.CENTER);
        detailCard.add(buttons, BorderLayout.SOUTH);
        return detailCard;
    }

    /** White rounded card with a soft shadow and border. */
    private static JPanel roundedCard(LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(C[15]);
                g2.fillRoundRect(2,3,getWidth()-4,getHeight()-3,14,14);
                g2.setColor(C[2]);
                g2.fillRoundRect(1,1,getWidth()-3,getHeight()-3,12,12);
                g2.setColor(C[4]);
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawRoundRect(1,1,getWidth()-3,getHeight()-3,12,12);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        return p;
    }

    /** Small outlined button used inside cards. */
    private static JButton pillButton(String text) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? C[12] : C[3]);
                g2.fillRoundRect(1,1,getWidth()-3,getHeight()-3,10,10);
                g2.setColor(C[4]);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(1,1,getWidth()-3,getHeight()-3,10,10);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        b.setForeground(C[7]);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setFocusPainted(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(7,10,7,10));
        return b;
    }

    // ── Combo box helpers ──────────────────────────────────────────────────

    private void populateComboBoxes() {
        startBox.addItem(new LocItem(null, "Pilih lokasi awal..."));
        destBox .addItem(new LocItem(null, "Pilih lokasi tujuan..."));
        for (Location l : allLocations) {
            startBox.addItem(new LocItem(l, l.getName()));
            destBox .addItem(new LocItem(l, l.getName()));
        }
    }

    private void configureCombo(JComboBox<LocItem> box) {
        box.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        box.setPreferredSize(new Dimension(150, 38));
        box.setOpaque(false);
        box.setUI(new FlatComboUI());
        box.setRenderer(new LocComboRenderer());
    }

    // ── Events ─────────────────────────────────────────────────────────────

    private void registerEvents() {
        locationList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateDetail(locationList.getSelectedValue());
        });

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e)  { applyFilter(); }
            @Override public void removeUpdate(DocumentEvent e)  { applyFilter(); }
            @Override public void changedUpdate(DocumentEvent e) { applyFilter(); }
        });

        searchField.addFocusListener(new FocusAdapter(){
            @Override public void focusGained(FocusEvent e){ searchPlaceholder.setVisible(false); }
            @Override public void focusLost(FocusEvent e)  { searchPlaceholder.setVisible(searchField.getText().isEmpty()); }
        });

        setStartBtn.addActionListener(e -> selectInCombo(startBox));
        setDestBtn .addActionListener(e -> selectInCombo(destBox));
    }

    private void selectInCombo(JComboBox<LocItem> box) {
        if (selectedLoc == null) return;
        for (int i = 1; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).location == selectedLoc) {
                box.setSelectedIndex(i);
                break;
            }
        }
    }

    private void updateDetail(Location loc) {
        selectedLoc = loc;
        if (loc == null) {
            detailCard.setVisible(false);
            return;
        }
        detailTitleLabel.setText(loc.getName());
        if (loc instanceof Building) {
            detailSubLabel.setText(loc.getId() + " · Gedung");
            detailBadge.setText("Gedung");
        } else if (loc instanceof Room r) {
            detailSubLabel.setText(loc.getId() + " · " + (r.getType() == Room.RoomType.LABORATORY ? "Lab" : "Kelas"));
            detailBadge.setText(r.getType() == Room.RoomType.LABORATORY ? "Lab" : "Kelas");
        }
        detailCard.setVisible(true);
        mapPanel.highlightLocation(loc);
        applyTheme(); // refreshes badge colours
    }

    private void applyFilter() {
        String q = searchField.getText().trim().toLowerCase(Locale.ROOT);
        searchPlaceholder.setVisible(q.isEmpty() && !searchField.isFocusOwner());
        listModel.clear();
        for (Location l : allLocations) {
            if (!matchesFilter(l)) continue;
            if (!q.isEmpty() && !l.getName().toLowerCase(Locale.ROOT).contains(q)
                    && !l.getId().toLowerCase(Locale.ROOT).contains(q)) continue;
            listModel.addElement(l);
        }
        countBadge.setText(String.valueOf(listModel.size()));
        applyTheme();
    }

    private boolean matchesFilter(Location l) {
        return switch (activeFilter) {
            case 1 -> l instanceof Building;
            case 2 -> l instanceof Room r && r.getType() == Room.RoomType.CLASSROOM;
            case 3 -> l instanceof Room r && r.getType() == Room.RoomType.LABORATORY;
            default -> true;
        };
    }

    private void swapLocations() {
        int s = startBox.getSelectedIndex(), d = destBox.getSelectedIndex();
        startBox.setSelectedIndex(d);
        destBox .setSelectedIndex(s);
    }

    private void findRoute() {
        Location start = locOf(startBox), dest = locOf(destBox);
        if (start == null) { showErr("Pilih lokasi awal terlebih dahulu."); return; }
        if (dest  == null) { showErr("Pilih lokasi tujuan terlebih dahulu."); return; }

        if (roadNetwork != null) {
            findRoadRoute(start, dest);
            return;
        }

        java.util.Optional<Route> result;
        try {
            result = finder.findShortestRoute(start.getId(), dest.getId());
        } catch (RuntimeException ex) {
            showErr(ex.getMessage());
            return;
        }

        if (result.isEmpty()) {
            resultHeadline.setText("Rute tidak tersedia");
            resultText.setText("Tidak ada jalur antara " + start.getName() + " dan " + dest.getName() + ".");
            mapPanel.showEndpointsOnly(start, dest);
            showErr("Rute dari " + start.getName() + " ke " + dest.getName() + " tidak tersedia.");
            return;
        }

        Route route = result.get();
        mapPanel.showRoute(route.getLocations());

        if (start.getId().equals(dest.getId())) {
            resultHeadline.setText("Sudah di lokasi tujuan");
            resultText.setText("Anda sudah berada di " + start.getName() + " (0 m).");
            return;
        }

        List<Location> locs = route.getLocations();
        StringBuilder sb = new StringBuilder("Rute: ");
        for (int i = 0; i < locs.size(); i++) {
            sb.append(locs.get(i).getName());
            if (i < locs.size() - 1) sb.append(" → ");
        }
        sb.append("\nTotal jarak: ").append(formatDist(route.getTotalDistance())).append(" m");
        resultHeadline.setText("Rute ditemukan");
        resultText.setText(sb.toString());
        applyTheme();
    }

    /** Rute lewat jaringan jalan (Dijkstra pada roads.csv) sesuai moda yang dipilih. */
    private void findRoadRoute(Location start, Location dest) {
        if (start.getId().equals(dest.getId())) {
            mapPanel.showEndpointsOnly(start, dest);
            resultHeadline.setText("Sudah di lokasi tujuan");
            resultText.setText("Anda sudah berada di " + start.getName() + " (0 m).");
            applyTheme();
            return;
        }
        Point2D.Double from = MapPanel.pinPointOf(start);
        Point2D.Double to = MapPanel.pinPointOf(dest);
        if (from == null || to == null) {
            showErr("Pin untuk " + (from == null ? start.getName() : dest.getName())
                    + " belum diatur di data/pins.csv.");
            return;
        }

        java.util.Optional<RoadNetwork.Result> result = roadNetwork.findRoute(from, to, travelMode);
        String modeLabel = travelMode.getLabel().toLowerCase(Locale.ROOT);
        if (result.isEmpty()) {
            resultHeadline.setText("Rute tidak tersedia");
            resultText.setText("Tidak ada jalur " + modeLabel + " antara " + start.getName()
                    + " dan " + dest.getName() + ".");
            mapPanel.showEndpointsOnly(start, dest);
            showErr("Rute dari " + start.getName() + " ke " + dest.getName() + " tidak tersedia.");
            return;
        }

        RoadNetwork.Result route = result.get();
        mapPanel.showRoadRoute(start, dest, route);
        StringBuilder sb = new StringBuilder("Rute: ")
                .append(start.getName()).append(" → ").append(dest.getName());
        sb.append("\nTotal jarak: ").append(Math.round(route.totalMeters())).append(" m")
                .append(" (± ").append(route.minutes()).append(" menit, ").append(modeLabel).append(")");
        if (route.mode() == TravelMode.VEHICLE) {
            sb.append("\nKendaraan: ").append(Math.round(route.vehicleMeters()))
                    .append(" m · Jalan kaki: ").append(Math.round(route.walkMeters())).append(" m");
        }
        resultHeadline.setText("Rute ditemukan");
        resultText.setText(sb.toString());
        applyTheme();
    }

    private void applyTheme() {
        mapPanel.setDarkTheme(false);
        setBackground(C[0]);
        // propagate colours to labels
        applyFg(C[5], detailTitleLabel, resultHeadline);
        applyFg(C[6], detailSubLabel, resultTitle, statusFooter, searchPlaceholder);
        resultText.setForeground(C[5]);
        for (JButton btn : filterBtns) {
            btn.setForeground(C[5]); btn.repaint();
        }
        if (activeFilter >= 0) filterBtns[activeFilter].setForeground(C[8]);
        countBadge.setForeground(C[7]);
        // badge colour
        if (selectedLoc instanceof Building) {
            detailBadge.setBackground(C[9]);
            detailBadge.setForeground(new Color(0x2D,0x5A,0x27));
        } else if (selectedLoc instanceof Room r && r.getType() == Room.RoomType.LABORATORY) {
            detailBadge.setBackground(C[10]);
            detailBadge.setForeground(new Color(0x1E,0x40,0x7E));
        } else {
            detailBadge.setBackground(C[11]);
            detailBadge.setForeground(new Color(0x7C,0x4A,0x05));
        }
        setStartBtn.setForeground(C[7]);
        setDestBtn.setForeground(C[7]);
        locationList.repaint();
        repaint();
        revalidate();
    }

    private static void applyFg(Color c, JLabel... labels) {
        for (JLabel l : labels) l.setForeground(c);
    }

    private static Location locOf(JComboBox<LocItem> box) {
        LocItem it = (LocItem) box.getSelectedItem();
        return it == null ? null : it.location;
    }

    private static String formatDist(double d) {
        return d == Math.rint(d) ? Long.toString((long)d) : Double.toString(d);
    }

    private void showErr(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    private JScrollPane transparentScroll(Component c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setOpaque(false); sp.getViewport().setOpaque(false);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUI(new MinimalScrollBarUI());
        sp.getVerticalScrollBar().setOpaque(false);
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        return sp;
    }

    // ── Inner renderers & helpers ──────────────────────────────────────────

    private final class LocRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int idx,
                boolean sel, boolean focus) {
            Location loc = (Location) value;
            boolean hov = idx == hoveredIdx;

            JPanel row = new JPanel(new BorderLayout(6, 0)) {
                @Override protected void paintComponent(Graphics g) {
                    if (sel || hov) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        if (sel) {
                            g2.setColor(C[12]);
                            g2.fillRoundRect(4,2,getWidth()-8,getHeight()-4,8,8);
                            g2.setColor(C[13]);
                            g2.setStroke(new BasicStroke(1f));
                            g2.drawRoundRect(4,2,getWidth()-9,getHeight()-5,8,8);
                        } else {
                            g2.setColor(C[14]);
                            g2.fillRoundRect(4,2,getWidth()-8,getHeight()-4,8,8);
                        }
                        g2.dispose();
                    }
                }
            };
            row.setOpaque(false);
            row.setBorder(new EmptyBorder(4,12,4,8));

            JLabel name = new JLabel(loc.getName(), new LocIcon(loc), SwingConstants.LEFT);
            name.setIconTextGap(8);
            name.setFont(new Font(Font.SANS_SERIF, sel ? Font.BOLD : Font.PLAIN, 13));
            name.setForeground(sel ? C[7] : C[5]);

            JLabel sub = new JLabel(subText(loc));
            sub.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            sub.setForeground(C[6]);
            sub.setBorder(new EmptyBorder(0, 24, 0, 0)); // sejajar dengan teks nama (lebar ikon + jarak)

            JPanel textCol = new JPanel(new BorderLayout(0,0));
            textCol.setOpaque(false);
            textCol.add(name, BorderLayout.NORTH);
            textCol.add(sub,  BorderLayout.SOUTH);

            row.add(textCol, BorderLayout.CENTER);

            if (sel) {
                JLabel arrow = new JLabel("›");
                arrow.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
                arrow.setForeground(C[7]);
                row.add(arrow, BorderLayout.EAST);
            }
            return row;
        }
    }

    private String subText(Location l) {
        if (l instanceof Building)  return "Gedung · " + l.getId();
        if (l instanceof Room r)   return (r.getType() == Room.RoomType.LABORATORY ? "Lab" : "Kelas") + " · " + r.getBuildingId();
        return l.getId();
    }

    // ── Combo UI ──────────────────────────────────────────────────────────

    private final class FlatComboUI extends BasicComboBoxUI {
        @Override protected JButton createArrowButton() {
            JButton b = new JButton(new ChevronIcon());
            b.setOpaque(false); b.setContentAreaFilled(false);
            b.setBorderPainted(false); b.setFocusPainted(false);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return b;
        }
        @Override protected ComboPopup createPopup() {
            BasicComboPopup p = new BasicComboPopup(comboBox){
                @Override protected JScrollPane createScroller(){
                    JScrollPane sp = super.createScroller();
                    sp.getVerticalScrollBar().setUI(new MinimalScrollBarUI()); return sp;
                }
            };
            p.setBorder(BorderFactory.createLineBorder(C[4]));
            return p;
        }
        @Override public void paint(Graphics g, JComponent c) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = c.getWidth(), h = c.getHeight();
            g2.setColor(C[2]);
            g2.fillRoundRect(1,1,w-3,h-3,10,10);
            g2.dispose();
            super.paint(g,c);
            Graphics2D gBorder = (Graphics2D) g.create();
            gBorder.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            gBorder.setColor(c.isFocusOwner() ? C[7] : C[4]);
            gBorder.setStroke(new BasicStroke(c.isFocusOwner() ? 2.2f : 1.5f));
            gBorder.drawRoundRect(1,1,w-3,h-3,10,10);
            gBorder.dispose();
        }
        @Override public void paintCurrentValueBackground(Graphics g, Rectangle b, boolean f){}
        @Override public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
            Object selected = comboBox.getSelectedItem();
            if (selected == null) return;

            String label = selected instanceof LocItem item ? item.label : selected.toString();
            Color foreground = selected instanceof LocItem item && item.location == null ? C[6] : C[5];
            Graphics2D valueGraphics = (Graphics2D) g.create();
            valueGraphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            valueGraphics.clip(bounds);
            valueGraphics.setFont(comboBox.getFont());
            valueGraphics.setColor(foreground);

            FontMetrics metrics = valueGraphics.getFontMetrics();
            int textX = bounds.x + 12;
            int textY = bounds.y + (bounds.height - metrics.getHeight()) / 2 + metrics.getAscent();
            valueGraphics.drawString(label, textX, textY);
            valueGraphics.dispose();
        }
    }

    private final class LocComboRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean f) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(l,v,i,sel,f);
            lbl.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            lbl.setBorder(new EmptyBorder(6,12,6,12));
            lbl.setBackground(sel ? C[12] : C[2]);
            lbl.setForeground((i >= 0 && sel) ? C[7] : C[5]);
            lbl.setOpaque(i >= 0);
            return lbl;
        }
    }

    private final class MinimalScrollBarUI extends BasicScrollBarUI {
        @Override protected void configureScrollBarColors(){ thumbColor=C[4]; trackColor=new Color(0,0,0,0); }
        @Override protected JButton createDecreaseButton(int o){ return zero(); }
        @Override protected JButton createIncreaseButton(int o){ return zero(); }
        private JButton zero(){ JButton b=new JButton(); b.setPreferredSize(new Dimension(0,0)); return b; }
        @Override protected void paintTrack(Graphics g,JComponent c,Rectangle r){}
        @Override protected void paintThumb(Graphics g,JComponent c,Rectangle r){
            if(r.isEmpty()||!scrollbar.isEnabled()) return;
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(C[4]);
            g2.fillRoundRect(r.x+2,r.y+2,Math.max(4,r.width-4),Math.max(4,r.height-4),6,6);
            g2.dispose();
        }
    }

    // ── Icons ─────────────────────────────────────────────────────────────

    private final class BrandIcon implements Icon {
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(C[7]);
            g2.fillRoundRect(x,y,28,28,8,8);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x+14,y+6,x+14,y+22);
            g2.drawLine(x+6,y+14,x+22,y+14);
            g2.drawOval(x+8,y+8,12,12);
            g2.dispose();
        }
        @Override public int getIconWidth()  { return 28; }
        @Override public int getIconHeight() { return 28; }
    }

    private final class LocIcon implements Icon {
        private final Location loc;
        LocIcon(Location loc) { this.loc = loc; }
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(C[6]);
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if (loc instanceof Building || loc == null) {
                g2.drawRoundRect(x+2,y+4,12,10,2,2);
                g2.drawLine(x+5,y+8,x+5,y+9); g2.drawLine(x+9,y+8,x+9,y+9);
                g2.drawLine(x+6,y+14,x+8,y+14); g2.drawLine(x+7,y+10,x+7,y+14);
            } else if (loc instanceof Room r && r.getType() == Room.RoomType.LABORATORY) {
                g2.drawRoundRect(x+2,y+4,12,8,2,2);
                g2.drawLine(x+5,y+13,x+11,y+13); g2.drawLine(x+8,y+12,x+8,y+13);
            } else {
                g2.drawRoundRect(x+2,y+5,12,9,2,2);
                g2.drawLine(x+5,y+3,x+5,y+5); g2.drawLine(x+11,y+3,x+11,y+5);
            }
            g2.dispose();
        }
        @Override public int getIconWidth()  { return 16; }
        @Override public int getIconHeight() { return 16; }
    }

    private final class RouteIcon implements Icon {
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(C[7]);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval(x+1,y+1,6,6); g2.drawOval(x+9,y+9,6,6);
            g2.drawLine(x+7,y+4,x+12,y+4); g2.drawLine(x+12,y+4,x+12,y+9);
            g2.dispose();
        }
        @Override public int getIconWidth()  { return 16; }
        @Override public int getIconHeight() { return 16; }
    }

    private final class SwapIcon implements Icon {
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(C[6]);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x+5,y+2,x+11,y+2); g2.drawLine(x+9,y+0,x+11,y+2); g2.drawLine(x+9,y+4,x+11,y+2);
            g2.drawLine(x+5,y+8,x+11,y+8); g2.drawLine(x+5,y+6,x+3,y+8);  g2.drawLine(x+5,y+10,x+3,y+8);
            g2.dispose();
        }
        @Override public int getIconWidth()  { return 14; }
        @Override public int getIconHeight() { return 11; }
    }

    private static final class ArrowIcon implements Icon {
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x+1,y+5,x+9,y+5); g2.drawLine(x+5,y+1,x+9,y+5); g2.drawLine(x+5,y+9,x+9,y+5);
            g2.dispose();
        }
        @Override public int getIconWidth()  { return 10; }
        @Override public int getIconHeight() { return 10; }
    }

    private final class ChevronIcon implements Icon {
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(C[6]);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x+2,y+3,x+6,y+7); g2.drawLine(x+6,y+7,x+10,y+3);
            g2.dispose();
        }
        @Override public int getIconWidth()  { return 12; }
        @Override public int getIconHeight() { return 10; }
    }

    private final class SearchIcon implements Icon {
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(C[6]);
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval(x+1,y+1,10,10); g2.drawLine(x+10,y+10,x+14,y+14);
            g2.dispose();
        }
        @Override public int getIconWidth()  { return 16; }
        @Override public int getIconHeight() { return 16; }
    }

    private static final class ResultIcon implements Icon {
        @Override public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xE5,0xF0,0xE0));
            g2.fillOval(x,y,36,36);
            g2.setColor(new Color(0x2D,0x5A,0x27));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawOval(x+8,y+9,8,8); g2.drawOval(x+20,y+19,8,8);
            g2.drawLine(x+16,y+13,x+22,y+13); g2.drawLine(x+22,y+13,x+22,y+19);
            g2.dispose();
        }
        @Override public int getIconWidth()  { return 36; }
        @Override public int getIconHeight() { return 36; }
    }

    // ── Data record ───────────────────────────────────────────────────────

    private static final class LocItem {
        final Location location;
        final String label;
        LocItem(Location l, String label) { this.location = l; this.label = label; }
        @Override public String toString() { return label; }
    }
}