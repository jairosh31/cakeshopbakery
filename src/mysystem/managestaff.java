/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package mysystem;

import config.DBConnection;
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
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import org.netbeans.lib.awtextra.AbsoluteConstraints;

/**
 *
 * @author K
 */
public class managestaff extends javax.swing.JFrame {
    
      Color defaultColor = new Color(236, 240, 241);   // light gray
      Color activeColor  = new Color(153, 51, 0);      // YOUR color


    /**
     * Creates new form customer
     */
    public managestaff() throws SQLException {
        initComponents();
        if (config.UserSession.role == null) {
            new login().setVisible(true);
            this.dispose();
            return;
        }
        if (!config.UserSession.role.trim().equalsIgnoreCase("admin")) {
            new userdashboard().setVisible(true);
            this.dispose();
            return;
        }
        setupUserForm();
        setupTableSelection();
        try (java.sql.Connection c = config.DBConnection.connectDB()) { if (c != null) { config.DBConnection.ensureRegisterTable(c); config.DBConnection.ensureRegisterSchema(c); } }
        displayUser();

        jButton1.addActionListener(e -> addUser());

        JButton[] buttons = { dashboard, products, orders, reports, managestaff, logout };

        for (JButton btn : buttons) {
            btn.setOpaque(true);
            btn.setContentAreaFilled(true);
            btn.setBorderPainted(false);
            btn.setBackground(defaultColor);
        }
    }

    private void setupUserForm() {
        javax.swing.JLabel lblFname = new javax.swing.JLabel("First Name:");
        javax.swing.JLabel lblLname = new javax.swing.JLabel("Last Name:");
        javax.swing.JLabel lblEmail = new javax.swing.JLabel("Email:");
        javax.swing.JLabel lblUser = new javax.swing.JLabel("Username:");
        javax.swing.JLabel lblPass = new javax.swing.JLabel("Password:");
        javax.swing.JLabel lblRole = new javax.swing.JLabel("Role:");
        lblFname.setFont(new java.awt.Font("Century Gothic", 1, 12));
        lblLname.setFont(new java.awt.Font("Century Gothic", 1, 12));
        lblEmail.setFont(new java.awt.Font("Century Gothic", 1, 12));
        lblUser.setFont(new java.awt.Font("Century Gothic", 1, 12));
        lblPass.setFont(new java.awt.Font("Century Gothic", 1, 12));
        lblRole.setFont(new java.awt.Font("Century Gothic", 1, 12));

        tfFname = new javax.swing.JTextField(12);
        tfLname = new javax.swing.JTextField(12);
        tfEmail = new javax.swing.JTextField(12);
        tfUsername = new javax.swing.JTextField(12);
        tfPassword = new javax.swing.JPasswordField(12);
        roleCombo = new javax.swing.JComboBox<>(new String[] { "customer", "admin" });
        searchField = new javax.swing.JTextField(20);
        searchField.setToolTipText("Search by name, email or username");

        int x = 280, y = 55, row = 22, w = 100, tw = 140;
        getContentPane().add(lblFname, new AbsoluteConstraints(x, y, -1, -1));
        getContentPane().add(tfFname, new AbsoluteConstraints(x + 80, y - 2, tw, 22));
        getContentPane().add(lblLname, new AbsoluteConstraints(x + 260, y, -1, -1));
        getContentPane().add(tfLname, new AbsoluteConstraints(x + 340, y - 2, tw, 22));
        getContentPane().add(lblEmail, new AbsoluteConstraints(x, y + row, -1, -1));
        getContentPane().add(tfEmail, new AbsoluteConstraints(x + 80, y + row - 2, tw, 22));
        getContentPane().add(lblUser, new AbsoluteConstraints(x + 260, y + row, -1, -1));
        getContentPane().add(tfUsername, new AbsoluteConstraints(x + 340, y + row - 2, tw, 22));
        getContentPane().add(lblPass, new AbsoluteConstraints(x, y + row * 2, -1, -1));
        getContentPane().add(tfPassword, new AbsoluteConstraints(x + 80, y + row * 2 - 2, tw, 22));
        getContentPane().add(lblRole, new AbsoluteConstraints(x + 260, y + row * 2, -1, -1));
        getContentPane().add(roleCombo, new AbsoluteConstraints(x + 340, y + row * 2 - 2, 140, 22));
        getContentPane().add(new javax.swing.JLabel("Search:"), new AbsoluteConstraints(x, 318, -1, -1));
        getContentPane().add(searchField, new AbsoluteConstraints(x + 55, 315, 220, 25));
        javax.swing.JButton btnSearch = new javax.swing.JButton("Search");
        btnSearch.addActionListener(e -> applySearch());
        getContentPane().add(btnSearch, new AbsoluteConstraints(x + 285, 314, 80, 27));
    }

