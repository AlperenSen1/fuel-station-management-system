package station.live;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * Pompalar sekmesi: 6 pompanın canlı durumu.
 * Kasa sunucusunu da burası başlatır, böylece MainApp değişmez.
 */
public class LiveView extends JPanel {
    private CashServer server;
    private final PumpRow[] rows = new PumpRow[7]; // 1..6 kullanılır

    public LiveView() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        try {
            server = new CashServer(CashServer.PORT);
        } catch (IOException e) {
            JLabel error = new JLabel("Kasa sunucusu başlatılamadı. Port " + CashServer.PORT
                    + " başka bir program tarafından kullanılıyor olabilir. (" + e.getMessage() + ")");
            error.setForeground(Color.RED);
            add(error, BorderLayout.NORTH);
            return;
        }
        server.start();

        JPanel table = new JPanel(new GridLayout(7, 1, 0, 6));
        table.add(PumpRow.createHeader());
        for (int i = 1; i <= 6; i++) {
            rows[i] = new PumpRow(i);
            table.add(rows[i]);
        }
        add(table, BorderLayout.NORTH);
        refresh();

        // Swing Timer, Swing thread'inde çalışır; ekranı buradan güncellemek güvenli.
        // Pompalar her 200 ms'de PROGRESS yolladığı için ekran da 200 ms'de bir yenilenir.
        Timer timer = new Timer(200, e -> refresh());
        timer.start();
    }

    private void refresh() {
        for (int i = 1; i <= 6; i++) {
            rows[i].refresh(server.getPump(i));
        }
    }
}
