package UI;



import session.SessionManager;
import session.SessionManager.Role;
import util.DBConnection;
import javafx.animation.*;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.*;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.sql.*;

/**
 * Login screen for AutoCare Pro.
 *
 * ACCESS RULES:
 *   ADMIN  → full access to every module (CRUD + all data)
 *   USER   → read-only view of their own appointments and invoices only
 */
public class LoginScreen {

    private final Stage stage;

    // Form controls
    private TextField     usernameField;
    private PasswordField passwordField;
    private Label         errorLabel;
    private Button        loginBtn;
    private ProgressIndicator spinner;

    public LoginScreen(Stage stage) {
        this.stage = stage;
    }

    public Scene buildScene() {
        // ── Root ─────────────────────────────────────────────────────────────
        StackPane root = new StackPane();
        root.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        // ── Animated background circles ───────────────────────────────────────
        Pane bgLayer = buildAnimatedBackground();
        root.getChildren().add(bgLayer);

        // ── Main card ────────────────────────────────────────────────────────
        VBox card = buildLoginCard();
        StackPane.setAlignment(card, Pos.CENTER);
        root.getChildren().add(card);

        Scene scene = new Scene(root, 1280, 800);
        scene.setFill(Color.web(StyleKit.BG_DARK));
        scene.getStylesheets().add("data:text/css," + StyleKit.BASE_CSS.replace(" ", "%20"));
        return scene;
    }

    // ── Login card ───────────────────────────────────────────────────────────

    private VBox buildLoginCard() {
        VBox card = new VBox(0);
        card.setAlignment(Pos.TOP_CENTER);
        card.setPrefWidth(440);
        card.setMaxWidth(440);
        card.setStyle(
                "-fx-background-color: " + StyleKit.BG_PANEL + "; " +
                        "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                        "-fx-border-radius: 12; -fx-background-radius: 12;");

        DropShadow shadow = new DropShadow(40, Color.web("#000000", 0.6));
        card.setEffect(shadow);

        // ── Header strip ─────────────────────────────────────────────────────
        VBox header = new VBox(6);
        header.setAlignment(Pos.CENTER);
        header.setPadding(new Insets(36, 36, 28, 36));
        header.setStyle(
                "-fx-background-color: linear-gradient(to bottom, #0D2137, " + StyleKit.BG_PANEL + "); " +
                        "-fx-background-radius: 12 12 0 0;");

        Label logo = new Label("🚘");
        logo.setFont(Font.font(52));

        Label appName = new Label("AutoCare Pro");
        appName.setFont(Font.font("Segoe UI", FontWeight.BOLD, 26));
        appName.setTextFill(Color.web(StyleKit.ACCENT));

        Label subtitle = new Label("Vehicle Services & Maintenance Management");
        subtitle.setFont(Font.font("Segoe UI", 12));
        subtitle.setTextFill(Color.web(StyleKit.TEXT_SEC));

        header.getChildren().addAll(logo, appName, subtitle);

        // ── Form body ─────────────────────────────────────────────────────────
        VBox body = new VBox(18);
        body.setPadding(new Insets(28, 36, 36, 36));

        Label signInLbl = new Label("Sign In");
        signInLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 18));
        signInLbl.setTextFill(Color.web(StyleKit.TEXT_PRI));

        // Username
        VBox usernameBox = new VBox(6);
        Label userLbl = new Label("Username");
        userLbl.setFont(Font.font("Segoe UI", 12));
        userLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        usernameField = new TextField();
        usernameField.setPromptText("Enter your username");
        usernameField.setPrefHeight(40);
        usernameField.setStyle(
                "-fx-background-color: " + StyleKit.BG_DARK + "; " +
                        "-fx-text-fill: " + StyleKit.TEXT_PRI + "; " +
                        "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                        "-fx-border-radius: 6; -fx-background-radius: 6; " +
                        "-fx-padding: 0 12 0 12; -fx-font-size: 14px; -fx-prompt-text-fill: " + StyleKit.TEXT_SEC + ";");
        usernameBox.getChildren().addAll(userLbl, usernameField);

