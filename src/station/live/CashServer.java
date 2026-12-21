package station.live;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;

// Written by: Emre Ayberk Koçaslan
/** Cashier server: accepts pump connections in the background. */
public class CashServer extends Thread {
    public static final int PORT = 5000;

    private final ServerSocket serverSocket;
    private final Pump[] pumps = new Pump[7]; // 1..6 are used, 0 is empty

    public CashServer(int port) throws IOException, SQLException {
        for (int i = 1; i <= 6; i++) {
            pumps[i] = new Pump(i);
            // Bring unpaid sales back to the screen after a restart.
            pumps[i].loadUnpaidSale();
        }
        serverSocket = new ServerSocket(port);
        setDaemon(true);
    }

    @Override
    public void run() {
        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();
                new PumpConnection(this, socket).start(); // one thread per pump
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    System.out.println("Could not accept the connection: " + e.getMessage());
                }
            }
        }
    }

    /** Closes the server (used in tests). */
    public void close() throws IOException {
        serverSocket.close();
    }

    /** The port the server listens on. */
    public int getPort() {
        return serverSocket.getLocalPort();
    }

    /** Pump 1-6. */
    public Pump getPump(int number) {
        return pumps[number];
    }
}
