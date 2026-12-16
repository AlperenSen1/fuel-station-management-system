package station.live;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;

/** Canlı ekranda bir pompanın satırı. */
public class PumpRow extends JPanel {
    private static final String[] TITLES = {"Pompa", "Durum", "Plaka", "Yakıt", "Litre", "Tutar", "İlerleme"};

    private final JLabel nameLabel = new JLabel();
    private final JLabel statusLabel = new JLabel();
    private final JLabel plateLabel = new JLabel();
    private final JLabel fuelLabel = new JLabel();
    private final JLabel litersLabel = new JLabel();
    private final JLabel amountLabel = new JLabel();
    private final JProgressBar bar = new JProgressBar(0, 100);

    public PumpRow(int number) {
        setLayout(new GridLayout(1, TITLES.length, 8, 0));

        nameLabel.setText("Pompa " + number);
        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD));
        statusLabel.setOpaque(true); // arka plan rengi görünsün
        statusLabel.setHorizontalAlignment(JLabel.CENTER);
        bar.setStringPainted(true);  // çubuğun üstünde yüzde yazsın

        add(nameLabel);
        add(statusLabel);
        add(plateLabel);
        add(fuelLabel);
        add(litersLabel);
        add(amountLabel);
        add(bar);
    }

    /** Sütun başlıklarının satırı. */
    public static JPanel createHeader() {
        JPanel header = new JPanel(new GridLayout(1, TITLES.length, 8, 0));
        for (String title : TITLES) {
            JLabel label = new JLabel(title);
            label.setFont(label.getFont().deriveFont(Font.BOLD));
            header.add(label);
        }
        return header;
    }

    /** Pompanın güncel bilgilerini satıra yazar. Sadece Swing thread'inden çağrılır. */
    public void refresh(Pump pump) {
        PumpStatus status;
        String plate;
        String fuel;
        String mode;
        int target;
        int ml;
        int amountKurus;
        // Pompa thread'i araya girip değeri değiştirmesin diye hepsini tek seferde oku.
        synchronized (pump) {
            status = pump.getStatus();
            plate = pump.getPlate();
            fuel = pump.getFuel();
            mode = pump.getMode();
            target = pump.getTarget();
            ml = pump.getMl();
            amountKurus = pump.getAmountKurus();
        }

        statusLabel.setText(statusText(status));
        statusLabel.setBackground(statusColor(status));
        if (status == PumpStatus.FAULT) {
            statusLabel.setForeground(Color.WHITE);
        } else {
            statusLabel.setForeground(Color.BLACK);
        }

        boolean hasSale = status == PumpStatus.FILLING || status == PumpStatus.WAITING_PAYMENT;
        if (hasSale && !plate.isEmpty()) {
            plateLabel.setText(plate);
            fuelLabel.setText(fuelName(fuel));
            litersLabel.setText(String.format("%.2f L", ml / 1000.0));
            amountLabel.setText(String.format("%.2f TL", amountKurus / 100.0));
        } else {
            plateLabel.setText("-");
            fuelLabel.setText("-");
            litersLabel.setText("-");
            amountLabel.setText("-");
        }

        int percent = percent(mode, target, ml, amountKurus);
        if (status == PumpStatus.FILLING && percent >= 0) {
            bar.setValue(percent);
            bar.setVisible(true);
        } else {
            bar.setVisible(false); // full modda ve dolum yokken çubuk yok
        }
    }

    /** Hedefli dolumda yüzde (0-100). Full modda veya hedef yoksa -1. */
    public static int percent(String mode, int target, int ml, int amountKurus) {
        if (target <= 0) {
            return -1;
        }
        int done;
        if (mode.equals("LITERS")) {
            done = ml;
        } else if (mode.equals("AMOUNT")) {
            done = amountKurus;
        } else {
            return -1;
        }
        int result = done * 100 / target;
        if (result > 100) {
            result = 100;
        }
        return result;
    }

    public static String statusText(PumpStatus status) {
        switch (status) {
            case IDLE:
                return "Boşta";
            case FILLING:
                return "Dolum yapıyor";
            case WAITING_PAYMENT:
                return "Ödeme bekliyor";
            case FAULT:
                return "Arızalı";
            default:
                return "Çevrimdışı";
        }
    }

    private static Color statusColor(PumpStatus status) {
        switch (status) {
            case IDLE:
                return new Color(200, 230, 200);  // açık yeşil
            case FILLING:
                return new Color(190, 215, 245);  // açık mavi
            case WAITING_PAYMENT:
                return new Color(255, 225, 150);  // sarı
            case FAULT:
                return new Color(200, 40, 40);    // kırmızı
            default:
                return new Color(220, 220, 220);  // gri
        }
    }

    private static String fuelName(String fuel) {
        switch (fuel) {
            case "GASOLINE95":
                return "Benzin 95";
            case "DIESEL":
                return "Motorin";
            case "LPG":
                return "LPG";
            default:
                return fuel;
        }
    }
}
