package station.pump;

import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.*;
import java.net.*;
import org.junit.jupiter.api.Test;

// Written by: Alperen Sen
// Close the cashier program before running this test: both use port 5000.
class PumpAppTest {

    @Test
    void pumpSendsMessagesInOrder() throws Exception {
        // What the user would type: plate, diesel (2), liters (1), 1 liter.
        System.setIn(new ByteArrayInputStream("34ABC123\n2\n1\n1\n".getBytes()));

        // The test plays the cashier.
        ServerSocket server = new ServerSocket(5000);

        // Run pump 1 in the background.
        Thread pump = new Thread(() -> {
            try {
                PumpApp.main(new String[] {"1"});
            } catch (InterruptedException e) {
                // Nothing to do when the test ends.
            }
        });
        pump.setDaemon(true); // do not keep the test running
        pump.start();

        // Accept the pump and prepare reading and writing.
        Socket socket = server.accept();
        BufferedReader fromPump = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        DataOutputStream toPump = new DataOutputStream(socket.getOutputStream());

        // 1. The pump says hello, the cashier unlocks it.
        assertTrue(fromPump.readLine().contains("HELLO"));
        toPump.writeBytes("{\"type\":\"UNLOCK\"}\n");

        // 2. The pump asks the price, the cashier answers.
        assertTrue(fromPump.readLine().contains("PRICE_REQUEST"));
        toPump.writeBytes("{\"type\":\"PRICE\",\"priceKurus\":4600,\"availableMl\":100000}\n");

        // 3. Filling starts.
        assertTrue(fromPump.readLine().contains("START"));
        // 1 liter is filled in two steps of half a liter.
        assertTrue(fromPump.readLine().contains("PROGRESS"));
        assertTrue(fromPump.readLine().contains("PROGRESS"));
        // 4. Filling ends.
        assertTrue(fromPump.readLine().contains("DONE"));

        server.close();
    }
}
