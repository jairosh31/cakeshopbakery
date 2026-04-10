package mysystem;

import config.DBConnection;
import config.UserSession;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import org.netbeans.lib.awtextra.AbsoluteConstraints;

/**
 * User screen to create a transaction (place an order).
 */
public class PlaceOrder extends javax.swing.JFrame {

    private javax.swing.JTable productTable;
    private JSpinner quantitySpinner;

    public PlaceOrder() {
        initComponents();
        if (config.UserSession.email == null || config.UserSession.role == null) {
            new login().setVisible(true);
            this.dispose();
            return;
        }
        try (Connection c = config.DBConnection.connectDB()) { if (c != null) { config.DBConnection.ensureTransactionsTable(c); config.DBConnection.ensureTransactionsSchema(c); config.DBConnection.ensureProductsTable(c); } } catch (SQLException ex) {
            Logger.getLogger(PlaceOrder.class.getName()).log(Level.SEVERE, null, ex);
        }
        setupOrderPanel();
    }

    private void setupOrderPanel() {
        productTable = new javax.swing.JTable();
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(productTable);
        quantitySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
        javax.swing.JButton btnPlaceOrder = new javax.swing.JButton("Place Order");

        getContentPane().add(new javax.swing.JLabel("Products (select one):"), new AbsoluteConstraints(20, 20, -1, -1));
        getContentPane().add(scroll, new AbsoluteConstraints(20, 45, 500, 220));
        getContentPane().add(new javax.swing.JLabel("Quantity:"), new AbsoluteConstraints(20, 275, -1, -1));
        getContentPane().add(quantitySpinner, new AbsoluteConstraints(90, 272, 80, 25));
        getContentPane().add(btnPlaceOrder, new AbsoluteConstraints(20, 310, 120, 30));

        btnPlaceOrder.addActionListener(e -> placeOrder());

        loadProducts();
    }

    private void loadProducts() {
        if (productTable == null) return;
        DBConnection con = new DBConnection();
        con.displayData("SELECT id, name, description, unit_price FROM products", productTable);
    }

    private String getCell(int row, String col) {
        for (int i = 0; i < productTable.getColumnCount(); i++) {
            if (col.equalsIgnoreCase(productTable.getColumnName(i))) {
                Object o = productTable.getValueAt(row, i);
                return o != null ? o.toString() : "";
            }
        }
        return "";
    }

    private void placeOrder() {
        int row = productTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a product first.");
            return;
        }
        String productName = getCell(row, "name");
        String priceStr = getCell(row, "unit_price");
        if (productName.isEmpty() || priceStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Invalid product selection.");
            return;
        }
        double unitPrice;
        try {
            unitPrice = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid price.");
            return;
        }
        int qty = (Integer) quantitySpinner.getValue();
        double total = unitPrice * qty;

        String userEmail = UserSession.email != null ? UserSession.email : "";
        if (userEmail.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Session expired. Please log in again.");
            return;
        }

        String fullName = "";
        if (UserSession.fname != null) {
            fullName += UserSession.fname;
        }
        if (UserSession.lname != null) {
            if (!fullName.isEmpty()) {
                fullName += " ";
            }
            fullName += UserSession.lname;
        }
        if (fullName.trim().isEmpty()) {
            fullName = userEmail;
        }

        TransactionForm dialog = new TransactionForm(
                this,
                true,
                fullName,
                userEmail,
                productName,
                qty,
                unitPrice,
                total,
                ""
        );
        dialog.setVisible(true);

        if (!dialog.isConfirmed()) {
            return;
        }

        String location = dialog.getLocationValue();
        if (location == null) {
            return;
        }
        location = location.trim();
        if (location.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Location is required to place an order.");
            return;
        }

        Connection conn = DBConnection.connectDB();
        if (conn == null) {
            JOptionPane.showMessageDialog(this, "Cannot connect to database. Please try again or contact admin.");
            return;
        }
        DBConnection.ensureTransactionsTable(conn);
        DBConnection.ensureTransactionsSchema(conn);
        int orderId = 0;
        try (PreparedStatement pst = conn.prepareStatement(
                 "INSERT INTO transactions(user_email, product, quantity, unit_price, total, location) VALUES(?,?,?,?,?,?)")) {
            pst.setString(1, userEmail);
            pst.setString(2, productName);
            pst.setInt(3, qty);
            pst.setDouble(4, unitPrice);
            pst.setDouble(5, total);
            pst.setString(6, location);
            pst.executeUpdate();
            try (ResultSet rs = conn.createStatement().executeQuery("SELECT last_insert_rowid()")) {
                if (rs.next()) {
                    orderId = rs.getInt(1);
                }
            }
            JOptionPane.showMessageDialog(this, "Order placed successfully! Total: " + total);
            ReceiptPrinter receipt = new ReceiptPrinter(orderId, fullName, userEmail, productName, qty, unitPrice, total, location);
            receipt.print();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Order failed: " + ex.getMessage());
        } finally {
            try { conn.close(); } catch (SQLException ignore) {}
        }
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Place Order");
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());
        setBounds(100, 100, 550, 400);
        setLocationRelativeTo(null);
    }
}
