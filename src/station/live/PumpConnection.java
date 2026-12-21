package station.live;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import station.common.Db;
import station.price.PriceDb;

// Written by: Emre Ayberk Koçaslan
/** One pump's connection. Each pump has its own thread. */
public class PumpConnection extends Thread {
    private final CashServer server;
    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;
    private Pump pump; // null until HELLO arrives

    public PumpConnection(CashServer server, Socket socket) throws IOException {
        this.server = server;
        this.socket = socket;
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        setDaemon(true);
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                try {
                    handle(line);
                } catch (Exception e) {
                    // Broken or invalid message: log it and go on, the server must not crash.
                    System.out.println("Message ignored: " + line + " (" + e + ")");
                }
            }
        } catch (IOException e) {
            System.out.println("Connection lost: " + e.getMessage());
        }

        if (pump != null) {
            pump.disconnect();
        }
        try {
            socket.close();
        } catch (IOException e) {
            // already closed
        }
    }

    /** Sends one line to the pump. May be called from other threads. */
    public synchronized void send(String line) {
        out.println(line);
    }

    private void handle(String line) throws SQLException {
        JsonObject msg = JsonParser.parseString(line).getAsJsonObject();
        String type = msg.get("type").getAsString();

        if (type.equals("HELLO")) {
            hello(msg.get("pump").getAsInt());
            return;
        }
        if (pump == null) {
            throw new IllegalStateException("HELLO must come first");
        }

        switch (type) {
            case "PRICE_REQUEST":
                sendPrice(msg.get("fuel").getAsString());
                break;
            case "START":
                pump.start(msg.get("plate").getAsString(),
                        msg.get("fuel").getAsString(),
                        msg.get("priceKurus").getAsInt(),
                        msg.get("mode").getAsString(),
                        msg.get("target").getAsInt());
                break;
            case "PROGRESS":
                pump.progress(msg.get("ml").getAsInt(), msg.get("amountKurus").getAsInt());
                break;
            case "DONE":
                pump.done(msg.get("ml").getAsInt(), msg.get("amountKurus").getAsInt());
                break;
            case "FAULT":
                pump.fault();
                break;
            case "FIXED":
                pump.fixed();
                break;
            default:
                throw new IllegalArgumentException("Unknown message type: " + type);
        }
    }

    private void hello(int number) throws SQLException {
        if (pump != null) {
            throw new IllegalStateException("HELLO already received");
        }
        if (number < 1 || number > 6) {
            throw new IllegalArgumentException("Pump number must be 1-6");
        }
        Pump p = server.getPump(number);
        p.connect(this);
        pump = p;
    }

    private void sendPrice(String fuel) throws SQLException {
        int price = PriceDb.getPrice(fuel);
        JsonObject answer = new JsonObject();
        answer.addProperty("type", "PRICE");
        answer.addProperty("fuel", fuel);
        answer.addProperty("priceKurus", price);
        // Lets the pump cap the fill at the fuel left in the tank.
        answer.addProperty("availableMl", availableMl(fuel));
        send(answer.toString());
    }

    // Tank level = delivered minus sold, never below zero.
    private int availableMl(String fuel) throws SQLException {
        String sql = "SELECT (SELECT COALESCE(SUM(ml), 0) FROM tank_delivery WHERE fuel = ?)"
                + " - (SELECT COALESCE(SUM(ml), 0) FROM fuel_sale WHERE fuel = ?)";
        try (Connection connection = Db.connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, fuel);
            statement.setString(2, fuel);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return Math.max(0, result.getInt(1));
            }
        }
    }
}
