package mysystem;

import config.DBConnection;
import config.UserSession;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import javax.swing.JOptionPane;
import org.netbeans.lib.awtextra.AbsoluteConstraints;

/**
 * Edit current user profile. Updates tbl_register and UserSession.
 */
public class EditProfile extends javax.swing.JFrame {

    private javax.swing.JTextField tfFname;
    private javax.swing.JTextField tfLname;
    private javax.swing.JTextField tfEmail;
    private javax.swing.JTextField tfUsername;
    private javax.swing.JPasswordField tfPassword;

    public EditProfile() {
        initComponents();
        if (config.UserSession.email == null || config.UserSession.role == null) {
            new login().setVisible(true);
            this.dispose();
            return;
        }
        setupForm();
    }

    private void setupForm() {
        tfFname = new javax.swing.JTextField(20);
        tfLname = new javax.swing.JTextField(20);
        tfEmail = new javax.swing.JTextField(20);
        tfUsername = new javax.swing.JTextField(20);
        tfPassword = new javax.swing.JPasswordField(20);

        getContentPane().add(new javax.swing.JLabel("First Name:"), new AbsoluteConstraints(20, 20, -1, -1));
        getContentPane().add(tfFname, new AbsoluteConstraints(120, 17, 250, 22));
        getContentPane().add(new javax.swing.JLabel("Last Name:"), new AbsoluteConstraints(20, 52, -1, -1));
        getContentPane().add(tfLname, new AbsoluteConstraints(120, 49, 250, 22));
        getContentPane().add(new javax.swing.JLabel("Email:"), new AbsoluteConstraints(20, 84, -1, -1));
        getContentPane().add(tfEmail, new AbsoluteConstraints(120, 81, 250, 22));
        getContentPane().add(new javax.swing.JLabel("Username:"), new AbsoluteConstraints(20, 116, -1, -1));
        getContentPane().add(tfUsername, new AbsoluteConstraints(120, 113, 250, 22));
        getContentPane().add(new javax.swing.JLabel("New Password (optional):"), new AbsoluteConstraints(20, 148, -1, -1));
        getContentPane().add(tfPassword, new AbsoluteConstraints(160, 145, 210, 22));

        javax.swing.JButton btnSave = new javax.swing.JButton("Save");
        javax.swing.JButton btnCancel = new javax.swing.JButton("Cancel");
        getContentPane().add(btnSave, new AbsoluteConstraints(20, 190, 90, 28));
        getContentPane().add(btnCancel, new AbsoluteConstraints(120, 190, 90, 28));

        loadProfile();
        btnSave.addActionListener(e -> saveProfile());
        btnCancel.addActionListener(e -> { dispose(); });
    }

    private void loadProfile() {
        tfFname.setText(UserSession.fname != null ? UserSession.fname : "");
        tfLname.setText(UserSession.lname != null ? UserSession.lname : "");
        tfEmail.setText(UserSession.email != null ? UserSession.email : "");
        tfUsername.setText(UserSession.username != null ? UserSession.username : "");
        tfPassword.setText("");
    }

    private void saveProfile() {
        String f = tfFname.getText().trim();
        String l = tfLname.getText().trim();
        String em = tfEmail.getText().trim();
        String un = tfUsername.getText().trim();
        String pw = new String(tfPassword.getPassword()).trim();

        if (f.isEmpty() || l.isEmpty() || em.isEmpty() || un.isEmpty()) {
            JOptionPane.showMessageDialog(this, "First name, last name, email and username are required.");
            return;
        }

        if (UserSession.id == 0) {
            JOptionPane.showMessageDialog(this, "Cannot update: invalid session.");
            return;
        }

        try (Connection conn = DBConnection.connectDB()) {
            if (pw.isEmpty()) {
                try (PreparedStatement pst = conn.prepareStatement(
                        "UPDATE tbl_register SET f_name=?, l_name=?, email=?, username=? WHERE id=?")) {
                    pst.setString(1, f);
                    pst.setString(2, l);
                    pst.setString(3, em);
                    pst.setString(4, un);
                    pst.setInt(5, UserSession.id);
                    pst.executeUpdate();
                }
            } else {
                if (pw.length() < 6) {
                    JOptionPane.showMessageDialog(this, "Password must be at least 6 characters.");
                    return;
                }
                try (PreparedStatement pst = conn.prepareStatement(
                        "UPDATE tbl_register SET f_name=?, l_name=?, email=?, username=?, password=? WHERE id=?")) {
                    pst.setString(1, f);
                    pst.setString(2, l);
                    pst.setString(3, em);
                    pst.setString(4, un);
                    pst.setString(5, pw);
                    pst.setInt(6, UserSession.id);
                    pst.executeUpdate();
                }
            }
            UserSession.fname = f;
            UserSession.lname = l;
            UserSession.email = em;
            UserSession.username = un;
            JOptionPane.showMessageDialog(this, "Profile updated.");
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Update failed: " + ex.getMessage());
        }
    }

    private void initComponents() {
        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Edit Profile");
        getContentPane().setLayout(new org.netbeans.lib.awtextra.AbsoluteLayout());
        setBounds(100, 100, 420, 260);
        setLocationRelativeTo(null);
    }
}
