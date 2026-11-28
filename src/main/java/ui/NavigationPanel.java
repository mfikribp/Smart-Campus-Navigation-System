package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.MultipleGradientPaint.CycleMethod;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.List;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.plaf.basic.ComboPopup;

import manager.LocationManager;
import model.Building;
import model.Location;
import model.Room;
import model.Route;
import navigation.RouteFinder;

/**
 * Displays campus locations and shortest-route controls with a glassmorphism
 * UI.
 */
public class NavigationPanel extends JPanel {
    private static final Theme DARK_THEME = new Theme(
            true,
            new Color(0x0C, 0x12, 0x18),
            new Color(0x13, 0x1C, 0x26),
            new Color(20, 150, 120, 44),
            new Color(56, 150, 210, 40),
            new Color(99, 102, 195, 38),
            new Color(26, 35, 45, 168),
            new Color(255, 255, 255, 15),
            new Color(255, 255, 255, 32),
            new Color(18, 25, 34, 158),
            new Color(0x18, 0x22, 0x2C),
            new Color(255, 255, 255, 24),
            new Color(0xDC, 0xE3, 0xEC),
            new Color(0x8B, 0x95, 0xA5),
            new Color(0x22, 0x8B, 0x66),
            new Color(0x2A, 0x9D, 0x74),
            new Color(0xEC, 0xFD, 0xF5),
            new Color(255, 255, 255, 16),
            new Color(255, 255, 255, 28),
            new Color(34, 139, 102, 42),
            new Color(0xA7, 0xF3, 0xD0),
            new Color(59, 130, 246, 36),
            new Color(0xA5, 0xC8, 0xF8),
            new Color(16, 185, 129, 36),
            new Color(0x86, 0xDF, 0xBC),
            new Color(245, 158, 11, 36),
            new Color(0xF5, 0xCE, 0x78));

    private static final Theme LIGHT_THEME = new Theme(
            false,
            new Color(0xEB, 0xF0, 0xF6),
            new Color(0xE2, 0xE9, 0xF2),
            new Color(52, 190, 145, 42),
            new Color(80, 175, 230, 44),
            new Color(145, 115, 225, 36),
            new Color(250, 252, 255, 175),
            new Color(255, 255, 255, 90),
            new Color(255, 255, 255, 195),
            new Color(238, 243, 249, 180),
            new Color(0xF3, 0xF6, 0xFA),
            new Color(15, 23, 42, 18),
            new Color(0x26, 0x32, 0x44),
            new Color(0x64, 0x74, 0x8B),
            new Color(0x2B, 0x8A, 0x6E),
            new Color(0x24, 0x77, 0x5E),
            new Color(0xF8, 0xFA, 0xFC),
            new Color(255, 255, 255, 155),
            new Color(226, 232, 240, 185),
            new Color(43, 138, 110, 26),
            new Color(0x1E, 0x6B, 0x54),
            new Color(219, 234, 254, 170),
            new Color(0x2D, 0x5A, 0x9E),
            new Color(209, 250, 229, 170),
            new Color(0x1E, 0x6B, 0x54),
            new Color(254, 243, 199, 170),
            new Color(0x9A, 0x5B, 0x1A));

    private final LocationManager locations;
    private final RouteFinder finder;
    private final DefaultListModel<Location> locationListModel = new DefaultListModel<>();
    private final JList<Location> locationList = new JList<>(locationListModel);
    private final JComboBox<LocationChoice> startChoice = new JComboBox<>();
    private final JComboBox<LocationChoice> destinationChoice = new JComboBox<>();
    private final JTextArea detailArea = new JTextArea();
    private final JTextArea routeArea = new JTextArea();

    private Theme theme = DARK_THEME;
    private GlassCard navbarCard;
    private GlassCard leftCard;
    private GlassCard detailCard;
    private GlassCard finderCard;
    private GlassCard resultCard;
    private GlassCard detailInset;
    private GlassCard routeInset;
    private JScrollPane listScroll;
    private JScrollPane detailScroll;
    private JScrollPane routeScroll;
    private JLabel brandTitle;
    private JLabel brandSubtitle;
    private PillLabel countPill;
    private PillButton themeToggleButton;
    private JLabel listTitle;
    private JLabel detailTitle;
    private JLabel finderTitle;
    private JLabel startLabel;
    private JLabel destinationLabel;
    private JLabel resultTitle;
    private PillButton swapButton;
    private PillButton findButton;

