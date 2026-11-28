package ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;

import manager.LocationManager;
import navigation.RouteFinder;

/**
 * Main application window.
 */
public class MainFrame extends JFrame {
    private final JPanel footer;
    private final JLabel statusBar;

    public MainFrame(LocationManager locations, RouteFinder finder, List<String> startupMessages) {
        super("Smart Campus Navigation");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(840, 620));
        setSize(1060, 720);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        NavigationPanel navigationPanel = new NavigationPanel(locations, finder);
        add(navigationPanel, BorderLayout.CENTER);

        String statusText = startupMessages.isEmpty()
                ? "Status: " + locations.getAllLocations().size() + " lokasi dimuat · Data kampus siap digunakan."
                : String.join(" ", startupMessages);

        statusBar = new JLabel(statusText);
        statusBar.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        statusBar.setBorder(BorderFactory.createEmptyBorder(9, 20, 9, 20));

        footer = new JPanel(new BorderLayout());
        footer.add(statusBar, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);

        applyTheme(navigationPanel.isDarkTheme());
        navigationPanel.addPropertyChangeListener("darkTheme",
                event -> applyTheme(Boolean.TRUE.equals(event.getNewValue())));
    }

    private void applyTheme(boolean dark) {
        Color appBg = dark ? new Color(0x0D, 0x13, 0x19) : new Color(0xED, 0xF1, 0xF7);
        Color barBg = dark ? new Color(0x11, 0x18, 0x20) : new Color(0xF3, 0xF6, 0xFA);
        Color border = dark ? new Color(255, 255, 255, 20) : new Color(15, 23, 42, 16);
        Color mutedText = dark ? new Color(0x8B, 0x95, 0xA5) : new Color(0x64, 0x74, 0x8B);

        getContentPane().setBackground(appBg);
        footer.setBackground(barBg);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, border));
        statusBar.setForeground(mutedText);
    }
}
