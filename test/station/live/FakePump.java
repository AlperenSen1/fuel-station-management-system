package station.live;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

// Written by: Emre Ayberk Koçaslan
/** Fake pump for tests: sends JSON lines to the cashier and reads the replies. */
class FakePump {
    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;

    FakePump(int port) throws IOException {
        socket = new Socket("localhost", port);
        socket.setSoTimeout(2000); // do not wait forever without a reply
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
    }

    void send(String line) {
        out.println(line);
    }

    String read() throws IOException {
        return in.readLine();
    }

    void close() throws IOException {
        socket.close();
    }
}