    public NavigationPanel(LocationManager locations, RouteFinder finder) {
        super(new BorderLayout(16, 16));
        this.locations = locations;
        this.finder = finder;
        setOpaque(true);
        setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        populateLocationControls();
        buildLayout();
        registerEvents();
        applyTheme();
    }

    boolean isDarkTheme() {
        return theme.dark;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int w = getWidth();
        int h = getHeight();
        g2.setPaint(new GradientPaint(0, 0, theme.bgTop, w, h, theme.bgBottom));
        g2.fillRect(0, 0, w, h);

        paintGlow(g2, w * 0.14f, h * 0.18f, Math.max(w, h) * 0.45f, theme.glowOne);
        paintGlow(g2, w * 0.85f, h * 0.24f, Math.max(w, h) * 0.42f, theme.glowTwo);
        paintGlow(g2, w * 0.56f, h * 0.86f, Math.max(w, h) * 0.48f, theme.glowThree);
        g2.dispose();
    }

    private void paintGlow(Graphics2D g2, float cx, float cy, float radius, Color color) {
        if (radius <= 0) {
            return;
        }
        Color transparent = new Color(color.getRed(), color.getGreen(), color.getBlue(), 0);
        RadialGradientPaint paint = new RadialGradientPaint(
                new Point2D.Float(cx, cy),
                radius,
                new float[] { 0f, 1f },
                new Color[] { color, transparent },
                CycleMethod.NO_CYCLE);
        g2.setPaint(paint);
        g2.fillOval((int) (cx - radius), (int) (cy - radius), (int) (radius * 2), (int) (radius * 2));
    }

    private void populateLocationControls() {
        startChoice.addItem(new LocationChoice(null, "— Pilih lokasi —"));
        destinationChoice.addItem(new LocationChoice(null, "— Pilih lokasi —"));
        for (Location location : locations.getAllLocations()) {
            locationListModel.addElement(location);
            LocationChoice choice = new LocationChoice(location, location.toString());
            startChoice.addItem(choice);
            destinationChoice.addItem(choice);
        }
    }

    private void buildLayout() {
        add(buildNavbar(), BorderLayout.NORTH);

        JPanel workspace = new JPanel(new BorderLayout(16, 16));
        workspace.setOpaque(false);
        workspace.add(buildLeftColumn(), BorderLayout.WEST);
        workspace.add(buildRightColumn(), BorderLayout.CENTER);
        add(workspace, BorderLayout.CENTER);
    }

