package ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JButton;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

import manager.LocationManager;
import model.Location;
import model.Route;
import navigation.RouteFinder;

/**
 * Displays campus locations and shortest-route controls.
 */
public class NavigationPanel extends JPanel {
    private final LocationManager locations;
    private final RouteFinder finder;
    private final DefaultListModel<Location> locationListModel = new DefaultListModel<>();
    private final JList<Location> locationList = new JList<>(locationListModel);
    private final JComboBox<LocationChoice> startChoice = new JComboBox<>();
    private final JComboBox<LocationChoice> destinationChoice = new JComboBox<>();
    private final JTextArea detailArea = new JTextArea();
    private final JTextArea routeArea = new JTextArea();

    public NavigationPanel(LocationManager locations, RouteFinder finder) {
        super(new BorderLayout(16, 16));
        this.locations = locations;
        this.finder = finder;
        setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));
        populateLocationControls();
        buildLayout();
        registerEvents();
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
        JPanel leftPanel = new JPanel(new BorderLayout(8, 8));
        leftPanel.setPreferredSize(new Dimension(275, 0));
        leftPanel.add(new JLabel("LOKASI KAMPUS"), BorderLayout.NORTH);
        locationList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        leftPanel.add(new JScrollPane(locationList), BorderLayout.CENTER);

        JPanel detailPanel = new JPanel(new BorderLayout(6, 6));
        detailPanel.setBorder(BorderFactory.createTitledBorder("Detail lokasi"));
        detailArea.setEditable(false);
        detailArea.setLineWrap(true);
        detailArea.setWrapStyleWord(true);
        detailArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        detailArea.setText("Pilih lokasi dari daftar untuk melihat detail.");
        detailPanel.add(new JScrollPane(detailArea), BorderLayout.CENTER);
        leftPanel.add(detailPanel, BorderLayout.SOUTH);

        JPanel routePanel = new JPanel(new BorderLayout(12, 12));
        routePanel.setBorder(BorderFactory.createTitledBorder("Cari rute terpendek"));
        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Lokasi awal"));
        form.add(startChoice);
        form.add(new JLabel("Lokasi tujuan"));
        form.add(destinationChoice);
        JButton findButton = new JButton("Cari Rute");
        findButton.addActionListener(event -> findRoute());
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        buttonPanel.add(findButton);
        form.add(buttonPanel);
        routePanel.add(form, BorderLayout.NORTH);

        routeArea.setEditable(false);
        routeArea.setLineWrap(true);
        routeArea.setWrapStyleWord(true);
        routeArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        routeArea.setText("Pilih lokasi awal dan tujuan, lalu tekan Cari Rute.");
        routePanel.add(new JScrollPane(routeArea), BorderLayout.CENTER);

        JLabel heading = new JLabel("Smart Campus Navigation", SwingConstants.LEFT);
        heading.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 22));
        JPanel content = new JPanel(new BorderLayout(12, 12));
        content.add(heading, BorderLayout.NORTH);
        content.add(routePanel, BorderLayout.CENTER);

        add(leftPanel, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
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

        Optional<Route> result = finder.findShortestRoute(start.getId(), destination.getId());
        if (result.isEmpty()) {
            routeArea.setText("");
            showInputError("Rute dari " + start.getName() + " ke " + destination.getName()
                    + " tidak tersedia. Kedua lokasi tidak terhubung.");
            return;
        }

        Route route = result.get();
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
