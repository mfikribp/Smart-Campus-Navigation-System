package ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.List;

import javax.swing.JFrame;

import manager.LocationManager;
import navigation.RouteFinder;

/**
 * Main application window.
 */
public class MainFrame extends JFrame {

    public MainFrame(LocationManager locations, RouteFinder finder, List<String> startupMessages) {
        super("Smart Campus Navigation");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(960, 680));
        setSize(1280, 820);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        NavigationPanel navigationPanel = new NavigationPanel(locations, finder);
        add(navigationPanel, BorderLayout.CENTER);
    }
}
