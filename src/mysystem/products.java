package mysystem;

import config.DBConnection;
import config.UserSession;
import java.awt.Color;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import org.netbeans.lib.awtextra.AbsoluteConstraints;

/**
 *
 * @author K
 */
public class products extends javax.swing.JFrame {
    
    Color defaultColor = new Color(236, 240, 241);
    Color activeColor  = new Color(153, 51, 0);

    private javax.swing.JTable productTable;
    private javax.swing.JTextField prodName;
    private javax.swing.JTextField prodDesc;
    private javax.swing.JTextField prodPrice;
    private javax.swing.JTextField searchField;

    public products() throws SQLException {
        initComponents();
        jPanel1.setOpaque(false);
        jPanel1.setBackground(new java.awt.Color(0,0,0,0));
        getContentPane().setBackground(new java.awt.Color(255, 255, 255, 0));
        if (config.UserSession.email == null || config.UserSession.role == null) {
            new login().setVisible(true);
            this.dispose();
            return;
        }
        try (Connection c = config.DBConnection.connectDB()) { if (c != null) { config.DBConnection.ensureProductsTable(c); } }

        boolean isAdmin = UserSession.role != null && UserSession.role.trim().equalsIgnoreCase("admin");
        setupProductsPanel(isAdmin);

        JButton[] buttons = {
            trackorder, products,
            orders, reports, managestaff, logout
        };

        for (JButton btn : buttons) {
            btn.setOpaque(true);
            btn.setContentAreaFilled(true);
            btn.setBorderPainted(false);
            btn.setBackground(defaultColor);
        }
    }

