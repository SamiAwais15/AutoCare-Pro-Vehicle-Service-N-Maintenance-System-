package UI;



import session.SessionManager;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Main application window with sidebar navigation.
 * Admin sees all menu items; Users see only Appointments and Invoices (read-only).
 */
public class MainWindow {

    private final Stage stage;
    private final SessionManager session = SessionManager.getInstance();

    private BorderPane root;
    private StackPane  contentArea;
    private Label      statusLabel;
    private ToggleGroup navGroup;

    // Content panels (lazy-initialized)
    private DashBoardPanel    dashboardPanel;
    private CustomerPanel     customerPanel;
    private VehiclePanel      vehiclePanel;
    private MechanicPanel     mechanicPanel;
    private AppointmentPanel  appointmentPanel;
    private ServicePanel      servicePanel;
    private InventoryPanel    inventoryPanel;
    private InvoicePanel      invoicePanel;
    private DBObjectsPanel    dbObjectsPanel;

    public MainWindow(Stage stage) {
        this.stage = stage;
    }

    public Scene buildScene() {
        root = new BorderPane();
        root.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        root.setTop(buildTopBar());
        root.setLeft(buildSideBar());
        root.setCenter(buildContentArea());
        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root, 1280, 800);
        scene.getStylesheets().add("data:text/css," + StyleKit.BASE_CSS.replace(" ", "%20"));

        // Navigate to first available page
        if (session.isAdmin()) navigateTo("dashboard");
        else                   navigateTo("appointments");

