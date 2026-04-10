package config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;


public class DBConnection {

    /** Path to DB file: use project root so it works from IDE and from run folder */
    private static String getDbPath() {
        String base = System.getProperty("user.dir");
        if (base != null && (base.endsWith("build") || base.endsWith("build\\classes") || base.endsWith("dist"))) {
            base = new java.io.File(base).getParent();
        }
        return (base != null ? base : ".") + java.io.File.separator + "user.db";
    }

    public static Connection connectDB() {
        try {
            Class.forName("org.sqlite.JDBC");
            String path = getDbPath();
            Connection conn = DriverManager.getConnection("jdbc:sqlite:" + path);

            // Reduce "database is locked" errors when two actions run close together
            try (java.sql.Statement st = conn.createStatement()) {
                st.execute("PRAGMA busy_timeout = 5000");      // wait up to 5s for locks
                st.execute("PRAGMA journal_mode = WAL");       // better concurrent write behaviour
            } catch (SQLException ignore) {
                // If PRAGMAs fail, still return a working connection
            }

            return conn;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    /** Creates tbl_register if not exists (includes role column). */
    public static void ensureRegisterTable(Connection conn) {
        if (conn == null) return;
        try (PreparedStatement pst = conn.prepareStatement(
                "CREATE TABLE IF NOT EXISTS tbl_register (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "f_name TEXT NOT NULL, l_name TEXT NOT NULL, email TEXT NOT NULL, " +
                "username TEXT NOT NULL, password TEXT NOT NULL, role TEXT DEFAULT 'CUSTOMER')")) {
            pst.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void ensureRegisterSchema(Connection conn) {
        if (conn == null) return;
        boolean hasId = false;
        boolean hasRole = false;
        try (PreparedStatement pst = conn.prepareStatement("PRAGMA table_info(tbl_register)");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                String name = rs.getString("name");
                if (name != null) {
                    if (name.equalsIgnoreCase("id")) hasId = true;
                    if (name.equalsIgnoreCase("role")) hasRole = true;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        if (!hasId) {
            try (PreparedStatement create = conn.prepareStatement(
                    "CREATE TABLE IF NOT EXISTS tbl_register_new (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "f_name TEXT NOT NULL, l_name TEXT NOT NULL, email TEXT NOT NULL, " +
                    "username TEXT NOT NULL, password TEXT NOT NULL, role TEXT DEFAULT 'CUSTOMER')")) {
                create.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            try (PreparedStatement copy = conn.prepareStatement(
                    "INSERT INTO tbl_register_new(f_name, l_name, email, username, password, role) " +
                    "SELECT f_name, l_name, email, username, password, COALESCE(role,'CUSTOMER') FROM tbl_register")) {
                copy.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            try (PreparedStatement drop = conn.prepareStatement("DROP TABLE IF EXISTS tbl_register")) {
                drop.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
            try (PreparedStatement rename = conn.prepareStatement("ALTER TABLE tbl_register_new RENAME TO tbl_register")) {
                rename.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        } else if (!hasRole) {
            try (PreparedStatement addRole = conn.prepareStatement("ALTER TABLE tbl_register ADD COLUMN role TEXT DEFAULT 'CUSTOMER'")) {
                addRole.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

    public void addRecord(String sql, Object... values) {
    try (Connection conn = connectDB();
         PreparedStatement pstmt = conn.prepareStatement(sql)) {

        for (int i = 0; i < values.length; i++) {
            pstmt.setObject(i + 1, values[i]);
        }

        pstmt.executeUpdate();
        System.out.println("Record added successfully!");
    } catch (SQLException e) {
        System.out.println("Error adding record: " + e.getMessage());
    }
}
    
    public String authenticate(String sql, Object... values) {
    try (Connection conn = connectDB();
         PreparedStatement pstmt = conn.prepareStatement(sql)) {

        for (int i = 0; i < values.length; i++) {
            pstmt.setObject(i + 1, values[i]);
        }

        try (ResultSet rs = pstmt.executeQuery()) {
            if (rs.next()) {
                return rs.getString("role");
            }
        }
    } catch (SQLException e) {
        System.out.println("Login Error: " + e.getMessage());
    }
    return null;
}
    
    
public void displayData(String sql, javax.swing.JTable table) {
    try (Connection conn = connectDB();
         PreparedStatement pstmt = conn.prepareStatement(sql);
         ResultSet rs = pstmt.executeQuery()) {
        table.setModel(rsToTableModel(rs));
    } catch (SQLException e) {
        System.out.println("Error displaying data: " + e.getMessage());
    }
}

public static javax.swing.table.DefaultTableModel rsToTableModel(ResultSet rs) throws SQLException {
    java.sql.ResultSetMetaData meta = rs.getMetaData();
    int colCount = meta.getColumnCount();
    javax.swing.table.DefaultTableModel model = new javax.swing.table.DefaultTableModel();
    for (int i = 1; i <= colCount; i++) {
        model.addColumn(meta.getColumnLabel(i));
    }
    while (rs.next()) {
        Object[] row = new Object[colCount];
        for (int i = 1; i <= colCount; i++) {
            row[i - 1] = rs.getObject(i);
        }
        model.addRow(row);
    }
    return model;
}

public static void ensureTransactionsTable(Connection conn) {
    if (conn == null) return;
    try (PreparedStatement pst = conn.prepareStatement(
            "CREATE TABLE IF NOT EXISTS transactions (" +
            "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
            "user_email TEXT NOT NULL, " +
            "product TEXT NOT NULL, " +
            "quantity INTEGER NOT NULL, " +
            "unit_price REAL NOT NULL, " +
            "total REAL NOT NULL, " +
            "created_at TEXT DEFAULT CURRENT_TIMESTAMP, " +
            "location TEXT)")) {
        pst.executeUpdate();
    } catch (SQLException e) {
        e.printStackTrace();
    }
}

public static void ensureTransactionsSchema(Connection conn) {
    if (conn == null) return;
    boolean hasLocation = false;
    try (PreparedStatement pst = conn.prepareStatement("PRAGMA table_info(transactions)");
         ResultSet rs = pst.executeQuery()) {
        while (rs.next()) {
            String name = rs.getString("name");
            if ("location".equalsIgnoreCase(name)) {
                hasLocation = true;
                break;
            }
        }
    } catch (SQLException e) {
        e.printStackTrace();
    }
    if (!hasLocation) {
        try (PreparedStatement addCol = conn.prepareStatement("ALTER TABLE transactions ADD COLUMN location TEXT")) {
            addCol.executeUpdate();
        } catch (SQLException e) {
            // If ALTER fails (e.g. older SQLite), log but don't crash app
            e.printStackTrace();
        }
    }
}

    /** Creates products table (master list for cakeshop) if not exists. */
    public static void ensureProductsTable(Connection conn) {
        if (conn == null) return;
        try (PreparedStatement pst = conn.prepareStatement(
                "CREATE TABLE IF NOT EXISTS products (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT NOT NULL, " +
                "description TEXT, " +
                "unit_price REAL NOT NULL DEFAULT 0)")) {
            pst.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        ensureProductsSchema(conn);
    }

    /** Adds image_path column to products if missing. */
    public static void ensureProductsSchema(Connection conn) {
        if (conn == null) return;
        boolean hasImagePath = false;
        try (PreparedStatement pst = conn.prepareStatement("PRAGMA table_info(products)");
             ResultSet rs = pst.executeQuery()) {
            while (rs.next()) {
                if ("image_path".equalsIgnoreCase(rs.getString("name"))) {
                    hasImagePath = true;
                    break;
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        if (!hasImagePath) {
            try (PreparedStatement add = conn.prepareStatement("ALTER TABLE products ADD COLUMN image_path TEXT")) {
                add.executeUpdate();
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }
    }

}