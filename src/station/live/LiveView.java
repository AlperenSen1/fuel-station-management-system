package station.live;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.io.IOException;
import java.sql.SQLException;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Pompalar sekmesi: 6 pompanın canlı durumu ve ödeme butonları.
 * Kasa sunucusunu da burası başlatır, böylece CashierApp değişmez.
 */
public class LiveView extends JPanel {
    private CashServer server;
    private final PumpRow[] rows = new PumpRow[7]; // 1..6 kullanılır
    private final JLabel messageLabel = new JLabel(" ");

    public LiveView() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        try {
            server = new CashServer(CashServer.PORT);
        } catch (IOException e) {
            showError("Kasa sunucusu başlatılamadı. Port " + CashServer.PORT
                    + " başka bir program tarafından kullanılıyor olabilir. (" + e.getMessage() + ")");
            return;
        } catch (SQLException e) {
            showError("Kasa sunucusu başlatılamadı: veritabanı okunamadı. (" + e.getMessage() + ")");
            return;
        }
        server.start();

        JPanel table = new JPanel(new GridLayout(7, 1, 0, 6));
        table.add(PumpRow.createHeader());
        for (int i = 1; i <= 6; i++) {
            rows[i] = new PumpRow(server.getPump(i), messageLabel);
            table.add(rows[i]);
        }
        // Mesaj, pencerenin en altında değil tablonun hemen altında görünsün.
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.add(table, BorderLayout.NORTH);
        top.add(messageLabel, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        refresh();

        // Swing Timer, Swing thread'inde çalışır; ekranı buradan güncellemek güvenli.
        // Pompalar her 200 ms'de PROGRESS yolladığı için ekran da 200 ms'de bir yenilenir.
        Timer timer = new Timer(200, e -> refresh());
        timer.start();
    }

    private void refresh() {
        for (int i = 1; i <= 6; i++) {
            rows[i].refresh();
        }
    }

    private void showError(String text) {
        JLabel error = new JLabel(text);
        error.setForeground(Color.RED);
        add(error, BorderLayout.NORTH);
    }
}