    private void setupTableSelection() {
        usertable1.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        usertable1.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (e.getValueIsAdjusting()) return;
                int row = usertable1.getSelectedRow();
                if (row >= 0) {
                    try {
                        tfFname.setText(getTableValue(row, "f_name"));
                        tfLname.setText(getTableValue(row, "l_name"));
                        tfEmail.setText(getTableValue(row, "email"));
                        tfUsername.setText(getTableValue(row, "username"));
                        tfPassword.setText(getTableValue(row, "password"));
                        String r = getTableValue(row, "role");
                        if (r != null) roleCombo.setSelectedItem(r.toLowerCase());
                    } catch (Exception ignored) {}
                }
            }
        });
    }

    private String getTableValue(int row, String col) {
        int c = -1;
        for (int i = 0; i < usertable1.getColumnCount(); i++) {
            if (col.equalsIgnoreCase(usertable1.getColumnName(i))) { c = i; break; }
        }
        if (c < 0) return null;
        Object o = usertable1.getValueAt(row, c);
        return o != null ? o.toString() : null;
    }

    private void applySearch() {
        String q = searchField.getText().trim();
        if (q.isEmpty()) {
            displayUser();
            return;
        }
        DBConnection con = new DBConnection();
        String sql = "SELECT * FROM tbl_register WHERE f_name LIKE ? OR l_name LIKE ? OR email LIKE ? OR username LIKE ?";
        String like = "%" + q + "%";
        try (Connection conn = DBConnection.connectDB();
             PreparedStatement pst = conn.prepareStatement(sql)) {
            pst.setString(1, like);
            pst.setString(2, like);
            pst.setString(3, like);
            pst.setString(4, like);
            try (ResultSet rs = pst.executeQuery()) {
                usertable1.setModel(config.DBConnection.rsToTableModel(rs));
            }
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Search error: " + ex.getMessage());
        }
    }

    private void clearUserFields() {
        tfFname.setText("");
        tfLname.setText("");
        tfEmail.setText("");
        tfUsername.setText("");
        tfPassword.setText("");
        roleCombo.setSelectedIndex(0);
    }

    private void addUser() {
        String f = tfFname.getText().trim();
        String l = tfLname.getText().trim();
        String em = tfEmail.getText().trim();
        String un = tfUsername.getText().trim();
        String pw = new String(tfPassword.getPassword()).trim();
        if (f.isEmpty() || l.isEmpty() || em.isEmpty() || un.isEmpty() || pw.isEmpty()) {
            JOptionPane.showMessageDialog(this, "All fields are required.");
            return;
        }
        if (pw.length() < 6) {
            JOptionPane.showMessageDialog(this, "Password must be at least 6 characters.");
            return;
        }
        String role = roleCombo.getSelectedItem() != null ? roleCombo.getSelectedItem().toString().toUpperCase() : "CUSTOMER";
        DBConnection con = new DBConnection();
        String sql = "INSERT INTO tbl_register(f_name, l_name, email, username, password, role) VALUES(?,?,?,?,?,?)";
        con.addRecord(sql, f, l, em, un, pw, role);
        clearUserFields();
        displayUser();
    }

    private void updateUser() {
        int row = usertable1.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a user to update.");
            return;
        }
        String idStr = getTableValue(row, "id");
        if (idStr == null) { displayUser(); return; }
        int id = Integer.parseInt(idStr);
        String f = tfFname.getText().trim();
        String l = tfLname.getText().trim();
        String em = tfEmail.getText().trim();
        String un = tfUsername.getText().trim();
        String pw = new String(tfPassword.getPassword()).trim();
        if (f.isEmpty() || l.isEmpty() || em.isEmpty() || un.isEmpty()) {
            JOptionPane.showMessageDialog(this, "First name, last name, email and username are required.");
            return;
        }
        try (Connection conn = DBConnection.connectDB();
             PreparedStatement pst = conn.prepareStatement(
                 "UPDATE tbl_register SET f_name=?, l_name=?, email=?, username=?, password=?, role=? WHERE id=?")) {
            pst.setString(1, f);
            pst.setString(2, l);
            pst.setString(3, em);
            pst.setString(4, un);
            pst.setString(5, pw.isEmpty() ? getTableValue(row, "password") : pw);
            pst.setString(6, roleCombo.getSelectedItem() != null ? roleCombo.getSelectedItem().toString().toUpperCase() : "CUSTOMER");
            pst.setInt(7, id);
            pst.executeUpdate();
            JOptionPane.showMessageDialog(this, "User updated.");
            clearUserFields();
            displayUser();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Update failed: " + ex.getMessage());
        }
    }

    private void deleteUser() {
        int row = usertable1.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a user to delete.");
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete this user?", "Confirm", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        String idStr = getTableValue(row, "id");
        if (idStr == null) { displayUser(); return; }
        int id = Integer.parseInt(idStr);
        try (Connection conn = DBConnection.connectDB();
             PreparedStatement pst = conn.prepareStatement("DELETE FROM tbl_register WHERE id=?")) {
            pst.setInt(1, id);
            pst.executeUpdate();
            JOptionPane.showMessageDialog(this, "User deleted.");
            clearUserFields();
            displayUser();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Delete failed: " + ex.getMessage());
        }
    }

    private void resetMenuColors() {
    JButton[] buttons = {
        dashboard, // Dashboard
        products, // Reports
        orders,
        reports,
        managestaff,
        logout// Settings
    };

    for (JButton btn : buttons) {
        btn.setBackground(defaultColor);
    }
}
    
    void displayUser(){
         DBConnection con = new DBConnection();
         String sql = "SELECT id, f_name, l_name, email, username, role FROM tbl_register ORDER BY id DESC";
         con.displayData(sql, usertable1);
    }

    /**
     * This method is called from within the constructor to initialize the form.
     * WARNING: Do NOT modify this code. The content of this method is always
     * regenerated by the Form Editor.
     */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jButton2 = new javax.swing.JButton();
        jButton3 = new javax.swing.JButton();
        jButton1 = new javax.swing.JButton();
        jPanel1 = new javax.swing.JPanel();
        jLabel2 = new javax.swing.JLabel();
        products = new javax.swing.JButton();
        orders = new javax.swing.JButton();
        reports = new javax.swing.JButton();
        managestaff = new javax.swing.JButton();
        logout = new javax.swing.JButton();
        dashboard = new javax.swing.JButton();
        jScrollPane1 = new javax.swing.JScrollPane();
        usertable1 = new javax.swing.JTable();
        jLabel1 = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());

        jButton2.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        jButton2.setText("UPDATE");
        jButton2.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton2ActionPerformed(evt);
            }
        });
        getContentPane().add(jButton2, new org.netbeans.lib.awtextra.AbsoluteConstraints(480, 170, 110, 33));

        jButton3.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        jButton3.setText("DELETE");
        jButton3.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                jButton3ActionPerformed(evt);
            }
        });
        getContentPane().add(jButton3, new org.netbeans.lib.awtextra.AbsoluteConstraints(650, 170, 110, 33));

        jButton1.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        jButton1.setText("ADD");
        getContentPane().add(jButton1, new org.netbeans.lib.awtextra.AbsoluteConstraints(290, 170, 110, 33));

        jPanel1.setBackground(new java.awt.Color(255, 204, 204));

        jLabel2.setBackground(new java.awt.Color(0, 0, 0));
        jLabel2.setFont(new java.awt.Font("Century Gothic", 1, 24)); // NOI18N
        jLabel2.setText("Manage Staff");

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

        dashboard.setBackground(new java.awt.Color(255, 204, 204));
        dashboard.setFont(new java.awt.Font("Century Gothic", 1, 14)); // NOI18N
        dashboard.setText("User Profile");
        dashboard.setBorder(new javax.swing.border.SoftBevelBorder(javax.swing.border.BevelBorder.RAISED));
        dashboard.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                dashboardMouseClicked(evt);
            }
            public void mouseEntered(java.awt.event.MouseEvent evt) {
                dashboardMouseEntered(evt);
            }
        });
        dashboard.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                dashboardActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout jPanel1Layout = new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addGap(61, 61, 61)
                .addGroup(jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(jLabel2)
                    .addComponent(products, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(orders, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(reports, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(managestaff, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(logout, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(dashboard, javax.swing.GroupLayout.PREFERRED_SIZE, 139, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );
        jPanel1Layout.setVerticalGroup(
            jPanel1Layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(jPanel1Layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(jLabel2)
                .addGap(57, 57, 57)
                .addComponent(dashboard, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(28, 28, 28)
                .addComponent(products, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(26, 26, 26)
                .addComponent(orders, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(26, 26, 26)
                .addComponent(reports, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(26, 26, 26)
                .addComponent(managestaff, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addComponent(logout, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(39, 39, 39))
        );

        getContentPane().add(jPanel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(0, 0, 270, 570));

        usertable1.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null},
                {null, null, null, null}
            },
            new String [] {
                "Title 1", "Title 2", "Title 3", "Title 4"
            }
        ));
        jScrollPane1.setViewportView(usertable1);

        getContentPane().add(jScrollPane1, new org.netbeans.lib.awtextra.AbsoluteConstraints(280, 220, 690, 90));

        jLabel1.setIcon(new javax.swing.ImageIcon(getClass().getResource("/images/staffldesign.png"))); // NOI18N
        jLabel1.setText("jLabel1");
        getContentPane().add(jLabel1, new org.netbeans.lib.awtextra.AbsoluteConstraints(270, 0, 710, 570));

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void jButton2ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton2ActionPerformed
        updateUser();
    }//GEN-LAST:event_jButton2ActionPerformed

    private void jButton3ActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_jButton3ActionPerformed
        deleteUser();
    }//GEN-LAST:event_jButton3ActionPerformed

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
    }//GEN-LAST:event_logoutActionPerformed

    private void logoutMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_logoutMouseEntered
        resetMenuColors();
        logout.setBackground(activeColor);
    }//GEN-LAST:event_logoutMouseEntered

    private void logoutMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_logoutMouseClicked
        resetMenuColors();
        logout.setBackground(activeColor);
    }//GEN-LAST:event_logoutMouseClicked

    private void managestaffActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_managestaffActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_managestaffActionPerformed

    private void managestaffMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_managestaffMouseEntered
        resetMenuColors();
        managestaff.setBackground(activeColor);
    }//GEN-LAST:event_managestaffMouseEntered

    private void managestaffMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_managestaffMouseClicked
        resetMenuColors();
        managestaff.setBackground(activeColor);
    }//GEN-LAST:event_managestaffMouseClicked

    private void reportsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_reportsActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_reportsActionPerformed

    private void reportsMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_reportsMouseEntered
        resetMenuColors();
        reports.setBackground(activeColor);
    }//GEN-LAST:event_reportsMouseEntered

    private void reportsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_reportsMouseClicked
        resetMenuColors();
        reports.setBackground(activeColor);
    }//GEN-LAST:event_reportsMouseClicked

    private void ordersActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_ordersActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_ordersActionPerformed

    private void ordersMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_ordersMouseEntered
        resetMenuColors();
        orders.setBackground(activeColor);
    }//GEN-LAST:event_ordersMouseEntered

    private void ordersMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_ordersMouseClicked
        resetMenuColors();
        orders.setBackground(activeColor);
    }//GEN-LAST:event_ordersMouseClicked

    private void productsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_productsActionPerformed
        products pro = null;
          try {
              pro = new products();
          } catch (SQLException ex) {
              Logger.getLogger(managestaff.class.getName()).log(Level.SEVERE, null, ex);
          }
        pro.setVisible(true);
        this.dispose();
    }//GEN-LAST:event_productsActionPerformed

    private void productsMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_productsMouseEntered
        resetMenuColors();
        products.setBackground(activeColor);
    }//GEN-LAST:event_productsMouseEntered

    private void productsMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_productsMouseClicked
        resetMenuColors();
        products.setBackground(activeColor);
    }//GEN-LAST:event_productsMouseClicked

    private void dashboardActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_dashboardActionPerformed

        dashboard db = new dashboard();
        db.setVisible(true);
        this.dispose();
    }//GEN-LAST:event_dashboardActionPerformed

    private void dashboardMouseEntered(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_dashboardMouseEntered
        resetMenuColors();
        dashboard.setBackground(activeColor);
    }//GEN-LAST:event_dashboardMouseEntered

    private void dashboardMouseClicked(java.awt.event.MouseEvent evt) {//GEN-FIRST:event_dashboardMouseClicked
        resetMenuColors();
        dashboard.setBackground(activeColor);
    }//GEN-LAST:event_dashboardMouseClicked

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
            java.util.logging.Logger.getLogger(managestaff.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (InstantiationException ex) {
            java.util.logging.Logger.getLogger(managestaff.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (IllegalAccessException ex) {
            java.util.logging.Logger.getLogger(managestaff.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        } catch (javax.swing.UnsupportedLookAndFeelException ex) {
            java.util.logging.Logger.getLogger(managestaff.class.getName()).log(java.util.logging.Level.SEVERE, null, ex);
        }
        //</editor-fold>
        //</editor-fold>

        /* Create and display the form */
        java.awt.EventQueue.invokeLater(new Runnable() {
            public void run() {
                try {
                    new managestaff().setVisible(true);
                } catch (SQLException ex) {
                    Logger.getLogger(managestaff.class.getName()).log(Level.SEVERE, null, ex);
                }
            }
        });
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton dashboard;
    private javax.swing.JButton jButton1;
    private javax.swing.JButton jButton2;
    private javax.swing.JButton jButton3;
    private javax.swing.JTextField tfFname;
    private javax.swing.JTextField tfLname;
    private javax.swing.JTextField tfEmail;
    private javax.swing.JTextField tfUsername;
    private javax.swing.JPasswordField tfPassword;
    private javax.swing.JComboBox<String> roleCombo;
    private javax.swing.JTextField searchField;
    private javax.swing.JLabel jLabel1;
    private javax.swing.JLabel jLabel2;
    private javax.swing.JPanel jPanel1;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JButton logout;
    private javax.swing.JButton managestaff;
    private javax.swing.JButton orders;
    private javax.swing.JButton products;
    private javax.swing.JButton reports;
    private javax.swing.JTable usertable1;
    // End of variables declaration//GEN-END:variables
}
