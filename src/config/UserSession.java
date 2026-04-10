
package config;

public class UserSession {
    
      public static int id;
    public static String fname;
    public static String lname;
    public static String email;
    public static String username;
    public static String role;

    public static void clear() {
        id = 0;
        fname = null;
        lname = null;
        email = null;
        username = null;
        role = null;
    }
    
}
