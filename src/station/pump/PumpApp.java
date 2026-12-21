package station.pump;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;

// Written by: Alperen Sen
public class PumpApp {
    private static final String CASHIER_HOST = "localhost";
    private static final int CASHIER_PORT = 5000;
    private static final int RETRY_WAIT_MILLIS = 2000;
    private static final int STEP_WAIT_MILLIS = 200;

    private final int pumpNumber;
    // System.in gives bytes, InputStreamReader makes characters, BufferedReader buffers whole lines.
    private final BufferedReader keyboard = new BufferedReader(new InputStreamReader(System.in));
    private BufferedReader fromCashier;
    // DataOutputStream writes bytes to the socket.
    private DataOutputStream toCashier;

    private PumpApp(int pumpNumber) {
        this.pumpNumber = pumpNumber;
    }

    public static void main(String[] args) throws InterruptedException {
        if (args.length != 1 || !args[0].matches("[1-6]")) {
            System.out.println("Give the pump number (1-6) as the program argument.");
            return;
        }
        int pumpNumber = Integer.parseInt(args[0]);
        PumpApp pump = new PumpApp(pumpNumber);
        pump.connectToCashier();
    }

    private void connectToCashier() throws InterruptedException {
        while (true) {
            try (Socket socket = new Socket(CASHIER_HOST, CASHIER_PORT)) {
                toCashier = new DataOutputStream(socket.getOutputStream());
                fromCashier = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                sendToCashier(newMessage("HELLO"));
                System.out.println("Pump " + pumpNumber + " connected, waiting for the cashier...");
                waitForCashierMessage("UNLOCK");
                while (true) {
                    sellFuel();
                }
            } catch (IOException e) {
                System.out.println("No connection to the cashier, retrying...");
            }
            Thread.sleep(RETRY_WAIT_MILLIS);
        }
    }

    private void sellFuel() throws IOException, InterruptedException {
        System.out.println("Pump " + pumpNumber + " ready.");
        // Ask the plate until it has only letters and digits.
        String plate = "";
        while (!plate.matches("[A-Z0-9]+")) {
            System.out.print("Plate: ");
            plate = keyboard.readLine().replace(" ", "").toUpperCase();
        }

        // Ask the fuel type: 1, 2 or 3.
        String fuelChoice = "";
        while (!fuelChoice.matches("[1-3]")) {
            System.out.print("Fuel (1-Gasoline 2-Diesel 3-LPG): ");
            fuelChoice = keyboard.readLine();
        }
        String[] fuels = {"GASOLINE95", "DIESEL", "LPG"};
        String fuel = fuels[Integer.parseInt(fuelChoice) - 1];

        // Ask whether the order is in liters or in TL.
        String orderChoice = "";
        while (!orderChoice.matches("[1-2]")) {
            System.out.print("Order by (1-Liters 2-TL): ");
            orderChoice = keyboard.readLine();
        }
        boolean isOrderedByMoney = orderChoice.equals("2");

        // Ask how much: a whole number.
        String amount = "";
        while (!amount.matches("[1-9][0-9]{0,3}")) {
            System.out.print(isOrderedByMoney ? "TL: " : "Liters: ");
            amount = keyboard.readLine();
        }
        // Money is kept in kurus, fuel in milliliters.
        int requestedValue = Integer.parseInt(amount) * (isOrderedByMoney ? 100 : 1000);

        // Ask the cashier for the price and the fuel left.
        // JsonObject is a message made of name-value pairs; addProperty adds one pair.
        JsonObject priceRequest = newMessage("PRICE_REQUEST");
        priceRequest.addProperty("fuel", fuel);
        sendToCashier(priceRequest);

        JsonObject priceReply = waitForCashierMessage("PRICE");
        int pricePerLiter = priceReply.get("priceKurus").getAsInt();
        int available = priceReply.get("availableMl").getAsInt();

        // Stop if the tank does not have enough fuel.
        FillCalculator fill = new FillCalculator(pricePerLiter, isOrderedByMoney, requestedValue);
        if (fill.targetMilliliters() > available) {
            System.out.println("Not enough fuel in the tank.");
            return;
        }

        // Tell the cashier that filling starts.
        JsonObject start = newMessage("START");
        start.addProperty("plate", plate);
        start.addProperty("fuel", fuel);
        start.addProperty("priceKurus", pricePerLiter);
        start.addProperty("mode", isOrderedByMoney ? "AMOUNT" : "LITERS");
        start.addProperty("target", requestedValue);
        sendToCashier(start);

        // Fill step by step.
        while (!fill.isFinished()) {
            Thread.sleep(STEP_WAIT_MILLIS); // wait 0.2 seconds
            fill.pumpOneStep();
            sendFillState("PROGRESS", fill); // tell the cashier
            System.out.println(fill.pumpedMilliliters() / 1000.0 + " L"); // show the liters
        }

        // Finish and wait for the payment.
        sendFillState("DONE", fill);
        System.out.println("Waiting for payment...");
        waitForCashierMessage("UNLOCK");
    }

    // Sends the liters and cost so far (PROGRESS or DONE).
    private void sendFillState(String type, FillCalculator fill) throws IOException {
        JsonObject message = newMessage(type);
        message.addProperty("ml", fill.pumpedMilliliters());
        message.addProperty("amountKurus", fill.costInKurus());
        sendToCashier(message);
    }

    // type is the kind of message: HELLO, PRICE_REQUEST, START, PROGRESS or DONE.
    private JsonObject newMessage(String type) {
        JsonObject message = new JsonObject();
        message.addProperty("type", type);
        message.addProperty("pump", pumpNumber);
        return message;
    }

    // Sends one message as a single line.
    private void sendToCashier(JsonObject message) throws IOException {
        toCashier.writeBytes(message.toString() + '\n');
    }

    // Waits for one line from the cashier.
    private JsonObject waitForCashierMessage(String type) throws IOException {
        String line = fromCashier.readLine();
        if (line == null) {
            throw new IOException("Connection lost");
        }
        return JsonParser.parseString(line).getAsJsonObject();
    }
}
