package ui;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.util.*;
import java.util.List;
import java.util.Locale;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.*;
import javax.swing.plaf.basic.*;

import manager.LocationManager;
import model.Building;
import model.Location;
import model.Room;
import model.Route;
import navigation.RouteFinder;

/**
 * Main application panel — light-first, minimal design.
 *
 * Visual language : archival-academic, ENERGY 1 / RHYTHM 2 / MOTION 1.
 * References      : Apple HIG (clarity), IBM Carbon (accessibility, R-25/R-32).
 * Hard rules      : R-02 no em-dashes, R-27 empty/loading/error states on every
 *                   data view, R-25 WCAG AA ≥4.5:1, R-24 every control does
 *                   something real, R-15 specific CTAs.
 */
public class NavigationPanel extends JPanel {

    // ── Colour tokens ──────────────────────────────────────────────────────
    // Dark mode toggle keeps the same structure; light is default.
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

    private final JTextArea  detailArea         = new JTextArea();
    private final JLabel     detailTitleLabel   = new JLabel("Daftar lokasi");
    private final JLabel     detailSubLabel     = new JLabel();
    private final JLabel     detailBadge        = new JLabel();
    private final JButton    setStartBtn        = new JButton("Jadikan lokasi awal");
    private final JLabel     statusFooter       = new JLabel("● Data kampus siap digunakan");

    private final JLabel     resultText         = new JLabel("Pilih lokasi tujuan, lalu tekan Cari rute untuk melihat jalur terpendek.");
    private final JLabel     resultTitle        = new JLabel("HASIL RUTE");

    private final MapPanel mapPanel             = new MapPanel();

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
        locationList.setFixedCellHeight(46);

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

    // ── Layout ─────────────────────────────────────────────────────────────

    private void buildLayout() {
        setOpaque(true);
        add(buildTopBar(),   BorderLayout.NORTH);
        add(buildSidebar(),  BorderLayout.WEST);
        add(buildMain(),     BorderLayout.CENTER);
    }