        return scene;
    }

    // ── Top Bar ───────────────────────────────────────────────────────────────

    private HBox buildTopBar() {
        HBox bar = new HBox();
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 18, 0, 18));
        bar.setPrefHeight(54);
        bar.setSpacing(14);
        bar.setStyle(
                "-fx-background-color: " + StyleKit.BG_PANEL + "; " +
                        "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                        "-fx-border-width: 0 0 1 0;");

        // Logo
        Label logo = new Label("🚘");
        logo.setFont(Font.font(26));

        Label appName = new Label("AutoCare Pro");
        appName.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        appName.setTextFill(Color.web(StyleKit.ACCENT));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Role badge
        boolean admin = session.isAdmin();
        Label roleBadge = new Label(admin ? " 🔑 ADMIN " : " 👤 CUSTOMER ");
        roleBadge.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        roleBadge.setTextFill(admin ? Color.web(StyleKit.BG_DARK) : Color.web(StyleKit.BG_DARK));
        roleBadge.setStyle("-fx-background-color: " + (admin ? StyleKit.ACCENT : StyleKit.ACCENT2) + "; " +
                "-fx-background-radius: 10; -fx-padding: 3 8 3 8;");

        Label userLbl = new Label(session.getUsername());
        userLbl.setFont(Font.font("Segoe UI", 13));
        userLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));

        Button logoutBtn = new Button("Logout");
        logoutBtn.setStyle(
                "-fx-background-color: transparent; -fx-text-fill: " + StyleKit.TEXT_SEC + "; " +
                        "-fx-border-color: " + StyleKit.BORDER_CLR + "; -fx-border-radius: 4; " +
                        "-fx-background-radius: 4; -fx-cursor: hand; -fx-padding: 4 12 4 12;");
        logoutBtn.setOnAction(e -> logout());

        bar.getChildren().addAll(logo, appName, spacer,
                roleBadge, userLbl, logoutBtn);
        return bar;
    }

    // ── Sidebar ───────────────────────────────────────────────────────────────

    private VBox buildSideBar() {
        VBox sidebar = new VBox(2);
        sidebar.setPrefWidth(210);
        sidebar.setPadding(new Insets(16, 0, 16, 0));
        sidebar.setStyle(
                "-fx-background-color: " + StyleKit.BG_PANEL + "; " +
                        "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                        "-fx-border-width: 0 1 0 0;");

        navGroup = new ToggleGroup();

        if (session.isAdmin()) {
            // Admin sees everything
            sidebar.getChildren().addAll(
                    sideNavSection("MAIN"),
                    navBtn("🏠", "Dashboard",       "dashboard"),
                    sideNavSection("MANAGEMENT"),
                    navBtn("👥", "Customers",        "customers"),
                    navBtn("🚗", "Vehicles",         "vehicles"),
                    navBtn("🔧", "Mechanics",        "mechanics"),
                    sideNavSection("OPERATIONS"),
                    navBtn("📅", "Appointments",     "appointments"),
                    navBtn("📋", "Service Records",  "services"),
                    navBtn("📦", "Inventory",        "inventory"),
                    navBtn("🧾", "Invoices",         "invoices"),
                    sideNavSection("SYSTEM"),
                    navBtn("🗄", "DB Objects",       "dbobjects")
            );
        } else {
            // Users see only their own data
            sidebar.getChildren().addAll(
                    sideNavSection("MY ACCOUNT"),
                    navBtn("📅", "My Appointments",  "appointments"),
                    navBtn("🧾", "My Invoices",      "invoices")
            );
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        // DB status dot
        HBox dbStatus = new HBox(8);
        dbStatus.setPadding(new Insets(8, 16, 8, 16));
        dbStatus.setAlignment(Pos.CENTER_LEFT);
        Label dot = new Label("●");
        dot.setFont(Font.font(9));
        dot.setTextFill(Color.web(StyleKit.ACCENT2));
        Label dbLbl = new Label("Oracle DB");
        dbLbl.setFont(Font.font("Segoe UI", 11));
        dbLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        dbStatus.getChildren().addAll(dot, dbLbl);

        sidebar.getChildren().addAll(spacer, dbStatus);
        return sidebar;
    }

    private Label sideNavSection(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 10));
        l.setTextFill(Color.web(StyleKit.TEXT_SEC));
        l.setPadding(new Insets(14, 18, 4, 18));
        return l;
    }

    private ToggleButton navBtn(String icon, String label, String key) {
        ToggleButton btn = new ToggleButton(icon + "  " + label);
        btn.setToggleGroup(navGroup);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.CENTER_LEFT);
        btn.setPadding(new Insets(10, 18, 10, 18));
        btn.setFont(Font.font("Segoe UI", 13));
        applyNavStyle(btn, false);
        btn.setUserData(key);

        btn.selectedProperty().addListener((obs, oldVal, selected) -> {
            applyNavStyle(btn, selected);
            if (selected) navigateTo(key);
        });

        btn.setOnMouseEntered(e -> {
            if (!btn.isSelected())
                btn.setStyle("-fx-background-color: " + StyleKit.BG_CARD + "; " +
                        "-fx-text-fill: " + StyleKit.TEXT_PRI + "; -fx-background-radius: 0; " +
                        "-fx-cursor: hand;");
        });
        btn.setOnMouseExited(e -> {
            if (!btn.isSelected()) applyNavStyle(btn, false);
        });

        return btn;
    }

    private void applyNavStyle(ToggleButton btn, boolean selected) {
        if (selected) {
            btn.setStyle(
                    "-fx-background-color: #162032; " +
                            "-fx-text-fill: " + StyleKit.ACCENT + "; " +
                            "-fx-background-radius: 0; -fx-cursor: hand; " +
                            "-fx-border-color: " + StyleKit.ACCENT + "; " +
                            "-fx-border-width: 0 0 0 3;");
        } else {
            btn.setStyle(
                    "-fx-background-color: transparent; " +
                            "-fx-text-fill: " + StyleKit.TEXT_SEC + "; " +
                            "-fx-background-radius: 0; -fx-cursor: hand;");
        }
    }

    // ── Content area ─────────────────────────────────────────────────────────

    private StackPane buildContentArea() {
        contentArea = new StackPane();
        contentArea.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        return contentArea;
    }

    // ── Status bar ────────────────────────────────────────────────────────────

    private HBox buildStatusBar() {
        HBox bar = new HBox();
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(0, 16, 0, 16));
        bar.setPrefHeight(26);
        bar.setStyle(
                "-fx-background-color: " + StyleKit.BG_PANEL + "; " +
                        "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                        "-fx-border-width: 1 0 0 0;");

        statusLabel = new Label("  Ready");
        statusLabel.setFont(Font.font("Segoe UI", 11));
        statusLabel.setTextFill(Color.web(StyleKit.TEXT_SEC));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label ver = new Label("AutoCare Pro v2.0 (JavaFX)  ");
        ver.setFont(Font.font("Segoe UI", 11));
        ver.setTextFill(Color.web(StyleKit.TEXT_SEC));

        bar.getChildren().addAll(statusLabel, spacer, ver);
        return bar;
    }

    // ── Navigation ────────────────────────────────────────────────────────────

    public void navigateTo(String key) {
        // Security guard: block Users from admin-only pages
        if (!session.isAdmin()) {
            if (!key.equals("appointments") && !key.equals("invoices")) {
                setStatus("Access denied – insufficient permissions.");
                return;
            }
        }

        // Select matching nav button
        if (navGroup != null) {
            navGroup.getToggles().stream()
                    .filter(t -> key.equals(t.getUserData()))
                    .findFirst()
                    .ifPresent(t -> t.setSelected(true));
        }

        // Build panel on first visit
        switch (key) {
            case "dashboard" -> {
                if (dashboardPanel == null) dashboardPanel = new DashBoardPanel(this);
                show(dashboardPanel.getRoot());
                dashboardPanel.refresh();
            }
            case "customers" -> {
                if (customerPanel == null) customerPanel = new CustomerPanel(this);
                show(customerPanel.getRoot());
                customerPanel.refresh();
            }
            case "vehicles" -> {
                if (vehiclePanel == null) vehiclePanel = new VehiclePanel(this);
                show(vehiclePanel.getRoot());
                vehiclePanel.refresh();
            }
            case "mechanics" -> {
                if (mechanicPanel == null) mechanicPanel = new MechanicPanel(this);
                show(mechanicPanel.getRoot());
                mechanicPanel.refresh();
            }
            case "appointments" -> {
                if (appointmentPanel == null) appointmentPanel = new AppointmentPanel(this);
                show(appointmentPanel.getRoot());
                appointmentPanel.refresh();
            }
            case "services" -> {
                if (servicePanel == null) servicePanel = new ServicePanel(this);
                show(servicePanel.getRoot());
                servicePanel.refresh();
            }
            case "inventory" -> {
                if (inventoryPanel == null) inventoryPanel = new InventoryPanel(this);
                show(inventoryPanel.getRoot());
                inventoryPanel.refresh();
            }
            case "invoices" -> {
                if (invoicePanel == null) invoicePanel = new InvoicePanel(this);
                show(invoicePanel.getRoot());
                invoicePanel.refresh();
            }
            case "dbobjects" -> {
                if (dbObjectsPanel == null) dbObjectsPanel = new DBObjectsPanel(this);
                show(dbObjectsPanel.getRoot());
                dbObjectsPanel.refresh();
            }
        }
    }

    private void show(javafx.scene.Node node) {
        contentArea.getChildren().setAll(node);
        // Fade-in animation
        FadeTransition ft = new FadeTransition(Duration.millis(180), node);
        ft.setFromValue(0.5);
        ft.setToValue(1.0);
        ft.play();
    }

    public void setStatus(String msg) {
        Platform.runLater(() -> statusLabel.setText("  " + msg));
    }

    private void logout() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to log out?",
                ButtonType.YES, ButtonType.NO);
        confirm.setTitle("Logout");
        confirm.setHeaderText(null);
        confirm.getDialogPane().setStyle(
                "-fx-background-color: " + StyleKit.BG_PANEL + ";");
        confirm.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                SessionManager.getInstance().logout();
                LoginScreen loginScreen = new LoginScreen(stage);
                stage.setScene(loginScreen.buildScene());
                stage.setTitle("AutoCare Pro – Login");
            }
        });
    }
}