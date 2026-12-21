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

// Written by: Emre Ayberk Koçaslan
/**
 * Pumps tab: live state of the 6 pumps and the payment buttons.
 * Also starts the cashier server, so CashierApp stays unchanged.
 */
public class LiveView extends JPanel {
    private CashServer server;
    private final PumpRow[] rows = new PumpRow[7]; // 1..6 are used
    private final JLabel messageLabel = new JLabel(" ");

    public LiveView() {
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        try {
            server = new CashServer(CashServer.PORT);
        } catch (IOException e) {
            showError("Could not start the cashier server. Port " + CashServer.PORT
                    + " may be used by another program. (" + e.getMessage() + ")");
            return;
        } catch (SQLException e) {
            showError("Could not start the cashier server: the database cannot be read. (" + e.getMessage() + ")");
            return;
        }
        server.start();

        JPanel table = new JPanel(new GridLayout(7, 1, 0, 6));
        table.add(PumpRow.createHeader());
        for (int i = 1; i <= 6; i++) {
            rows[i] = new PumpRow(server.getPump(i), messageLabel);
            table.add(rows[i]);
        }
        // Show the message right below the table, not at the bottom of the window.
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.add(table, BorderLayout.NORTH);
        top.add(messageLabel, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        refresh();

        // The Swing Timer runs on the Swing thread, so updating the screen here is safe.
        // Pumps send PROGRESS every 200 ms, so the screen refreshes at the same rate.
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
