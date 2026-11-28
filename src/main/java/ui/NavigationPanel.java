package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

import manager.LocationManager;
import model.Location;
import model.Route;
import navigation.RouteFinder;

/**
 * Displays campus locations and shortest-route controls with a macOS-inspired UI.
 */
public class NavigationPanel extends JPanel {
    // Palet warna macOS Light Mode
    private static final Color MAC_SIDEBAR_BG = new Color(242, 242, 247);
    private static final Color MAC_CANVAS_BG = new Color(245, 245, 247);
    private static final Color MAC_CARD_BG = Color.WHITE;
    private static final Color MAC_BORDER = new Color(229, 229, 234);
    private static final Color MAC_TEXT_PRIMARY = new Color(29, 29, 31);
    private static final Color MAC_TEXT_SECONDARY = new Color(134, 134, 139);
    private static final Color MAC_BLUE = new Color(0, 122, 255);
    private static final Color MAC_BLUE_HOVER = new Color(0, 102, 214);
    private static final Color MAC_SECONDARY_BTN = new Color(235, 235, 240);
    private static final Color MAC_SECONDARY_BTN_HOVER = new Color(224, 224, 230);

    private final LocationManager locations;
    private final RouteFinder finder;
    private final DefaultListModel<Location> locationListModel = new DefaultListModel<>();
    private final JList<Location> locationList = new JList<>(locationListModel);
    private final JComboBox<LocationChoice> startChoice = new JComboBox<>();
    private final JComboBox<LocationChoice> destinationChoice = new JComboBox<>();
    private final JTextArea detailArea = new JTextArea(6, 20);
    private final JTextArea routeArea = new JTextArea();
    private final RoundedButton findButton = new RoundedButton("Cari Rute", MAC_BLUE, MAC_BLUE_HOVER, Color.WHITE);
    private final RoundedButton swapButton = new RoundedButton("Tukar", MAC_SECONDARY_BTN, MAC_SECONDARY_BTN_HOVER, MAC_TEXT_PRIMARY);

    public NavigationPanel(LocationManager locations, RouteFinder finder) {
        super(new BorderLayout());
        this.locations = locations;
        this.finder = finder;
        setBackground(MAC_CANVAS_BG);
        populateLocationControls();
        buildLayout();
        registerEvents();
    }

