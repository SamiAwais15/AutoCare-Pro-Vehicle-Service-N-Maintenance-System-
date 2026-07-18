package session;


public class SessionManager {

    public enum Role { ADMIN, USER }

    private static SessionManager instance;

    private String username;
    private Role   role;
    private int    customerId;   // only relevant when role == USER

    private SessionManager() {}

    public static SessionManager getInstance() {
        if (instance == null) instance = new SessionManager();
        return instance;
    }

    // ── Setters ──────────────────────────────────────────────────────────────

    public void login(String username, Role role, int customerId) {
        this.username   = username;
        this.role       = role;
        this.customerId = customerId;
    }

    public void logout() {
        this.username   = null;
        this.role       = null;
        this.customerId = -1;
    }

    // ── Getters ──────────────────────────────────────────────────────────────

    public boolean isLoggedIn()  { return username != null; }
    public boolean isAdmin()     { return role == Role.ADMIN; }
    public String  getUsername() { return username; }
    public Role    getRole()     { return role; }
    public int     getCustomerId() { return customerId; }
}