        // Password
        VBox passwordBox = new VBox(6);
        Label passLbl = new Label("Password");
        passLbl.setFont(Font.font("Segoe UI", 12));
        passLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        passwordField = new PasswordField();
        passwordField.setPromptText("Enter your password");
        passwordField.setPrefHeight(40);
        passwordField.setStyle(
                "-fx-background-color: " + StyleKit.BG_DARK + "; " +
                        "-fx-text-fill: " + StyleKit.TEXT_PRI + "; " +
                        "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                        "-fx-border-radius: 6; -fx-background-radius: 6; " +
                        "-fx-padding: 0 12 0 12; -fx-font-size: 14px; -fx-prompt-text-fill: " + StyleKit.TEXT_SEC + ";");
        passwordBox.getChildren().addAll(passLbl, passwordField);

        // Error label
        errorLabel = new Label("");
        errorLabel.setFont(Font.font("Segoe UI", 12));
        errorLabel.setTextFill(Color.web(StyleKit.DANGER));
        errorLabel.setVisible(false);
        errorLabel.setWrapText(true);

        // Login button + spinner
        loginBtn = new Button("Sign In");
        loginBtn.setPrefWidth(Double.MAX_VALUE);
        loginBtn.setPrefHeight(42);
        loginBtn.setStyle(
                "-fx-background-color: " + StyleKit.ACCENT + "; -fx-text-fill: " + StyleKit.BG_DARK + "; " +
                        "-fx-font-size: 14px; -fx-font-weight: bold; -fx-background-radius: 6; -fx-cursor: hand;");
        loginBtn.setOnAction(e -> attemptLogin());

        spinner = new ProgressIndicator();
        spinner.setMaxSize(22, 22);
        spinner.setStyle("-fx-accent: " + StyleKit.ACCENT + ";");
        spinner.setVisible(false);

        StackPane btnStack = new StackPane(loginBtn, spinner);

        // Enter key on password field
        passwordField.setOnAction(e -> attemptLogin());
        usernameField.setOnAction(e -> passwordField.requestFocus());

        // Role hint banner
        HBox hint = buildRoleHint();

        body.getChildren().addAll(
                signInLbl, usernameBox, passwordBox, errorLabel, btnStack, hint
        );

