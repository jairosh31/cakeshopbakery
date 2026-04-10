package mysystem;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

/**
 * Simple dialog to review and confirm a transaction.
 * The form is pre-filled with the logged-in customer's details and
 * the selected product information from the Place Order screen.
 */
public class TransactionForm extends JDialog {

    private final JTextField txtCustomerName = new JTextField();
    private final JTextField txtCustomerEmail = new JTextField();
    private final JTextField txtProduct = new JTextField();
    private final JTextField txtQuantity = new JTextField();
    private final JTextField txtUnitPrice = new JTextField();
    private final JTextField txtTotal = new JTextField();
    private final JTextArea txtLocation = new JTextArea(3, 20);

    private boolean confirmed = false;

    public TransactionForm(java.awt.Frame owner,
                           boolean modal,
                           String customerName,
                           String customerEmail,
                           String product,
                           int quantity,
                           double unitPrice,
                           double total,
                           String location) {
        super(owner, modal);
        setTitle("Confirm Transaction");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        txtCustomerName.setText(customerName);
        txtCustomerEmail.setText(customerEmail);
        txtProduct.setText(product);
        txtQuantity.setText(String.valueOf(quantity));
        txtUnitPrice.setText(String.valueOf(unitPrice));
        txtTotal.setText(String.valueOf(total));
        txtLocation.setText(location);

        txtCustomerName.setEditable(false);
        txtCustomerEmail.setEditable(false);
        txtProduct.setEditable(false);
        txtQuantity.setEditable(false);
        txtUnitPrice.setEditable(false);
        txtTotal.setEditable(false);

        buildLayout();
        pack();
        setLocationRelativeTo(owner);
    }

    private void buildLayout() {
        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        // Customer name
        gbc.gridx = 0;
        gbc.gridy = row;
        formPanel.add(new JLabel("Customer Name:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        formPanel.add(txtCustomerName, gbc);

        // Customer email
        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Customer Email:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        formPanel.add(txtCustomerEmail, gbc);

        // Product
        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Product:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        formPanel.add(txtProduct, gbc);

        // Quantity
        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Quantity:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        formPanel.add(txtQuantity, gbc);

        // Unit price
        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Unit Price:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        formPanel.add(txtUnitPrice, gbc);

        // Total
        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Total:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        formPanel.add(txtTotal, gbc);

        // Location (editable)
        row++;
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(new JLabel("Delivery Location:"), gbc);
        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.BOTH;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        formPanel.add(new JScrollPane(txtLocation), gbc);

        // Buttons
        JButton btnConfirm = new JButton("Confirm");
        JButton btnCancel = new JButton("Cancel");

        btnConfirm.addActionListener(e -> {
            confirmed = true;
            dispose();
        });
        btnCancel.addActionListener(e -> {
            confirmed = false;
            dispose();
        });

        JPanel buttonPanel = new JPanel();
        buttonPanel.add(btnConfirm);
        buttonPanel.add(btnCancel);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(formPanel, BorderLayout.CENTER);
        getContentPane().add(buttonPanel, BorderLayout.SOUTH);
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public String getLocationValue() {
        return txtLocation.getText();
    }
}

