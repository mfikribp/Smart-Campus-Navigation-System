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
    private static final Color FOOTER_BG = new Color(242, 242, 247);
    private static final Color BORDER_COLOR = new Color(229, 229, 234);
    private static final Color STATUS_TEXT = new Color(110, 110, 115);

    public MainFrame(LocationManager locations, RouteFinder finder, List<String> startupMessages) {
        super("Smart Campus Navigation");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(800, 600));
        setSize(1020, 680);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        NavigationPanel navigationPanel = new NavigationPanel(locations, finder);
        add(navigationPanel, BorderLayout.CENTER);
        getRootPane().setDefaultButton(navigationPanel.getDefaultButton());

        String statusText = (startupMessages == null || startupMessages.isEmpty())
                ? locations.getAllLocations().size() + " lokasi dimuat  •  Data kampus siap digunakan"
                : String.join(" ", startupMessages);

        JLabel statusBar = new JLabel(statusText);
        statusBar.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 12));
        statusBar.setForeground(STATUS_TEXT);
        statusBar.setBorder(BorderFactory.createEmptyBorder(7, 16, 7, 16));

        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(FOOTER_BG);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR));
        footer.add(statusBar, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }
}