        card.getChildren().addAll(header, body);
        return card;
    }

    private HBox buildRoleHint() {
        HBox hint = new HBox(20);
        hint.setAlignment(Pos.CENTER);
        hint.setPadding(new Insets(14, 0, 0, 0));
        hint.setStyle(
                "-fx-background-color: " + StyleKit.BG_DARK + "; " +
                        "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                        "-fx-border-radius: 6; -fx-background-radius: 6;");

        VBox adminBox = new VBox(3);
        adminBox.setAlignment(Pos.CENTER);
        Label adminIcon = new Label("🔑");
        Label adminLbl  = new Label("Admin");
        adminLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        adminLbl.setTextFill(Color.web(StyleKit.ACCENT));
        Label adminDesc = new Label("Full access");
        adminDesc.setFont(Font.font("Segoe UI", 10));
        adminDesc.setTextFill(Color.web(StyleKit.TEXT_SEC));
        adminBox.getChildren().addAll(adminIcon, adminLbl, adminDesc);

        Label divider = new Label("│");
        divider.setTextFill(Color.web(StyleKit.BORDER_CLR));

        VBox userBox = new VBox(3);
        userBox.setAlignment(Pos.CENTER);
        Label userIcon = new Label("👤");
        Label userLbl  = new Label("Customer");
        userLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        userLbl.setTextFill(Color.web(StyleKit.ACCENT2));
        Label userDesc = new Label("View own data only");
        userDesc.setFont(Font.font("Segoe UI", 10));
        userDesc.setTextFill(Color.web(StyleKit.TEXT_SEC));
        userBox.getChildren().addAll(userIcon, userLbl, userDesc);

        hint.getChildren().addAll(adminBox, divider, userBox);
        hint.setPadding(new Insets(12, 20, 12, 20));
        return hint;
    }

    // ── Login logic ───────────────────────────────────────────────────────────

    private void attemptLogin() {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        errorLabel.setVisible(false);

        if (username.isEmpty() || password.isEmpty()) {
            showError("Please enter both username and password.");
            return;
        }

        loginBtn.setDisable(true);
        spinner.setVisible(true);

        // Run DB check off the FX thread
        new Thread(() -> {
            try {
                Thread.sleep(600); // small UX delay for the spinner to show
                AuthResult result = checkCredentials(username, password);
                Platform.runLater(() -> {
                    spinner.setVisible(false);
                    loginBtn.setDisable(false);
                    if (result.success) {
                        SessionManager.getInstance().login(username, result.role, result.customerId);
                        openMainApp();
                    } else {
                        showError("Invalid username or password.");
                        passwordField.clear();
                        shakeCard();
                    }
                });
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }).start();
    }

    private AuthResult checkCredentials(String username, String password) {
        String sql = "SELECT u.UserID, u.Role, u.CustomerID " +
                "FROM APP_USER u " +
                "WHERE u.Username = ? AND u.Password = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);   // In production: use hashed passwords
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String roleStr   = rs.getString("Role");
                    int    custId    = rs.getInt("CustomerID");
                    boolean isAdmin  = "ADMIN".equalsIgnoreCase(roleStr);
                    return new AuthResult(true,
                            isAdmin ? Role.ADMIN : Role.USER,
                            isAdmin ? -1 : custId);
                }
            }
        } catch (SQLException ex) {
            System.err.println("Login DB error: " + ex.getMessage());
        }
        return new AuthResult(false, null, -1);
    }

    private void openMainApp() {
        MainWindow mainWindow = new MainWindow(stage);
        Scene scene = mainWindow.buildScene();
        stage.setScene(scene);
        stage.setTitle("AutoCare Pro – " +
                (SessionManager.getInstance().isAdmin() ? "Admin" : "Customer") +
                " — " + SessionManager.getInstance().getUsername());
    }

    // ── Animated background ───────────────────────────────────────────────────

    private Pane buildAnimatedBackground() {
        Pane pane = new Pane();
        pane.setPrefSize(1280, 800);

        String[] colors = {
                StyleKit.ACCENT  + "18",
                StyleKit.ACCENT2 + "12",
                StyleKit.PURPLE  + "10",
                StyleKit.ACCENT  + "0A"
        };
        double[] sizes   = {300, 220, 180, 260};
        double[] startX  = {-80, 900, 600, 200};
        double[] startY  = {-60, -80, 500, 400};

        for (int i = 0; i < 4; i++) {
            Circle c = new Circle(sizes[i] / 2);
            c.setFill(Color.web(colors[i]));
            c.setLayoutX(startX[i]);
            c.setLayoutY(startY[i]);

            TranslateTransition tt = new TranslateTransition(
                    Duration.seconds(8 + i * 2), c);
            tt.setByX(60 + i * 20);
            tt.setByY(40 + i * 15);
            tt.setAutoReverse(true);
            tt.setCycleCount(Animation.INDEFINITE);
            tt.play();
            pane.getChildren().add(c);
        }
        return pane;
    }

    // ── Shake animation on bad login ─────────────────────────────────────────

    private void shakeCard() {
        TranslateTransition shake = new TranslateTransition(Duration.millis(50), loginBtn);
        shake.setFromX(0); shake.setToX(10);
        shake.setCycleCount(6);
        shake.setAutoReverse(true);
        shake.play();
    }

    private void showError(String msg) {
        errorLabel.setText("⚠  " + msg);
        errorLabel.setVisible(true);
    }

    // ── Inner result class ────────────────────────────────────────────────────

    private record AuthResult(boolean success, Role role, int customerId) {}
}
