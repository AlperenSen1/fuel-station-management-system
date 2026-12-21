// Written by: Alperen Sen
package station.pump;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.*;
import java.net.*;
import org.junit.jupiter.api.Test;

// Close the cashier program first: both use port 5000.
class PumpAppTest {

    @Test
    void pumpSaysHelloThenAsksPrice() throws Exception {
        // The answers typed by the user: plate, diesel, liters, 1 liter.
        System.setIn(new ByteArrayInputStream("34ABC123\n2\n1\n1\n".getBytes()));

        // The test is the cashier, like TCPServer in the course.
        ServerSocket server = new ServerSocket(5000);

        // Start pump 1 in a second thread, so the test can go on.
        new Thread(() -> {
            try {
                PumpApp.main(new String[] {"1"});
            } catch (InterruptedException e) {
            }
        }).start();

        Socket socket = server.accept();
        BufferedReader fromPump = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        DataOutputStream toPump = new DataOutputStream(socket.getOutputStream());

        // 1. The pump says hello.
        assertTrue(fromPump.readLine().contains("HELLO"));
        toPump.writeBytes("{\"type\":\"UNLOCK\"}\n");

        // 2. Then it asks the price.
        assertTrue(fromPump.readLine().contains("PRICE_REQUEST"));

        server.close();
    }
}
