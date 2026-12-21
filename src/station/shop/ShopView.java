package station.shop;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

// Written by: Melih Kabukçu
/** Shop tab: products on the left (add, edit, stock), basket, discount and payment on the right. */
public class ShopView extends JPanel {
    private static final Color LOW_STOCK_ROW = new Color(0xFF, 0xD6, 0xD6);
    private static final Color WARNING_TEXT = new Color(0xB0, 0x00, 0x20);

    private final ProductTableModel products = new ProductTableModel();
    private final JTable productTable = new JTable(products);
    private final JLabel lowStockLabel = new JLabel(" ");
    private final JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 9999, 1));

    private final Cart cart = new Cart();
    private final CartTableModel cartLines = new CartTableModel();
    private final JTable cartTable = new JTable(cartLines);
    private final JTextField plateField = new JTextField(10);
    private final JLabel totalLabel = new JLabel();
    private final JLabel balanceLabel = new JLabel();
    private final JLabel discountLabel = new JLabel();
    private final JLabel toPayLabel = new JLabel();
    private final JButton cashButton = new JButton("Cash");
    private final JButton cardButton = new JButton("Card");
    private final JButton discountOnlyButton = new JButton("Complete with Discount");
    /** The discount last shown to the cashier; the sale is confirmed with it. */
    private long shownDiscount;

    public ShopView() {
        super(new BorderLayout());
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, productPanel(), cartPanel());
        split.setResizeWeight(0.55);
        add(split, BorderLayout.CENTER);
        reloadProducts();
        refreshCart();
        // The balance can change with pump payments; keep the shown discount fresh.
        new Timer(2000, e -> {
            if (!plateField.getText().isBlank()) {
                updateSummary();
            }
        }).start();
    }

    // ---------------------------------------------------------------- products

    private JPanel productPanel() {
        productTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        productTable.getTableHeader().setReorderingAllowed(false);
        productTable.setDefaultRenderer(Object.class, new ProductRenderer());
        productTable.getColumnModel().getColumn(0).setPreferredWidth(220);
        productTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && productTable.getSelectedRow() >= 0) {
                    addToCart();
                }
            }
        });

        lowStockLabel.setForeground(WARNING_TEXT);
        lowStockLabel.setFont(lowStockLabel.getFont().deriveFont(Font.BOLD));

        JPanel productButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        productButtons.add(button("New Product", e -> editProduct(null)));
        productButtons.add(button("Edit", e -> editSelectedProduct()));
        productButtons.add(button("Add Stock", e -> stockEntry()));
        productButtons.add(button("Refresh", e -> reloadProducts()));

        JPanel addRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        addRow.add(new JLabel("Quantity:"));
        addRow.add(qtySpinner);
        addRow.add(button("Add to Basket", e -> addToCart()));

        JPanel south = new JPanel();
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.add(productButtons);
        south.add(addRow);

        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Products"));
        panel.add(lowStockLabel, BorderLayout.NORTH);
        panel.add(new JScrollPane(productTable), BorderLayout.CENTER);
        panel.add(south, BorderLayout.SOUTH);
        return panel;
    }

    private void reloadProducts() {
        Product selected = selectedProduct();
        try {
            products.setRows(ProductStore.all());
        } catch (SQLException e) {
            dbError(e);
            return;
        }
        if (selected != null) {
            selectProduct(selected.id());
        }

        List<String> low = new ArrayList<>();
        for (Product p : products.rows) {
            if (p.belowMin()) {
                low.add(p.name() + " (stock " + p.stock() + ", min " + p.minStock() + ")");
            }
        }
        String warning = low.isEmpty() ? " " : "Below minimum: " + String.join(", ", low);
        lowStockLabel.setText(warning);
        lowStockLabel.setToolTipText(low.isEmpty() ? null : warning);
    }

    private void editSelectedProduct() {
        Product p = requireSelectedProduct();
        if (p != null) {
            editProduct(p);
        }
    }

    /** A null product means a new one. On bad input the form reopens with the typed values. */
    private void editProduct(Product existing) {
        JTextField name = new JTextField(existing == null ? "" : existing.name(), 20);
        JTextField price = new JTextField(existing == null ? "" : Money.plain(existing.priceKurus()), 8);
        JTextField minStock = new JTextField(existing == null ? "0" : String.valueOf(existing.minStock()), 5);
        JPanel form = new JPanel(new GridBagLayout());
        addRow(form, 0, "Product name:", name);
        addRow(form, 1, "Price (TL):", price);
        addRow(form, 2, "Minimum stock:", minStock);
        String title = existing == null ? "New Product" : "Edit Product";

        while (JOptionPane.showConfirmDialog(this, form, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                long priceKurus = Money.parse(price.getText());
                int min = parseCount(minStock.getText(), "Minimum stock");
                long id;
                if (existing == null) {
                    id = ProductStore.add(name.getText(), priceKurus, min);
                } else {
                    id = existing.id();
                    ProductStore.update(id, name.getText(), priceKurus, min);
                }
                reloadProducts();
                selectProduct(id);
                return;
            } catch (IllegalArgumentException e) {
                error(e.getMessage());
            } catch (SQLException e) {
                dbError(e);
                return;
            }
        }
    }

    private void stockEntry() {
        Product p = requireSelectedProduct();
        if (p == null) {
            return;
        }
        String text = JOptionPane.showInputDialog(this,
                p.name() + " - quantity received (now " + p.stock() + "):",
                "Add Stock", JOptionPane.QUESTION_MESSAGE);
        if (text == null) {
            return;
        }
        try {
            ProductStore.addStock(p.id(), parseCount(text, "Quantity"));
            reloadProducts();
        } catch (IllegalArgumentException e) {
            error(e.getMessage());
        } catch (SQLException e) {
            dbError(e);
        }
    }

    private Product selectedProduct() {
        int row = productTable.getSelectedRow();
        return row < 0 ? null : products.rows.get(productTable.convertRowIndexToModel(row));
    }

    private Product requireSelectedProduct() {
        Product p = selectedProduct();
        if (p == null) {
            JOptionPane.showMessageDialog(this, "Select a product from the list first.");
        }
        return p;
    }

    private void selectProduct(long id) {
        for (int i = 0; i < products.rows.size(); i++) {
            if (products.rows.get(i).id() == id) {
                int row = productTable.convertRowIndexToView(i);
                productTable.setRowSelectionInterval(row, row);
                productTable.scrollRectToVisible(productTable.getCellRect(row, 0, true));
                return;
            }
        }
    }

    // ---------------------------------------------------------------- basket

    private JPanel cartPanel() {
        cartTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cartTable.getTableHeader().setReorderingAllowed(false);
        cartTable.setDefaultRenderer(Object.class, new AlignedRenderer());
        cartTable.getColumnModel().getColumn(0).setPreferredWidth(200);

        JPanel cartButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        cartButtons.add(button("Remove", e -> removeFromCart()));
        cartButtons.add(button("Empty Basket", e -> {
            cart.clear();
            refreshCart();
        }));

        plateField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateSummary();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateSummary();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateSummary();
            }
        });
        toPayLabel.setFont(toPayLabel.getFont().deriveFont(Font.BOLD, toPayLabel.getFont().getSize2D() + 4));

        JPanel summary = new JPanel(new GridBagLayout());
        addRow(summary, 0, "Total:", totalLabel);
        addRow(summary, 1, "Plate (optional):", plateField);
        addRow(summary, 2, "Discount balance:", balanceLabel);
        addRow(summary, 3, "Discount:", discountLabel);
        addRow(summary, 4, "To pay:", toPayLabel);

        cashButton.addActionListener(e -> checkout(Payment.CASH));
        cardButton.addActionListener(e -> checkout(Payment.CARD));
        discountOnlyButton.addActionListener(e -> checkout(null));
        JPanel payButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        payButtons.add(new JLabel("Complete sale:"));
        payButtons.add(cashButton);
        payButtons.add(cardButton);
        payButtons.add(discountOnlyButton);

        JPanel south = new JPanel();
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.add(cartButtons);
        south.add(summary);
        south.add(payButtons);

        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Basket"));
        panel.add(new JScrollPane(cartTable), BorderLayout.CENTER);
        panel.add(south, BorderLayout.SOUTH);
        return panel;
    }

    private void addToCart() {
        Product p = requireSelectedProduct();
        if (p == null) {
            return;
        }
        try {
            cart.add(p, (Integer) qtySpinner.getValue());
            qtySpinner.setValue(1);
            refreshCart();
        } catch (IllegalArgumentException e) {
            error(e.getMessage());
        }
    }

    private void removeFromCart() {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a basket line first.");
            return;
        }
        cart.remove(cartLines.rows.get(cartTable.convertRowIndexToModel(row)).product().id());
        refreshCart();
    }

    private void refreshCart() {
        cartLines.setRows(cart.lines());
        updateSummary();
    }

    /** Shows the total and the plate's discount, and enables the right payment button. */
    private void updateSummary() {
        long total = cart.totalKurus();
        long balance = 0;
        boolean plateOk = true;
        try {
            String plate = Plates.normalize(plateField.getText());
            if (plate == null) {
                balanceLabel.setText("no plate entered");
            } else {
                balance = Discount.of(plate).balanceKurus();
                balanceLabel.setText(Money.format(balance) + "  (" + plate + ")");
            }
        } catch (IllegalArgumentException e) {
            plateOk = false;
            balanceLabel.setText("invalid plate");
        } catch (SQLException e) {
            plateOk = false;
            balanceLabel.setText("could not read: " + e.getMessage());
        }
        long discount = Math.min(balance, total);
        shownDiscount = discount;
        totalLabel.setText(Money.format(total));
        discountLabel.setText(Money.format(discount));
        toPayLabel.setText(Money.format(total - discount));

        boolean ready = !cart.isEmpty() && plateOk;
        cashButton.setEnabled(ready && discount < total);
        cardButton.setEnabled(ready && discount < total);
        discountOnlyButton.setEnabled(ready && discount == total);
    }

    private void checkout(Payment payment) {
        List<Long> soldIds = new ArrayList<>();
        for (Cart.Line line : cart.lines()) {
            soldIds.add(line.product().id());
        }
        Checkout.Receipt receipt;
        try {
            receipt = Checkout.complete(cart, plateField.getText(), payment, shownDiscount);
        } catch (IllegalArgumentException e) {
            error(e.getMessage());
            reloadProducts();
            updateSummary();
            return;
        } catch (SQLException e) {
            dbError(e);
            return;
        }
        cart.clear();
        plateField.setText("");
        reloadProducts();
        refreshCart();
        JOptionPane.showMessageDialog(this, receiptText(receipt, soldIds), "Sale Completed",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private String receiptText(Checkout.Receipt r, List<Long> soldIds) {
        StringBuilder text = new StringBuilder();
        text.append("Sale no: ").append(r.saleId()).append('\n');
        text.append("Total: ").append(Money.format(r.totalKurus())).append('\n');
        if (r.plate() != null) {
            text.append("Discount (").append(r.plate()).append("): ")
                    .append(Money.format(r.discountKurus())).append('\n');
        }
        if (r.payment() == null) {
            text.append("Fully paid with the discount.");
        } else {
            text.append("Received: ").append(Money.format(r.paidKurus()))
                    .append(r.payment() == Payment.CASH ? " (cash)" : " (card)");
        }
        for (Product p : products.rows) {
            if (soldIds.contains(p.id()) && p.belowMin()) {
                text.append("\n\nWarning: ").append(p.name()).append(" is below the minimum (stock ")
                        .append(p.stock()).append(", min ").append(p.minStock()).append(").");
            }
        }
        return text.toString();
    }

    // ---------------------------------------------------------------- helpers

    private static int parseCount(String text, String field) {
        try {
            return Integer.parseInt(text.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a whole number: \"" + text.strip() + "\"");
        }
    }

    private static JButton button(String text, ActionListener action) {
        JButton b = new JButton(text);
        b.addActionListener(action);
        return b;
    }

    private static void addRow(JPanel form, int row, String label, JComponent field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(3, 6, 3, 6);
        c.anchor = GridBagConstraints.LINE_START;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        form.add(field, c);
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
    }

    private void dbError(SQLException e) {
        error("Database error: " + e.getMessage());
    }

    // ---------------------------------------------------------------- tables

    private static class ProductTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Product", "Price", "Stock", "Min"};
        private List<Product> rows = List.of();

        void setRows(List<Product> newRows) {
            rows = newRows;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            Product p = rows.get(row);
            return switch (column) {
                case 0 -> p.name();
                case 1 -> Money.format(p.priceKurus());
                case 2 -> p.stock();
                default -> p.minStock();
            };
        }
    }

    private static class CartTableModel extends AbstractTableModel {
        private static final String[] COLUMNS = {"Product", "Quantity", "Unit Price", "Amount"};
        private List<Cart.Line> rows = List.of();

        void setRows(List<Cart.Line> newRows) {
            rows = newRows;
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            Cart.Line line = rows.get(row);
            return switch (column) {
                case 0 -> line.product().name();
                case 1 -> line.qty();
                case 2 -> Money.format(line.product().priceKurus());
                default -> Money.format(line.amountKurus());
            };
        }
    }

    /** First column (name) left aligned, numbers right aligned. */
    private static class AlignedRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            setHorizontalAlignment(column == 0 ? SwingConstants.LEFT : SwingConstants.RIGHT);
            return this;
        }
    }

    /** Products below the minimum are shown in red. */
    private class ProductRenderer extends AlignedRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            if (!selected) {
                Product p = products.rows.get(table.convertRowIndexToModel(row));
                setBackground(p.belowMin() ? LOW_STOCK_ROW : table.getBackground());
            }
            return this;
        }
    }
}