    JButton getDefaultButton() {
        return findButton;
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
        // === SIDEBAR KIRI (Gaya macOS Finder/Notes) ===
        JPanel sidebar = new JPanel(new BorderLayout(0, 12));
        sidebar.setBackground(MAC_SIDEBAR_BG);
        sidebar.setBorder(BorderFactory.createEmptyBorder(16, 12, 16, 12));
        sidebar.setMinimumSize(new Dimension(265, 0));

        JLabel sidebarTitle = new JLabel("LOKASI KAMPUS");
        sidebarTitle.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        sidebarTitle.setForeground(MAC_TEXT_SECONDARY);
        sidebarTitle.setBorder(BorderFactory.createEmptyBorder(0, 8, 2, 0));

        locationList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        locationList.setBackground(MAC_SIDEBAR_BG);
        locationList.setFixedCellHeight(34);
        locationList.setCellRenderer(new MacListCellRenderer());

        JScrollPane listScroll = new JScrollPane(locationList);
        listScroll.setBorder(BorderFactory.createEmptyBorder());
        listScroll.getViewport().setBackground(MAC_SIDEBAR_BG);

        JPanel listSection = new JPanel(new BorderLayout(0, 6));
        listSection.setOpaque(false);
        listSection.add(sidebarTitle, BorderLayout.NORTH);
        listSection.add(listScroll, BorderLayout.CENTER);

        // Kartu Detail Lokasi di bagian bawah sidebar
        RoundedPanel detailCard = createMacCard("Detail Lokasi");
        detailArea.setEditable(false);
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        detailArea.setForeground(MAC_TEXT_PRIMARY);
        detailArea.setBackground(MAC_CARD_BG);
        detailArea.setMargin(new Insets(4, 2, 4, 2));
        detailArea.setText("Pilih lokasi dari daftar untuk melihat detail.");

        JScrollPane detailScroll = new JScrollPane(detailArea);
        detailScroll.setBorder(BorderFactory.createEmptyBorder());
        detailScroll.getViewport().setBackground(MAC_CARD_BG);
        detailCard.add(detailScroll, BorderLayout.CENTER);

        sidebar.add(listSection, BorderLayout.CENTER);
        sidebar.add(detailCard, BorderLayout.SOUTH);

        // === AREA KANAN (Workspace) ===
        JPanel workspace = new JPanel(new BorderLayout(0, 14));
        workspace.setBackground(MAC_CANVAS_BG);
        workspace.setBorder(BorderFactory.createEmptyBorder(18, 20, 16, 20));

        // Header judul ala macOS
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setOpaque(false);
        JLabel heading = new JLabel("Smart Campus Navigation", SwingConstants.LEFT);
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 21));
        heading.setForeground(MAC_TEXT_PRIMARY);
        JLabel subHeading = new JLabel("Temukan rute terpendek antar gedung dan fasilitas kampus");
        subHeading.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        subHeading.setForeground(MAC_TEXT_SECONDARY);
        headerPanel.add(heading, BorderLayout.NORTH);
        headerPanel.add(subHeading, BorderLayout.SOUTH);

        // Kartu Form Pencarian
        RoundedPanel formCard = createMacCard("Cari Rute Terpendek");
        JPanel formGrid = new JPanel(new GridBagLayout());
        formGrid.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel startLabel = new JLabel("Lokasi awal");
        startLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        startLabel.setForeground(MAC_TEXT_PRIMARY);
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formGrid.add(startLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(6, 8, 6, 0);
        startChoice.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        startChoice.setBackground(Color.WHITE);
        formGrid.add(startChoice, gbc);

        JLabel destLabel = new JLabel("Lokasi tujuan");
        destLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        destLabel.setForeground(MAC_TEXT_PRIMARY);
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        gbc.insets = new Insets(6, 0, 6, 8);
        formGrid.add(destLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        gbc.insets = new Insets(6, 8, 6, 0);
        destinationChoice.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        destinationChoice.setBackground(Color.WHITE);
        formGrid.add(destinationChoice, gbc);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonPanel.setOpaque(false);
        buttonPanel.add(swapButton);
        buttonPanel.add(findButton);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(10, 0, 0, 0);
        formGrid.add(buttonPanel, gbc);

        formCard.add(formGrid, BorderLayout.CENTER);

        // Kartu Hasil Rute
        RoundedPanel resultCard = createMacCard("Hasil Rute");
        routeArea.setEditable(false);
        routeArea.setLineWrap(true);
        routeArea.setWrapStyleWord(true);
        routeArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        routeArea.setForeground(MAC_TEXT_PRIMARY);
        routeArea.setBackground(MAC_CARD_BG);
        routeArea.setMargin(new Insets(6, 2, 6, 2));
        routeArea.setText("Pilih lokasi awal dan tujuan, lalu tekan Cari Rute.");

        JScrollPane routeScroll = new JScrollPane(routeArea);
        routeScroll.setBorder(BorderFactory.createEmptyBorder());
        routeScroll.getViewport().setBackground(MAC_CARD_BG);
        resultCard.add(routeScroll, BorderLayout.CENTER);

        JPanel rightBody = new JPanel(new BorderLayout(0, 14));
        rightBody.setOpaque(false);
        rightBody.add(formCard, BorderLayout.NORTH);
        rightBody.add(resultCard, BorderLayout.CENTER);

        workspace.add(headerPanel, BorderLayout.NORTH);
        workspace.add(rightBody, BorderLayout.CENTER);

        // SplitPane dengan garis pemisah tipis 1px khas macOS
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, sidebar, workspace);
        splitPane.setDividerLocation(310);
        splitPane.setDividerSize(1);
        splitPane.setResizeWeight(0.30);
        splitPane.setBorder(null);
        splitPane.setBackground(MAC_BORDER);

        add(splitPane, BorderLayout.CENTER);
    }

    private RoundedPanel createMacCard(String title) {
        RoundedPanel card = new RoundedPanel(14, MAC_CARD_BG, MAC_BORDER);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        titleLabel.setForeground(MAC_TEXT_PRIMARY);
        card.add(titleLabel, BorderLayout.NORTH);
        return card;
    }

    private void registerEvents() {
        locationList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                Location selected = locationList.getSelectedValue();
                if (selected != null) {
                    detailArea.setText("ID: " + selected.getId()
                            + "\nNama: " + selected.getName()
                            + "\nTipe: " + selected.getClass().getSimpleName()
                            + "\nDeskripsi: " + selected.getDescription()
                            + "\n\n" + selected.getLocationInfo());
                    detailArea.setCaretPosition(0);
                }
            }
        });

        findButton.addActionListener(event -> findRoute());

        swapButton.addActionListener(event -> {
            int startIndex = startChoice.getSelectedIndex();
            int destIndex = destinationChoice.getSelectedIndex();
            startChoice.setSelectedIndex(destIndex);
            destinationChoice.setSelectedIndex(startIndex);
        });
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

        try {
            Optional<Route> result = finder.findShortestRoute(start.getId(), destination.getId());
            if (result.isEmpty()) {
                routeArea.setText("");
                showInputError("Rute dari " + start.getName() + " ke " + destination.getName()
                        + " tidak tersedia. Kedua lokasi tidak terhubung.");
                return;
            }

            Route route = result.get();
            if (start.getId().equals(destination.getId())) {
                routeArea.setText("Anda sudah berada di lokasi tujuan (0 m).\n\n"
                        + "1. " + start.getName() + " (" + start.getId() + ")\n\n"
                        + "Total jarak: 0 m");
                routeArea.setCaretPosition(0);
                return;
            }

            StringBuilder text = new StringBuilder("Rute terpendek ditemukan:\n\n");
            List<Location> routeLocations = route.getLocations();
            for (int i = 0; i < routeLocations.size(); i++) {
                Location loc = routeLocations.get(i);
                text.append(i + 1).append(". ").append(loc.getName())
                        .append(" (").append(loc.getId()).append(")");
                if (i < routeLocations.size() - 1) {
                    text.append('\n');
                }
            }
            text.append("\n\nTotal jarak: ").append(formatDistance(route.getTotalDistance())).append(" m");
            routeArea.setText(text.toString());
            routeArea.setCaretPosition(0);
        } catch (IllegalArgumentException e) {
            routeArea.setText("");
            showInputError(e.getMessage());
        }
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

    // === KOMPONEN CUSTOM ALA MACOS ===

    private static final class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bgColor;
        private final Color borderColor;

        private RoundedPanel(int radius, Color bgColor, Color borderColor) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bgColor);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(borderColor);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class RoundedButton extends JButton {
        private final Color normalBg;
        private final Color hoverBg;
        private boolean hovered = false;

        private RoundedButton(String text, Color normalBg, Color hoverBg, Color fg) {
            super(text);
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            setForeground(fg);
            setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));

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

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(hovered ? hoverBg : normalBg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static final class MacListCellRenderer extends JLabel implements ListCellRenderer<Location> {
        private boolean selected;

        private MacListCellRenderer() {
            setOpaque(false);
            setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Location> list, Location value,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            this.selected = isSelected;
            setText(value == null ? "" : value.toString());
            setForeground(isSelected ? Color.WHITE : MAC_TEXT_PRIMARY);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (selected) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(MAC_BLUE);
                g2.fillRoundRect(2, 2, getWidth() - 4, getHeight() - 4, 10, 10);
                g2.dispose();
            }
            super.paintComponent(g);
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
}