    private void setupProductsPanel(boolean isAdmin) {
        // Add background image first so it is at the bottom
        javax.swing.JLabel background = new javax.swing.JLabel();
        java.net.URL bgURL = getClass().getResource("/images/backgrounduser.png");
        if (bgURL != null) {
            javax.swing.ImageIcon bgIcon = new javax.swing.ImageIcon(bgURL);
            java.awt.Image bgImg = bgIcon.getImage().getScaledInstance(2000, 1100, java.awt.Image.SCALE_SMOOTH);
            background.setIcon(new javax.swing.ImageIcon(bgImg));
        }
        getContentPane().add(background, new AbsoluteConstraints(0, 0, 2000, 1100));
        getContentPane().setComponentZOrder(background, getContentPane().getComponentCount() - 1);

        productTable = new javax.swing.JTable();
        javax.swing.JScrollPane scroll = new javax.swing.JScrollPane(productTable);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        productTable.setOpaque(false);
        productTable.getTableHeader().setOpaque(false);
        productTable.getTableHeader().setBackground(new Color(255, 255, 255, 100));
        int tableY = isAdmin ? 175 : 50;
        int tableHeight = isAdmin ? 200 : 380;

        if (!isAdmin) {
            getContentPane().add(new javax.swing.JLabel("Products:"), new AbsoluteConstraints(280, 22, -1, -1));
        } else {
            prodName = new javax.swing.JTextField(15);
            prodDesc = new javax.swing.JTextField(20);
            prodPrice = new javax.swing.JTextField(8);
            searchField = new javax.swing.JTextField(20);
            javax.swing.JButton btnAdd = new javax.swing.JButton("Add Product");
            javax.swing.JButton btnUpdate = new javax.swing.JButton("Update");
            javax.swing.JButton btnDelete = new javax.swing.JButton("Delete");
            javax.swing.JButton btnSearch = new javax.swing.JButton("Search");

            getContentPane().add(new javax.swing.JLabel("Name:"), new AbsoluteConstraints(280, 50, -1, -1));
            getContentPane().add(prodName, new AbsoluteConstraints(330, 47, 180, 22));
            getContentPane().add(new javax.swing.JLabel("Description:"), new AbsoluteConstraints(280, 78, -1, -1));
            getContentPane().add(prodDesc, new AbsoluteConstraints(370, 75, 250, 22));
            getContentPane().add(new javax.swing.JLabel("Price:"), new AbsoluteConstraints(280, 106, -1, -1));
            getContentPane().add(prodPrice, new AbsoluteConstraints(330, 103, 100, 22));
            getContentPane().add(btnAdd, new AbsoluteConstraints(280, 138, 100, 28));
            getContentPane().add(btnUpdate, new AbsoluteConstraints(390, 138, 90, 28));
            getContentPane().add(btnDelete, new AbsoluteConstraints(490, 138, 90, 28));
            getContentPane().add(new javax.swing.JLabel("Search:"), new AbsoluteConstraints(700, 50, -1, -1));
            getContentPane().add(searchField, new AbsoluteConstraints(755, 47, 150, 22));
            getContentPane().add(btnSearch, new AbsoluteConstraints(910, 46, 60, 24));

            productTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
                @Override
                public void valueChanged(ListSelectionEvent e) {
                    if (e.getValueIsAdjusting()) return;
                    int row = productTable.getSelectedRow();
                    if (row >= 0 && productTable.getColumnCount() >= 3) {
                        prodName.setText(cell(row, "Name"));
                        prodDesc.setText(cell(row, "Description"));
                        prodPrice.setText(cell(row, "Price"));
                    }
                }
            });
            btnAdd.addActionListener(e -> addProduct());
            btnUpdate.addActionListener(e -> updateProduct());
            btnDelete.addActionListener(e -> deleteProduct());
            btnSearch.addActionListener(e -> applyProductSearch());
        }

        getContentPane().add(scroll, new AbsoluteConstraints(280, tableY, 690, tableHeight));
        productTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        productTable.setRowHeight(30);
        loadProducts();
    }

    private String cell(int row, String col) {
        for (int i = 0; i < productTable.getColumnCount(); i++) {
            if (col.equalsIgnoreCase(productTable.getColumnName(i))) {
                Object o = productTable.getValueAt(row, i);
                return o != null ? o.toString() : "";
            }
        }
        return "";
    }

    private void loadProducts() {
        if (productTable == null) return;
        DefaultTableModel model = new DefaultTableModel(
                new Object[][]{}, new String[]{"ID", "Name", "Description", "Price"});
        try (Connection conn = DBConnection.connectDB();
             PreparedStatement pst = conn.prepareStatement("SELECT id, name, description, unit_price FROM products ORDER BY id");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                int id = rs.getInt("id");
                String name = rs.getString("name");
                String desc = rs.getString("description");
                double price = rs.getDouble("unit_price");
                model.addRow(new Object[]{id, name != null ? name : "", desc != null ? desc : "", price});
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Load error: " + ex.getMessage());
        }
        productTable.setModel(model);
        productTable.getColumnModel().getColumn(0).setMinWidth(0);
        productTable.getColumnModel().getColumn(0).setMaxWidth(0);
        productTable.getColumnModel().getColumn(0).setPreferredWidth(0);
    }

    private void applyProductSearch() {
        if (productTable == null || searchField == null) return;
        String q = searchField.getText().trim();
        if (q.isEmpty()) {
            loadProducts();
            return;
        }
        String like = "%" + q + "%";
        DefaultTableModel model = new DefaultTableModel(
                new Object[][]{}, new String[]{"ID", "Name", "Description", "Price"});
        try (Connection conn = DBConnection.connectDB();
             PreparedStatement pst = conn.prepareStatement(
                     "SELECT id, name, description, unit_price FROM products WHERE name LIKE ? OR description LIKE ?")) {
            pst.setString(1, like);
            pst.setString(2, like);
            try (ResultSet rs = pst.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id");
                    String name = rs.getString("name");
                    String desc = rs.getString("description");
                    double price = rs.getDouble("unit_price");
                    model.addRow(new Object[]{id, name != null ? name : "", desc != null ? desc : "", price});
                }
            }
            productTable.setModel(model);
            productTable.getColumnModel().getColumn(0).setMinWidth(0);
            productTable.getColumnModel().getColumn(0).setMaxWidth(0);
            productTable.getColumnModel().getColumn(0).setPreferredWidth(0);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Search error: " + ex.getMessage());
        }
    }

    private void addProduct() {
        String name = prodName.getText().trim();
        String desc = prodDesc.getText().trim();
        String priceStr = prodPrice.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Product name is required.");
            return;
        }
        double price = 0;
        try { price = Double.parseDouble(priceStr); } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid price.");
            return;
        }
        DBConnection con = new DBConnection();
        con.addRecord("INSERT INTO products(name, description, unit_price) VALUES(?,?,?)", name, desc, price);
        prodName.setText(""); prodDesc.setText(""); prodPrice.setText("");
        loadProducts();
    }

    private void updateProduct() {
        int row = productTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a product to update."); return; }
        String idStr = cell(row, "ID");
        if (idStr.isEmpty()) return;
        int id = Integer.parseInt(idStr);
        String name = prodName.getText().trim();
        String desc = prodDesc.getText().trim();
        String priceStr = prodPrice.getText().trim();
        if (name.isEmpty()) { JOptionPane.showMessageDialog(this, "Product name is required."); return; }
        double price = 0;
        try { price = Double.parseDouble(priceStr); } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid price."); return;
        }
        try (Connection conn = DBConnection.connectDB();
             PreparedStatement pst = conn.prepareStatement("UPDATE products SET name=?, description=?, unit_price=? WHERE id=?")) {
            pst.setString(1, name);
            pst.setString(2, desc);
            pst.setDouble(3, price);
            pst.setInt(4, id);
            pst.executeUpdate();
            JOptionPane.showMessageDialog(this, "Product updated.");
            loadProducts();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Update failed: " + ex.getMessage());
        }
    }

    private void deleteProduct() {
        int row = productTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "Select a product to delete."); return; }
        if (JOptionPane.showConfirmDialog(this, "Delete this product?", "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        String idStr = cell(row, "ID");
        if (idStr.isEmpty()) return;
        int id = Integer.parseInt(idStr);
        try (Connection conn = DBConnection.connectDB();
             PreparedStatement pst = conn.prepareStatement("DELETE FROM products WHERE id=?")) {
            pst.setInt(1, id);
            pst.executeUpdate();
            loadProducts();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Delete failed: " + ex.getMessage());
        }
    }
    
     private void resetMenuColors() {
    JButton[] buttons = {
        trackorder,
        products,
        orders,
        reports,
        managestaff,
        logout
    };

    for (JButton btn : buttons) {
        btn.setBackground(defaultColor);
    }
}

    /**
     * Shows a simple list of available cake products.
     */
    private void showCakeProductsDialog() {
        String message =
                "Available Cakes:\n"
              + "- Chocolate Fudge Cake\n"
              + "- Red Velvet Cake\n"
              + "- Vanilla Birthday Cake\n"
              + "- Black Forest Cake\n"
              + "- Classic Cheesecake\n\n"
              + "Please select your cake with the staff at the counter.";

        JOptionPane.showMessageDialog(
                this,
                message,
                "Cake Menu",
                JOptionPane.INFORMATION_MESSAGE
        );
    }
        
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        products = new javax.swing.JButton();
        orders = new javax.swing.JButton();
        reports = new javax.swing.JButton();
        managestaff = new javax.swing.JButton();
        logout = new javax.swing.JButton();
        trackorder = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jPanel1.setBackground(new java.awt.Color(255, 204, 204));

        jLabel2.setFont(new java.awt.Font("Century Gothic", 1, 24)); // NOI18N
        jLabel2.setText("Products");

        products.setBackground(new java.awt.Color(255, 204, 204));
        products.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        products.setText("Products");
        products.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        products.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                productsMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                productsMouseEntered(evt);
            }
        });
        products.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                productsActionPerformed(evt);
            }
        });

        orders.setBackground(new java.awt.Color(255, 204, 204));
        orders.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        orders.setText("Orders");
        orders.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        orders.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                ordersMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                ordersMouseEntered(evt);
            }
        });
        orders.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                ordersActionPerformed(evt);
            }
        });

        reports.setBackground(new java.awt.Color(255, 204, 204));
        reports.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        reports.setText("Reports");
        reports.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        reports.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                reportsMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                reportsMouseEntered(evt);
            }
        });
        reports.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                reportsActionPerformed(evt);
            }
        });

        managestaff.setBackground(new java.awt.Color(255, 204, 204));
        managestaff.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        managestaff.setText("Manage Staff");
        managestaff.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        managestaff.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                managestaffMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                managestaffMouseEntered(evt);
            }
        });
        managestaff.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                managestaffActionPerformed(evt);
            }
        });

        logout.setBackground(new java.awt.Color(255, 204, 204));
        logout.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        logout.setText("LOG OUT");
        logout.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        logout.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                logoutMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                logoutMouseEntered(evt);
            }
        });
        logout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                logoutActionPerformed(evt);
            }
        });

        trackorder.setBackground(new java.awt.Color(255, 204, 204));
        trackorder.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        trackorder.setText("User Profile");
        trackorder.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        trackorder.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                trackorderMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                trackorderMouseEntered(evt);
            }
        });
        trackorder.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                trackorderActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(61, 61, 61)
                        .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(products, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(orders, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(reports, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(managestaff, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(logout, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(trackorder, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(jPanel1Layout.createSequentialGroup()
                        .addGap(79, 79, 79)
                        .addComponent(jLabel2)))
                .addContainerGap(70, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(24, 24, 24)
                .addComponent(jLabel2)
                .addGap(44, 44, 44)
                .addComponent(trackorder, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(27, 27, 27)
                .addComponent(products, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(27, 27, 27)
                .addComponent(orders, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(26, 26, 26)
                .addComponent(reports, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(26, 26, 26)
                .addComponent(managestaff, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(30, 30, 30)
                .addComponent(logout, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addContainerGap(77, Short.MAX_VALUE))
        );

        getContentPane().add(jPanel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 270, 570));

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void productsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_productsMouseClicked
        resetMenuColors();
        products.setBackground(activeColor);
    }//GEN-LAST:event_productsMouseClicked

    private void productsMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_productsMouseEntered
        resetMenuColors();
        products.setBackground(activeColor);
    }//GEN-LAST:event_productsMouseEntered

    private void productsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_productsActionPerformed
        if (UserSession.role != null && UserSession.role.trim().equalsIgnoreCase("admin")) {
            resetMenuColors();
            products.setBackground(activeColor);
        } else {
            PlaceOrder po = new PlaceOrder();
            po.setVisible(true);
            this.dispose();
        }
    }//GEN-LAST:event_productsActionPerformed

    private void ordersMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_ordersMouseClicked
        resetMenuColors();
        orders.setBackground(activeColor);
    }//GEN-LAST:event_ordersMouseClicked

    private void ordersMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_ordersMouseEntered
        resetMenuColors();
        orders.setBackground(activeColor);
    }//GEN-LAST:event_ordersMouseEntered

    private void ordersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ordersActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_ordersActionPerformed

    private void reportsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_reportsMouseClicked
        resetMenuColors();
        reports.setBackground(activeColor);
    }//GEN-LAST:event_reportsMouseClicked

    private void reportsMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_reportsMouseEntered
        resetMenuColors();
        reports.setBackground(activeColor);
    }//GEN-LAST:event_reportsMouseEntered

    private void reportsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_reportsActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_reportsActionPerformed

    private void managestaffMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_managestaffMouseClicked
        resetMenuColors();
        managestaff.setBackground(activeColor);
    }//GEN-LAST:event_managestaffMouseClicked

    private void managestaffMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_managestaffMouseEntered
        resetMenuColors();
        managestaff.setBackground(activeColor);
    }//GEN-LAST:event_managestaffMouseEntered

    private void managestaffActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_managestaffActionPerformed
        managestaff cs = null;
        try {
            cs = new managestaff();
        } catch (SQLException ex) {
            Logger.getLogger(products.class.getName()).log(Level.SEVERE, null, ex);
        }
        cs.setVisible(true);
        this.dispose();
    }//GEN-LAST:event_managestaffActionPerformed

    private void logoutMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_logoutMouseClicked
        resetMenuColors();
        logout.setBackground(activeColor);
    }//GEN-LAST:event_logoutMouseClicked

    private void logoutMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_logoutMouseEntered
        resetMenuColors();
        logout.setBackground(activeColor);
    }//GEN-LAST:event_logoutMouseEntered

    private void logoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_logoutActionPerformed
        int choice = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to log out?",
            "Logout Confirmation",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );

        if (choice == JOptionPane.YES_OPTION) {
            config.UserSession.clear();
            login lg = new login();
            lg.setVisible(true);
            this.dispose();
        }
        // If NO is clicked, nothing happens
    }//GEN-LAST:event_logoutActionPerformed

    private void trackorderMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_trackorderMouseClicked
        resetMenuColors();
        trackorder.setBackground(activeColor);
    }//GEN-LAST:event_trackorderMouseClicked

    private void trackorderMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_trackorderMouseEntered
        resetMenuColors();
        trackorder.setBackground(activeColor);
    }//GEN-LAST:event_trackorderMouseEntered

    private void trackorderActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_trackorderActionPerformed
        // Navigate to profile view - profile auto-entered from UserSession
        if (UserSession.role != null && UserSession.role.trim().toUpperCase().equals("ADMIN")) {
            dashboard db = new dashboard();
            db.setVisible(true);
        } else {
            userdashboard ud = new userdashboard();
            ud.setVisible(true);
        }
        this.dispose();
    }//GEN-LAST:event_trackorderActionPerformed

    /**
     * @param args the command line arguments
     */
    public static void main(String args[]) {
        /* Set the Nimbus look and feel */
        //<editor-fold defaultstate="collapsed" desc=" Look and feel setting code (optional) ">
        /* If Nimbus (introduced in Java SE 6) is not available, stay with the default look and feel.
         * For details see http://download.oracle.com/javase/tutorial/uiswing/lookandfeel/plaf.html 
         */
        try {
            for (javax.swing.UIManager.LookAndFeelInfo info : javax.swing.UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(info.getName())) {
                    javax.swing.UIManager.setLookAndFeel(info.getClassName());
                    break;
                }
            }
        } catch (ClassNotFoundException ex) {
            java.util.logging.Logger.getLogger(products.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(products.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(products.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(products.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    new products().setVisible(true);
                } catch (SQLException ex) {
                    Logger.getLogger(products.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JLabel jLabel2;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JButton logout;
    private javax.swing.JButton managestaff;
    private javax.swing.JButton orders;
    private javax.swing.JButton products;
    private javax.swing.JButton reports;
    private javax.swing.JButton trackorder;
    // End of variables declaration//GEN-END:variables
}