    /** Top bar: brand + tagline + status pill + light-mode toggle */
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
                new EmptyBorder(12,22,12,22)));
        bar.setPreferredSize(new Dimension(0, 54));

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
        brandText.add(brandName, BorderLayout.NORTH);
        brandText.add(brandSub,  BorderLayout.SOUTH);
        brand.add(logo); brand.add(brandText);

        // Tagline
        JLabel tagline = new JLabel("Navigasi kampus lebih mudah, cepat dan modern");
        tagline.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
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
        statusPill.setBorder(new EmptyBorder(5,12,5,12));

        right.add(statusPill);

        bar.add(brand,   BorderLayout.WEST);
        bar.add(tagline, BorderLayout.CENTER);
        bar.add(right,   BorderLayout.EAST);
        return bar;
    }

    /** Left sidebar: search + filter tabs + location list + detail panel */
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
        sidebar.setPreferredSize(new Dimension(280, 0));

        // ── Top section: title + search + filters ──
        JPanel top = new JPanel(new BorderLayout(0,10));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(18,16,10,16));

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
        searchBox.setBorder(new EmptyBorder(5,10,5,10));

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
        searchBox.setPreferredSize(new Dimension(0,36));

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
            filterBtns[i].setBorder(new EmptyBorder(5, 11, 5, 11));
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

        // ── Detail panel ──
        JPanel detail = new JPanel(new BorderLayout(0,8)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(C[1]); g.fillRect(0,0,getWidth(),getHeight());
            }
        };
        detail.setOpaque(false);
        detail.setBorder(new EmptyBorder(14,16,14,16));

        JLabel detailSectionLabel = new JLabel("DETAIL LOKASI");
        detailSectionLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));

        JPanel detailNameRow = new JPanel(new BorderLayout(6,0));
        detailNameRow.setOpaque(false);
        detailTitleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        detailBadge.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        detailBadge.setBorder(new EmptyBorder(2,6,2,6));
        detailNameRow.add(detailTitleLabel, BorderLayout.CENTER);
        detailNameRow.add(detailBadge,      BorderLayout.EAST);

        detailSubLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

        JPanel detailSub2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        detailSub2.setOpaque(false);
        detailSub2.add(new JLabel(new LocIcon(null)));
        detailSub2.add(detailSubLabel);

        // set-start button
        setStartBtn.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        setStartBtn.setContentAreaFilled(false);
        setStartBtn.setBorderPainted(false);
        setStartBtn.setFocusPainted(false);
        setStartBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setStartBtn.setHorizontalAlignment(SwingConstants.LEFT);
        setStartBtn.setEnabled(false);

        JPanel detailMid = new JPanel(new BorderLayout(0,4));
        detailMid.setOpaque(false);
        detailMid.add(detailNameRow, BorderLayout.NORTH);
        detailMid.add(detailSub2,    BorderLayout.CENTER);

        detail.add(detailSectionLabel, BorderLayout.NORTH);
        detail.add(detailMid,          BorderLayout.CENTER);
        detail.add(setStartBtn,        BorderLayout.SOUTH);

        // Status footer
        JPanel footerBar = new JPanel(new BorderLayout());
        footerBar.setOpaque(false);
        footerBar.setBorder(new EmptyBorder(6,16,8,16));
        statusFooter.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
        footerBar.add(statusFooter, BorderLayout.CENTER);

        JPanel sideContent = new JPanel(new BorderLayout(0,0));
        sideContent.setOpaque(false);
        sideContent.add(top,       BorderLayout.NORTH);
        sideContent.add(listScroll, BorderLayout.CENTER);
        sideContent.add(detail,    BorderLayout.SOUTH);

        sidebar.add(sideContent, BorderLayout.CENTER);
        sidebar.add(footerBar,   BorderLayout.SOUTH);
        return sidebar;
    }

    /** Right main: hero + route finder card + schematic map + result card */
    private JPanel buildMain() {
        JPanel main = new JPanel(new BorderLayout(0,0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(C[0]); g.fillRect(0,0,getWidth(),getHeight());
            }
        };
        main.setOpaque(false);
        main.setBorder(new EmptyBorder(0,0,0,0));

        // ── Hero header ──
        JPanel hero = new JPanel(new BorderLayout(0,4)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(C[0]); g.fillRect(0,0,getWidth(),getHeight());
            }
        };
        hero.setOpaque(false);
        hero.setBorder(new CompoundBorder(
                new MatteBorder(0,0,1,0, new Color(0,0,0,0)){
                    @Override public void paintBorder(Component c,Graphics g,int x,int y,int w,int h){
                        g.setColor(C[4]); g.fillRect(x,y+h-1,w,1);
                    }
                },
                new EmptyBorder(22,28,18,28)));

        JLabel headline = new JLabel("Temukan arahmu.");
        headline.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
        JLabel sub = new JLabel("Jelajahi kampus, temukan lokasi, dan rencanakan perjalananmu.");
        sub.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));

        JPanel heroLeft = new JPanel(new BorderLayout(0,4));
        heroLeft.setOpaque(false);
        heroLeft.add(headline, BorderLayout.NORTH);
        heroLeft.add(sub,      BorderLayout.SOUTH);

        JPanel heroRight = new JPanel(new BorderLayout(0,2));
        heroRight.setOpaque(false);
        JLabel mapLabel = new JLabel("PETA KAMPUS");
        mapLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
        mapLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        JLabel mapPage  = new JLabel("01 / Overview");
        mapPage.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        mapPage.setHorizontalAlignment(SwingConstants.RIGHT);
        heroRight.add(mapLabel, BorderLayout.NORTH);
        heroRight.add(mapPage,  BorderLayout.SOUTH);

        hero.add(heroLeft,  BorderLayout.WEST);
        hero.add(heroRight, BorderLayout.EAST);

        // ── Route finder card ──
        JPanel routeCard = buildRouteCard();

        // ── Map ──
        JPanel mapWrapper = new JPanel(new BorderLayout());
        mapWrapper.setOpaque(false);
        mapWrapper.setBorder(new EmptyBorder(10,24,10,24));
        // "Peta kampus" label row
        JPanel mapHeader = new JPanel(new BorderLayout(0,0));
        mapHeader.setOpaque(false);
        JLabel mapTitle = new JLabel("Peta kampus");
        mapTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        JLabel mapClose = new JLabel("×");
        mapClose.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 16));
        mapClose.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        // right: "Peta visual" tag
        JLabel schematicTag = new JLabel("Peta visual") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(C[2]);
                g2.fillRoundRect(0,0,getWidth()-1,getHeight()-1,8,8);
                g2.setColor(C[4]);
                g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,8,8);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        schematicTag.setOpaque(false);
        schematicTag.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        schematicTag.setBorder(new EmptyBorder(5,12,5,12));
        mapHeader.setBorder(new EmptyBorder(0,0,8,0));
        mapHeader.add(mapTitle,     BorderLayout.WEST);
        mapHeader.add(schematicTag, BorderLayout.EAST);

        mapWrapper.add(mapHeader, BorderLayout.NORTH);
        mapWrapper.add(mapPanel,  BorderLayout.CENTER);

        // ── Result card ──
        JPanel resultCard = buildResultCard();

        // Scroll the whole right content
        JPanel content = new JPanel(new BorderLayout(0,0));
        content.setOpaque(false);
        content.add(hero,      BorderLayout.NORTH);

        JPanel scrollContent = new JPanel();
        scrollContent.setOpaque(false);
        scrollContent.setLayout(new BoxLayout(scrollContent, BoxLayout.Y_AXIS));
        scrollContent.add(routeCard);
        scrollContent.add(mapWrapper);
        scrollContent.add(resultCard);
        scrollContent.add(Box.createVerticalStrut(16));

        JScrollPane scroll = new JScrollPane(scrollContent);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUI(new MinimalScrollBarUI());
        scroll.getHorizontalScrollBar().setVisible(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        content.add(scroll, BorderLayout.CENTER);

        main.add(content, BorderLayout.CENTER);
        return main;
    }

    private JPanel buildRouteCard() {
        JPanel card = new JPanel(new BorderLayout(0,14)) {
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
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(16,22,18,22));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height + 100));

        // header row
        JPanel cardHeader = new JPanel(new BorderLayout(8,0));
        cardHeader.setOpaque(false);
        JLabel cardTitle = new JLabel("Cari rute terpendek", new RouteIcon(), SwingConstants.LEFT);
        cardTitle.setIconTextGap(8);
        cardTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        JLabel hint = new JLabel("Tentukan titik awal dan tujuanmu.");
        hint.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        hint.setHorizontalAlignment(SwingConstants.RIGHT);
        cardHeader.add(cardTitle, BorderLayout.WEST);
        cardHeader.add(hint,      BorderLayout.EAST);

        // form row
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;

        JLabel startLbl = new JLabel("Lokasi awal");
        startLbl.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        JLabel destLbl  = new JLabel("Lokasi tujuan");
        destLbl.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));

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
        findBtn.setBorder(new EmptyBorder(10,22,10,16));
        findBtn.setIcon(new ArrowIcon());
        findBtn.setHorizontalTextPosition(SwingConstants.LEFT);
        findBtn.addActionListener(e -> findRoute());

        // layout labels
        g.gridy=0; g.insets=new Insets(0,0,4,0);
        g.gridx=0; g.weightx=0.46; formAdd(form, startLbl, g);
        g.gridx=1; g.weightx=0.0;  g.insets=new Insets(0,8,4,8); formAdd(form, new JLabel(), g);
        g.gridx=2; g.weightx=0.46; g.insets=new Insets(0,0,4,0); formAdd(form, destLbl, g);
        g.gridx=3; g.weightx=0.0;  g.insets=new Insets(0,8,4,0); formAdd(form, new JLabel(), g);

        // combo row
        g.gridy=1; g.insets=new Insets(0,0,0,0);
        g.gridx=0; g.weightx=0.46; formAdd(form, startBox, g);
        g.gridx=1; g.weightx=0.0;  g.insets=new Insets(0,8,0,8); formAdd(form, swapBtn, g);
        g.gridx=2; g.weightx=0.46; g.insets=new Insets(0,0,0,0); formAdd(form, destBox, g);
        g.gridx=3; g.weightx=0.0;  g.insets=new Insets(0,10,0,0); formAdd(form, findBtn, g);

        card.add(cardHeader, BorderLayout.NORTH);
        card.add(form,       BorderLayout.CENTER);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(10,24,0,24));
        wrap.add(card, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel buildResultCard() {
        JPanel card = new JPanel(new BorderLayout(0,10)) {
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
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(18,22,18,22));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 200));

        // icon + text
        JLabel icon = new JLabel(new ResultIcon());
        JPanel textBlock = new JPanel(new BorderLayout(0,4));
        textBlock.setOpaque(false);
        JLabel rTitle = new JLabel("Perjalananmu dimulai di sini");
        rTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        resultText.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        textBlock.add(rTitle,      BorderLayout.NORTH);
        textBlock.add(resultText,  BorderLayout.CENTER);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        left.add(icon);
        left.add(textBlock);

        resultTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));

        card.add(left,        BorderLayout.WEST);
        card.add(resultTitle, BorderLayout.EAST);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setBorder(new EmptyBorder(0,24,0,24));
        wrap.add(card, BorderLayout.CENTER);
        return wrap;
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
        box.setPreferredSize(new Dimension(0, 42));
        box.setOpaque(false);
        box.setUI(new FlatComboUI());
        box.setRenderer(new LocComboRenderer());
    }

    private static void formAdd(JPanel p, Component c, GridBagConstraints g) {
        p.add(c, g);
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

        setStartBtn.addActionListener(e -> {
            if (selectedLoc == null) return;
            for (int i = 1; i < startBox.getItemCount(); i++) {
                if (startBox.getItemAt(i).location == selectedLoc) {
                    startBox.setSelectedIndex(i); break;
                }
            }
        });
    }

    private void updateDetail(Location loc) {
        selectedLoc = loc;
        if (loc == null) return;
        detailTitleLabel.setText(loc.getName());
        if (loc instanceof Building b) {
            detailSubLabel.setText(loc.getId() + " · Gedung");
            detailBadge.setText("Gedung");
        } else if (loc instanceof Room r) {
            detailSubLabel.setText(loc.getId() + " · " + (r.getType() == Room.RoomType.LABORATORY ? "Lab" : "Kelas"));
            detailBadge.setText(r.getType() == Room.RoomType.LABORATORY ? "Lab" : "Kelas");
        }
        setStartBtn.setEnabled(true);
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

        java.util.Optional<Route> result;
        try {
            result = finder.findShortestRoute(start.getId(), dest.getId());
        } catch (RuntimeException ex) {
            showErr(ex.getMessage());
            return;
        }

        if (result.isEmpty()) {
            resultText.setText("Tidak ada jalur antara " + start.getName() + " dan " + dest.getName() + ".");
            mapPanel.showEndpointsOnly(start, dest);
            showErr("Rute dari " + start.getName() + " ke " + dest.getName() + " tidak tersedia.");
            return;
        }

        Route route = result.get();
        mapPanel.showRoute(route.getLocations());

        if (start.getId().equals(dest.getId())) {
            resultText.setText("Anda sudah berada di " + start.getName() + " (0 m).");
            return;
        }

        List<Location> locs = route.getLocations();
        StringBuilder sb = new StringBuilder("Rute: ");
        for (int i = 0; i < locs.size(); i++) {
            sb.append(locs.get(i).getName());
            if (i < locs.size() - 1) sb.append(" → ");
        }
        sb.append("  |  Jarak: ").append(formatDist(route.getTotalDistance())).append(" m");
        resultText.setText(sb.toString());
        applyTheme();
    }

    private void applyTheme() {
        mapPanel.setDarkTheme(false);
        setBackground(C[0]);
        // propagate colours to labels
        applyFg(C[5], detailTitleLabel, detailSubLabel, resultText, resultTitle);
        applyFg(C[6], statusFooter, searchPlaceholder);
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

            JPanel row = new JPanel(new BorderLayout(8, 0)) {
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
            row.setBorder(new EmptyBorder(6,12,6,12));

            JLabel name = new JLabel(loc.getName(), new LocIcon(loc), SwingConstants.LEFT);
            name.setIconTextGap(8);
            name.setFont(new Font(Font.SANS_SERIF, sel ? Font.BOLD : Font.PLAIN, 13));
            name.setForeground(sel ? C[7] : C[5]);

            String typeStr = typeBadge(loc);
            JLabel badge = new JLabel(typeStr) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(badgeBg(loc));
                    g2.fillRoundRect(0,0,getWidth()-1,getHeight()-1,getHeight(),getHeight());
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            badge.setOpaque(false);
            badge.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 10));
            badge.setForeground(badgeFg(loc));
            badge.setBorder(new EmptyBorder(2,8,2,8));

            JLabel sub = new JLabel(subText(loc));
            sub.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
            sub.setForeground(C[6]);

            JPanel textCol = new JPanel(new BorderLayout(0,1));
            textCol.setOpaque(false);
            textCol.add(name, BorderLayout.NORTH);
            textCol.add(sub,  BorderLayout.SOUTH);

            row.add(textCol, BorderLayout.CENTER);

            if (sel) {
                JLabel arrow = new JLabel("›");
                arrow.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 18));
                arrow.setForeground(C[7]);
                arrow.setBorder(new EmptyBorder(0, 4, 0, 4));
                row.add(arrow, BorderLayout.EAST);
            } else {
                JPanel badgeWrap = new JPanel(new GridBagLayout());
                badgeWrap.setOpaque(false);
                badgeWrap.add(badge);
                row.add(badgeWrap, BorderLayout.EAST);
            }
            return row;
        }
    }

    private String typeBadge(Location l) {
        if (l instanceof Building)                      return "Gedung";
        if (l instanceof Room r && r.getType() == Room.RoomType.LABORATORY) return "Lab";
        return "Kelas";
    }
    private String subText(Location l) {
        if (l instanceof Building)  return "Gedung · " + l.getId();
        if (l instanceof Room r)   return (r.getType() == Room.RoomType.LABORATORY ? "Lab" : "Kelas") + " · " + l.getId();
        return l.getId();
    }
    private Color badgeBg(Location l) {
        if (l instanceof Building) return C[9];
        if (l instanceof Room r && r.getType() == Room.RoomType.LABORATORY) return C[10];
        return C[11];
    }
    private Color badgeFg(Location l) {
        if (l instanceof Building) return new Color(0x2D,0x5A,0x1A);
        if (l instanceof Room r && r.getType() == Room.RoomType.LABORATORY)
            return new Color(0x1E,0x40,0x7E);
        return new Color(0x7C,0x4A,0x05);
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
