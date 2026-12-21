package station.app;

import java.awt.BorderLayout;
import java.sql.SQLException;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import station.common.Db;
import station.live.LiveView;
import station.plate.PlateView;
import station.price.PriceView;
import station.report.ReportView;
import station.shop.ShopView;
import station.tank.TankView;
import station.tank.TankWarningBar;

// Written by: Alperen Sen
public class CashierApp {
    public static void main(String[] args) throws SQLException {
        Db.init();
        SwingUtilities.invokeLater(CashierApp::showWindow);
    }

    private static void showWindow() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Pumps", new LiveView());
        tabs.addTab("Prices", new PriceView());
        tabs.addTab("Shop", new ShopView());
        tabs.addTab("Plate", new PlateView());
        tabs.addTab("Tanks", new TankView().getPanel());
        tabs.addTab("Report", new ReportView().getPanel());
        tabs.addTab("Help", new HelpView().getPanel());

        JFrame frame = new JFrame("Fuel Station");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(new TankWarningBar().getPanel(), BorderLayout.NORTH);
        frame.add(tabs, BorderLayout.CENTER);
        frame.setSize(1000, 650);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
