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

public class CashierApp {
    public static void main(String[] args) throws SQLException {
        Db.init();
        SwingUtilities.invokeLater(CashierApp::showWindow);
    }

    private static void showWindow() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Pompalar", new LiveView());
        tabs.addTab("Fiyatlar", new PriceView());
        tabs.addTab("Market", new ShopView());
        tabs.addTab("Plaka", new PlateView());
        tabs.addTab("Tanklar", new TankView().getPanel());
        tabs.addTab("Rapor", new ReportView().getPanel());

        JFrame frame = new JFrame("Akaryakıt İstasyonu");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(new TankWarningBar().getPanel(), BorderLayout.NORTH);
        frame.add(tabs, BorderLayout.CENTER);
        frame.setSize(1000, 650);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }
}