    private JPanel buildNavbar() {
        navbarCard = new GlassCard(20, new BorderLayout(12, 0));
        navbarCard.setBorder(BorderFactory.createEmptyBorder(13, 20, 13, 20));

        JPanel brandBox = new JPanel(new BorderLayout(0, 2));
        brandBox.setOpaque(false);
        brandTitle = new JLabel("Smart Campus Navigation");
        brandTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 19));
        brandSubtitle = new JLabel("Navigasi rute terpendek antargedung & ruangan kampus");
        brandSubtitle.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        brandBox.add(brandTitle, BorderLayout.NORTH);
        brandBox.add(brandSubtitle, BorderLayout.SOUTH);

        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        countPill = new PillLabel(locations.getAllLocations().size() + " Lokasi");
        themeToggleButton = new PillButton("Dark Mode", false);
        themeToggleButton.setIconTextGap(7);
        themeToggleButton.addActionListener(event -> toggleTheme());

        rightActions.add(countPill);
        rightActions.add(themeToggleButton);

        navbarCard.add(brandBox, BorderLayout.WEST);
        navbarCard.add(rightActions, BorderLayout.EAST);
        return navbarCard;
    }

    private JPanel buildLeftColumn() {
        JPanel leftColumn = new JPanel(new BorderLayout(0, 14));
        leftColumn.setOpaque(false);
        leftColumn.setPreferredSize(new Dimension(310, 0));

        leftCard = new GlassCard(20, new BorderLayout(0, 10));
        leftCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));

        listTitle = new JLabel("DAFTAR LOKASI");
        listTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        leftCard.add(listTitle, BorderLayout.NORTH);

        locationList.setOpaque(false);
        locationList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        locationList.setFixedCellHeight(40);
        locationList.setCellRenderer(new LocationListRenderer());
        listScroll = createTransparentScrollPane(locationList);
        leftCard.add(listScroll, BorderLayout.CENTER);

        detailCard = new GlassCard(20, new BorderLayout(0, 8));
        detailCard.setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        detailCard.setPreferredSize(new Dimension(0, 180));

        detailTitle = new JLabel("DETAIL LOKASI");
        detailTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        detailCard.add(detailTitle, BorderLayout.NORTH);

        detailArea.setOpaque(false);
        detailArea.setEditable(false);
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        detailArea.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        detailArea.setText("Pilih lokasi dari daftar untuk melihat detail.");
        detailScroll = createTransparentScrollPane(detailArea);

        detailInset = new GlassCard(14, new BorderLayout());
        detailInset.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        detailInset.add(detailScroll, BorderLayout.CENTER);
        detailCard.add(detailInset, BorderLayout.CENTER);

        leftColumn.add(leftCard, BorderLayout.CENTER);
        leftColumn.add(detailCard, BorderLayout.SOUTH);
        return leftColumn;
    }

    private JPanel buildRightColumn() {
        JPanel rightColumn = new JPanel(new BorderLayout(0, 14));
        rightColumn.setOpaque(false);

        finderCard = new GlassCard(20, new BorderLayout(0, 12));
        finderCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        finderTitle = new JLabel("CARI RUTE TERPENDEK");
        finderTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        finderCard.add(finderTitle, BorderLayout.NORTH);

        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        gbc.gridx = 0;

        startLabel = new JLabel("Lokasi awal");
        startLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 5, 0);
        formGrid.add(startLabel, gbc);

        configureGlassComboBox(startChoice);
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 12, 0);
        formGrid.add(startChoice, gbc);

        destinationLabel = new JLabel("Lokasi tujuan");
        destinationLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 5, 0);
        formGrid.add(destinationLabel, gbc);

        configureGlassComboBox(destinationChoice);
        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 14, 0);
        formGrid.add(destinationChoice, gbc);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        buttonRow.setOpaque(false);
        findButton = new PillButton("Cari Rute", true);
        findButton.addActionListener(event -> findRoute());
        swapButton = new PillButton("Tukar", false);
        swapButton.addActionListener(event -> swapLocations());
        buttonRow.add(findButton);
        buttonRow.add(swapButton);

        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 0, 0);
        formGrid.add(buttonRow, gbc);

        finderCard.add(formGrid, BorderLayout.CENTER);

        resultCard = new GlassCard(20, new BorderLayout(0, 10));
        resultCard.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        resultTitle = new JLabel("HASIL RUTE");
        resultTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        resultCard.add(resultTitle, BorderLayout.NORTH);

        routeArea.setOpaque(false);
        routeArea.setEditable(false);
        routeArea.setLineWrap(true);
        routeArea.setWrapStyleWord(true);
        routeArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        routeArea.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        routeArea.setText("Pilih lokasi awal dan tujuan, lalu tekan Cari Rute.");
        routeScroll = createTransparentScrollPane(routeArea);

        routeInset = new GlassCard(14, new BorderLayout());
        routeInset.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        routeInset.add(routeScroll, BorderLayout.CENTER);
        resultCard.add(routeInset, BorderLayout.CENTER);

        rightColumn.add(finderCard, BorderLayout.NORTH);
        rightColumn.add(resultCard, BorderLayout.CENTER);
        return rightColumn;
    }

    private JScrollPane createTransparentScrollPane(Component view) {
        JScrollPane scroll = new JScrollPane(view);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUI(new GlassScrollBarUI());
        scroll.getHorizontalScrollBar().setUI(new GlassScrollBarUI());
        scroll.getVerticalScrollBar().setOpaque(false);
        scroll.getHorizontalScrollBar().setOpaque(false);
        return scroll;
    }

    private void configureGlassComboBox(JComboBox<LocationChoice> comboBox) {
        comboBox.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        comboBox.setPreferredSize(new Dimension(0, 38));
        comboBox.setOpaque(false);
        comboBox.setUI(new GlassComboBoxUI());
        comboBox.setRenderer(new GlassComboRenderer());
    }

    private void registerEvents() {
        locationList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                Location selected = locationList.getSelectedValue();
                if (selected != null) {
                    detailArea.setText("ID: " + selected.getId()
                            + "\nNama: " + selected.getName()
                            + "\nTipe: " + formatLocationType(selected)
                            + "\nDeskripsi: " + selected.getDescription()
                            + "\n\n" + selected.getLocationInfo());
                    detailArea.setCaretPosition(0);
                }
            }
        });
    }

    private void toggleTheme() {
        boolean oldDark = theme.dark;
        theme = oldDark ? LIGHT_THEME : DARK_THEME;
        applyTheme();
        firePropertyChange("darkTheme", oldDark, theme.dark);
    }

    private void applyTheme() {
        setBackground(theme.bgTop);

        navbarCard.setColors(theme.glassFill, theme.glassSheen, theme.glassBorder);
        leftCard.setColors(theme.glassFill, theme.glassSheen, theme.glassBorder);
        detailCard.setColors(theme.glassFill, theme.glassSheen, theme.glassBorder);
        finderCard.setColors(theme.glassFill, theme.glassSheen, theme.glassBorder);
        resultCard.setColors(theme.glassFill, theme.glassSheen, theme.glassBorder);

        detailInset.setColors(theme.insetFill, theme.glassSheen, theme.insetBorder);
        routeInset.setColors(theme.insetFill, theme.glassSheen, theme.insetBorder);

        brandTitle.setForeground(theme.textPrimary);
        brandSubtitle.setForeground(theme.textMuted);

        countPill.setColors(theme.ghostBg, theme.textMuted, theme.glassBorder);
        themeToggleButton.setText(theme.dark ? "Dark Mode" : "Light Mode");
        themeToggleButton.setIcon(new ThemeIcon(theme.dark, theme.textPrimary));
        themeToggleButton.setToolTipText(theme.dark ? "Beralih ke Light Mode" : "Beralih ke Dark Mode");
        themeToggleButton.setColors(theme.ghostBg, theme.ghostHoverBg, theme.textPrimary, theme.glassBorder);

        listTitle.setForeground(theme.textMuted);
        detailTitle.setForeground(theme.textMuted);
        finderTitle.setForeground(theme.textMuted);
        resultTitle.setForeground(theme.textMuted);

        startLabel.setForeground(theme.textPrimary);
        destinationLabel.setForeground(theme.textPrimary);

        locationList.setForeground(theme.textPrimary);
        detailArea.setForeground(theme.textPrimary);
        routeArea.setForeground(theme.textPrimary);

        startChoice.setForeground(theme.textPrimary);
        startChoice.setBackground(theme.popupBg);
        destinationChoice.setForeground(theme.textPrimary);
        destinationChoice.setBackground(theme.popupBg);

        findButton.setColors(theme.primaryBg, theme.primaryHoverBg, theme.primaryFg, theme.primaryBg);
        swapButton.setColors(theme.ghostBg, theme.ghostHoverBg, theme.textPrimary, theme.glassBorder);

        startChoice.repaint();
        destinationChoice.repaint();
        locationList.repaint();
        repaint();
    }

    private void swapLocations() {
        int startIdx = startChoice.getSelectedIndex();
        int destIdx = destinationChoice.getSelectedIndex();
        startChoice.setSelectedIndex(destIdx);
        destinationChoice.setSelectedIndex(startIdx);
    }

    private void findRoute() {
        Location start = selectedLocation(startChoice);
        Location destination = selectedLocation(destinationChoice);
        if (start == null) {
            showInputError("Pilih lokasi awal terlebih dahulu.");
            return;
        }
        if (destination == null) {
            showInputError("Pilih lokasi tujuan terlebih dahulu.");
            return;
        }

        Optional<Route> result;
        try {
            result = finder.findShortestRoute(start.getId(), destination.getId());
        } catch (RuntimeException exception) {
            routeArea.setText("");
            showInputError(exception.getMessage() != null && !exception.getMessage().isBlank()
                    ? exception.getMessage()
                    : "Lokasi tidak ditemukan. Muat ulang data lalu coba lagi.");
            return;
        }

        if (result.isEmpty()) {
            routeArea.setText("");
            showInputError("Rute dari " + start.getName() + " ke " + destination.getName()
                    + " tidak tersedia. Kedua lokasi tidak terhubung.");
            return;
        }

        Route route = result.get();
        if (start.getId().equals(destination.getId())) {
            routeArea.setText("Anda sudah berada di lokasi tujuan (0 m).\n\n1. "
                    + start.getName() + "\n\nTotal jarak: 0 m");
            routeArea.setCaretPosition(0);
            return;
        }

        StringBuilder text = new StringBuilder("Rute ditemukan:\n\n");
        List<Location> routeLocations = route.getLocations();
        for (int i = 0; i < routeLocations.size(); i++) {
            text.append(i + 1).append(". ").append(routeLocations.get(i).getName());
            if (i < routeLocations.size() - 1) {
                text.append('\n');
            }
        }
        text.append("\n\nTotal jarak: ").append(formatDistance(route.getTotalDistance())).append(" m");
        routeArea.setText(text.toString());
        routeArea.setCaretPosition(0);
    }

    private Location selectedLocation(JComboBox<LocationChoice> comboBox) {
        LocationChoice choice = (LocationChoice) comboBox.getSelectedItem();
        return choice == null ? null : choice.location;
    }

    private void showInputError(String message) {
        JOptionPane.showMessageDialog(this, message, "Informasi", JOptionPane.INFORMATION_MESSAGE);
    }

    private String formatDistance(double distance) {
        return distance == Math.rint(distance)
                ? Long.toString((long) distance)
                : Double.toString(distance);
    }

    private String formatLocationType(Location location) {
        if (location instanceof Building) {
            return "Gedung";
        }
        if (location instanceof Room room) {
            return room.getType() == Room.RoomType.LABORATORY ? "Lab" : "Kelas";
        }
        return location.getClass().getSimpleName();
    }

    private final class LocationListRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {
            JPanel row = new JPanel(new BorderLayout(8, 0)) {
                @Override
                protected void paintComponent(Graphics g) {
                    if (isSelected) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(theme.selectedBg);
                        g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 12, 12);
                        g2.dispose();
                    }
                }
            };
            row.setOpaque(false);
            row.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));

            Location location = (Location) value;
            JLabel nameLabel = new JLabel(location.getName());
            nameLabel.setFont(new Font(Font.SANS_SERIF, isSelected ? Font.BOLD : Font.PLAIN, 13));
            nameLabel.setForeground(isSelected ? theme.selectedFg : theme.textPrimary);

            PillLabel badge = new PillLabel(formatLocationType(location));
            if (location instanceof Building) {
                badge.setColors(theme.buildingBadgeBg, theme.buildingBadgeFg, theme.buildingBadgeBg);
            } else if (location instanceof Room room && room.getType() == Room.RoomType.LABORATORY) {
                badge.setColors(theme.labBadgeBg, theme.labBadgeFg, theme.labBadgeBg);
            } else {
                badge.setColors(theme.classroomBadgeBg, theme.classroomBadgeFg, theme.classroomBadgeBg);
            }

            row.add(nameLabel, BorderLayout.CENTER);
            row.add(badge, BorderLayout.EAST);
            return row;
        }
    }

    private final class GlassComboRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            label.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            label.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
            if (index == -1) {
                label.setOpaque(false);
                label.setForeground(theme.textPrimary);
            } else {
                label.setOpaque(true);
                label.setBackground(isSelected ? theme.primaryBg : theme.popupBg);
                label.setForeground(isSelected ? theme.primaryFg : theme.textPrimary);
            }
            return label;
        }
    }

    private final class GlassComboBoxUI extends BasicComboBoxUI {
        @Override
        protected JButton createArrowButton() {
            JButton arrow = new JButton() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(theme.textMuted);
                    int cx = getWidth() / 2;
                    int cy = getHeight() / 2;
                    int[] xs = { cx - 4, cx + 4, cx };
                    int[] ys = { cy - 2, cy - 2, cy + 3 };
                    g2.fillPolygon(xs, ys, 3);
                    g2.dispose();
                }
            };
            arrow.setOpaque(false);
            arrow.setContentAreaFilled(false);
            arrow.setBorderPainted(false);
            arrow.setFocusPainted(false);
            arrow.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            return arrow;
        }

        @Override
        protected ComboPopup createPopup() {
            BasicComboPopup popup = new BasicComboPopup(comboBox) {
                @Override
                protected JScrollPane createScroller() {
                    JScrollPane scroller = super.createScroller();
                    scroller.getVerticalScrollBar().setUI(new GlassScrollBarUI());
                    return scroller;
                }
            };
            popup.setBorder(BorderFactory.createLineBorder(theme.insetBorder, 1));
            return popup;
        }

        @Override
        public void paint(Graphics g, JComponent c) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = c.getWidth();
            int h = c.getHeight();
            g2.setColor(theme.insetFill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);
            g2.setColor(theme.insetBorder);
            g2.drawRoundRect(0, 0, w - 1, h - 1, 14, 14);
            g2.dispose();
            super.paint(g, c);
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
            // Keep translucent glass background painted in paint()
        }
    }

    private final class GlassScrollBarUI extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = theme.glassBorder;
            trackColor = new Color(0, 0, 0, 0);
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return createZeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return createZeroButton();
        }

        private JButton createZeroButton() {
            JButton button = new JButton();
            button.setPreferredSize(new Dimension(0, 0));
            button.setMinimumSize(new Dimension(0, 0));
            button.setMaximumSize(new Dimension(0, 0));
            return button;
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle trackBounds) {
            // Transparent track
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(theme.glassBorder);
            g2.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2,
                    Math.max(4, thumbBounds.width - 4), Math.max(4, thumbBounds.height - 4), 8, 8);
            g2.dispose();
        }
    }

    private static final class LocationChoice {
        private final Location location;
        private final String label;

        private LocationChoice(Location location, String label) {
            this.location = location;
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final class GlassCard extends JPanel {
        private final int radius;
        private Color fill = Color.WHITE;
        private Color sheen = Color.WHITE;
        private Color stroke = Color.LIGHT_GRAY;

        private GlassCard(int radius, BorderLayout layout) {
            super(layout);
            this.radius = radius;
            setOpaque(false);
        }

        private void setColors(Color fill, Color sheen, Color stroke) {
            this.fill = fill;
            this.sheen = sheen;
            this.stroke = stroke;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);

            Color sheenBottom = new Color(sheen.getRed(), sheen.getGreen(), sheen.getBlue(), 0);
            g2.setPaint(new GradientPaint(0, 0, sheen, 0, h * 0.55f, sheenBottom));
            g2.fillRoundRect(0, 0, w - 1, h - 1, radius, radius);

            g2.setColor(stroke);
            g2.drawRoundRect(0, 0, w - 1, h - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class PillLabel extends JLabel {
        private Color bg = Color.LIGHT_GRAY;
        private Color border = Color.GRAY;

        private PillLabel(String text) {
            super(text, SwingConstants.CENTER);
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
            setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
            setOpaque(false);
        }

        private void setColors(Color bg, Color fg, Color border) {
            this.bg = bg;
            this.border = border;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class PillButton extends JButton {
        private Color normalBg = Color.DARK_GRAY;
        private Color hoverBg = Color.BLACK;
        private Color border = Color.DARK_GRAY;
        private boolean hovered;

        private PillButton(String text, boolean primary) {
            super(text);
            setFont(new Font(Font.SANS_SERIF, primary ? Font.BOLD : Font.PLAIN, 13));
            setBorder(BorderFactory.createEmptyBorder(9, 20, 9, 20));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        private void setColors(Color normalBg, Color hoverBg, Color fg, Color border) {
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.border = border;
            setForeground(fg);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g2.setColor(hovered ? hoverBg : normalBg);
            g2.fillRoundRect(0, 0, w - 1, h - 1, h, h);
            g2.setColor(border);
            g2.drawRoundRect(0, 0, w - 1, h - 1, h, h);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class ThemeIcon implements Icon {
        private static final int SIZE = 15;
        private final boolean moon;
        private final Color color;

        private ThemeIcon(boolean moon, Color color) {
            this.moon = moon;
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            if (moon) {
                Area crescent = new Area(new Ellipse2D.Double(x + 1.5, y + 1.5, 12, 12));
                crescent.subtract(new Area(new Ellipse2D.Double(x + 5.5, y + 0.5, 11, 11)));
                g2.fill(crescent);
            } else {
                double cx = x + SIZE / 2.0;
                double cy = y + SIZE / 2.0;
                g2.fill(new Ellipse2D.Double(cx - 3.2, cy - 3.2, 6.4, 6.4));
                for (int i = 0; i < 8; i++) {
                    double angle = i * Math.PI / 4.0;
                    int x1 = (int) Math.round(cx + Math.cos(angle) * 4.8);
                    int y1 = (int) Math.round(cy + Math.sin(angle) * 4.8);
                    int x2 = (int) Math.round(cx + Math.cos(angle) * 6.8);
                    int y2 = (int) Math.round(cy + Math.sin(angle) * 6.8);
                    g2.drawLine(x1, y1, x2, y2);
                }
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return SIZE;
        }

        @Override
        public int getIconHeight() {
            return SIZE;
        }
    }

    private static final class Theme {
        private final boolean dark;
        private final Color bgTop;
        private final Color bgBottom;
        private final Color glowOne;
        private final Color glowTwo;
        private final Color glowThree;
        private final Color glassFill;
        private final Color glassSheen;
        private final Color glassBorder;
        private final Color insetFill;
        private final Color popupBg;
        private final Color insetBorder;
        private final Color textPrimary;
        private final Color textMuted;
        private final Color primaryBg;
        private final Color primaryHoverBg;
        private final Color primaryFg;
        private final Color ghostBg;
        private final Color ghostHoverBg;
        private final Color selectedBg;
        private final Color selectedFg;
        private final Color buildingBadgeBg;
        private final Color buildingBadgeFg;
        private final Color classroomBadgeBg;
        private final Color classroomBadgeFg;
        private final Color labBadgeBg;
        private final Color labBadgeFg;

        private Theme(
                boolean dark,
                Color bgTop,
                Color bgBottom,
                Color glowOne,
                Color glowTwo,
                Color glowThree,
                Color glassFill,
                Color glassSheen,
                Color glassBorder,
                Color insetFill,
                Color popupBg,
                Color insetBorder,
                Color textPrimary,
                Color textMuted,
                Color primaryBg,
                Color primaryHoverBg,
                Color primaryFg,
                Color ghostBg,
                Color ghostHoverBg,
                Color selectedBg,
                Color selectedFg,
                Color buildingBadgeBg,
                Color buildingBadgeFg,
                Color classroomBadgeBg,
                Color classroomBadgeFg,
                Color labBadgeBg,
                Color labBadgeFg) {
            this.dark = dark;
            this.bgTop = bgTop;
            this.bgBottom = bgBottom;
            this.glowOne = glowOne;
            this.glowTwo = glowTwo;
            this.glowThree = glowThree;
            this.glassFill = glassFill;
            this.glassSheen = glassSheen;
            this.glassBorder = glassBorder;
            this.insetFill = insetFill;
            this.popupBg = popupBg;
            this.insetBorder = insetBorder;
            this.textPrimary = textPrimary;
            this.textMuted = textMuted;
            this.primaryBg = primaryBg;
            this.primaryHoverBg = primaryHoverBg;
            this.primaryFg = primaryFg;
            this.ghostBg = ghostBg;
            this.ghostHoverBg = ghostHoverBg;
            this.selectedBg = selectedBg;
            this.selectedFg = selectedFg;
            this.buildingBadgeBg = buildingBadgeBg;
            this.buildingBadgeFg = buildingBadgeFg;
            this.classroomBadgeBg = classroomBadgeBg;
            this.classroomBadgeFg = classroomBadgeFg;
            this.labBadgeBg = labBadgeBg;
            this.labBadgeFg = labBadgeFg;
        }
    }
}
