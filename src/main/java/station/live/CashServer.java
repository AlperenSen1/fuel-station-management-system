package station.live;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.SQLException;

/** Kasa sunucusu: pompaların bağlantılarını arka planda kabul eder. */
public class CashServer extends Thread {
    public static final int PORT = 5000;

    private final ServerSocket serverSocket;
    private final Pump[] pumps = new Pump[7]; // 1..6 kullanılır, 0 boş

    public CashServer(int port) throws IOException, SQLException {
        for (int i = 1; i <= 6; i++) {
            pumps[i] = new Pump(i);
            // Program yeniden açıldıysa ödenmemiş satışlar ekrana geri gelsin.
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
                new PumpConnection(this, socket).start(); // her pompaya ayrı thread
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    System.out.println("Bağlantı kabul edilemedi: " + e.getMessage());
                }
            }
        }
    }

    /** Sunucuyu kapatır (testlerde kullanılır). */
    public void close() throws IOException {
        serverSocket.close();
    }

    /** Sunucunun dinlediği port. */
    public int getPort() {
        return serverSocket.getLocalPort();
    }

    /** 1-6 arası pompa. */
    public Pump getPump(int number) {
        return pumps[number];
    }
}
