package ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.BorderFactory;

import manager.LocationManager;
import navigation.RouteFinder;

/**
 * Main application window.
 */
public class MainFrame extends JFrame {
    public MainFrame(LocationManager locations, RouteFinder finder, List<String> startupMessages) {
        super("Smart Campus Navigation");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(800, 600));
        setSize(1000, 680);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        add(new NavigationPanel(locations, finder), BorderLayout.CENTER);

        String statusText = startupMessages.isEmpty()
                ? "Data kampus siap digunakan."
                : String.join(" ", startupMessages);
        JLabel statusBar = new JLabel(statusText);
        statusBar.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        JPanel footer = new JPanel(new BorderLayout());
        footer.add(statusBar, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
    }
}
