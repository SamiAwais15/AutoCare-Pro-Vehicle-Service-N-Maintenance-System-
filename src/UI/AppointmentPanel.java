package UI;


import session.SessionManager;
import util.DBConnection;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;

import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;


public class AppointmentPanel {

    private final MainWindow     mainWindow;
    private final SessionManager session = SessionManager.getInstance();

    // Table
    private TableView<ObservableList<String>> table;
    private ObservableList<ObservableList<String>> tableData;

    // Filter
    private ComboBox<String> filterStatus;

    // Form (admin only)
    private TextField    fDate, fTime;
    private ComboBox<String> fStatus;
    private ComboBox<String> fCustomer;
    private ComboBox<String> fVehicle;
    private int editingId = -1;

    // Customer/vehicle IDs for combos
    private java.util.List<Integer> customerIds = new java.util.ArrayList<>();
    private java.util.List<Integer> vehicleIds  = new java.util.ArrayList<>();

    private BorderPane root;

    public AppointmentPanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getRoot() { return root; }

    private void build() {
        root = new BorderPane();
        root.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        // Header
        HBox header = StyleKit.pageHeader(session.isAdmin() ? "Appointment Scheduling" : "My Appointments");
        HBox rightH = new HBox(8);
        rightH.setAlignment(Pos.CENTER_RIGHT);
        Label fl = new Label("Filter:");
        fl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        filterStatus = StyleKit.darkCombo("All", "Scheduled", "In Progress", "Completed", "Cancelled");
        filterStatus.setOnAction(e -> refresh());
        rightH.getChildren().addAll(fl, filterStatus);
        header.getChildren().add(rightH);
        root.setTop(header);

        // Body layout
        if (session.isAdmin()) {
            SplitPane split = new SplitPane(buildTableSection(), buildFormSection());
            split.setDividerPositions(0.62);
            split.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
            root.setCenter(split);
        } else {
            root.setCenter(buildTableSection());
            // Read-only info banner
            HBox banner = new HBox(8);
            banner.setAlignment(Pos.CENTER_LEFT);
            banner.setPadding(new Insets(8, 24, 8, 24));
            banner.setStyle("-fx-background-color: #0D2137;");
            Label ico = new Label("ℹ");
            ico.setTextFill(Color.web(StyleKit.ACCENT));
            Label msg = new Label("You are in view-only mode. Contact an administrator to make changes.");
            msg.setFont(Font.font("Segoe UI", 12));
            msg.setTextFill(Color.web(StyleKit.TEXT_SEC));
            banner.getChildren().addAll(ico, msg);
            root.setBottom(banner);
        }
    }

    // ── Table section ─────────────────────────────────────────────────────────

    private VBox buildTableSection() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(0, 12, 16, 24));
        panel.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        String[] cols = {"ID", "Date", "Time", "Customer", "Vehicle", "Status", "Booked On"};
        table = buildTable(cols);
        VBox.setVgrow(table, Priority.ALWAYS);

        panel.getChildren().add(table);

        // Admin action buttons
        if (session.isAdmin()) {
            HBox btnRow = new HBox(8);
            btnRow.setPadding(new Insets(4, 0, 0, 0));
            Button complete = StyleKit.accentBtn("✓ Mark Completed");
            Button cancel   = StyleKit.outlineBtn("✕ Cancel Appt");
            Button del      = StyleKit.dangerBtn("🗑 Delete");
            complete.setOnAction(e -> updateStatus("Completed"));
            cancel.setOnAction(e   -> updateStatus("Cancelled"));
            del.setOnAction(e      -> deleteSelected());
            btnRow.getChildren().addAll(complete, cancel, del);
            panel.getChildren().add(btnRow);
        }
        return panel;
    }

    // ── Form section (admin only) ─────────────────────────────────────────────

    private VBox buildFormSection() {
        VBox panel = StyleKit.formPanel("Appointment Details");
        panel.setPrefWidth(300);

        fDate = StyleKit.darkField();
        fDate.setText(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        fTime = StyleKit.darkField();
        fTime.setText("09:00 AM");
        fStatus   = StyleKit.darkCombo("Scheduled", "In Progress", "Completed", "Cancelled");
        fCustomer = new ComboBox<>();
        styleCombo(fCustomer);
        fCustomer.setMaxWidth(Double.MAX_VALUE);
        fCustomer.setOnAction(e -> loadVehiclesByCustomer());
        fVehicle = new ComboBox<>();
        styleCombo(fVehicle);
        fVehicle.setMaxWidth(Double.MAX_VALUE);

        panel.getChildren().addAll(
                StyleKit.formRow("Date (yyyy-MM-dd) *", fDate),
                StyleKit.formRow("Time *",              fTime),
                StyleKit.formRow("Status",              fStatus),
                StyleKit.formRow("Customer *",          fCustomer),
                StyleKit.formRow("Vehicle *",           fVehicle)
        );

        HBox btnRow = new HBox(8);
        Button save = StyleKit.accentBtn("Save");
        Button clr  = StyleKit.outlineBtn("Clear");
        save.setOnAction(e -> saveAppointment());
        clr.setOnAction(e  -> clearForm());
        btnRow.getChildren().addAll(save, clr);
        panel.getChildren().add(btnRow);

        // Select in table → populate form
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (row != null) populateFormFromRow(row);
        });

        return panel;
    }

    // ── Refresh / data loading ────────────────────────────────────────────────

    public void refresh() {
        if (session.isAdmin()) loadCustomerCombo();
        String filter = filterStatus.getValue();

        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            String sql = buildQuery(filter);
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                if (!session.isAdmin()) ps.setInt(1, session.getCustomerId());
                ResultSet rs = ps.executeQuery();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                while (rs.next()) {
                    ObservableList<String> row = FXCollections.observableArrayList(
                            String.valueOf(rs.getInt("AppointmentID")),
                            rs.getDate("AppointmentDate") != null
                                    ? sdf.format(rs.getDate("AppointmentDate")) : "",
                            rs.getString("AppointmentTime") != null ? rs.getString("AppointmentTime") : "",
                            rs.getString("CustomerName")    != null ? rs.getString("CustomerName") : "",
                            rs.getString("VehicleInfo")     != null ? rs.getString("VehicleInfo") : "",
                            rs.getString("Status")          != null ? rs.getString("Status") : "",
                            rs.getDate("BookingDate")       != null
                                    ? sdf.format(rs.getDate("BookingDate")) : ""
                    );
                    data.add(row);
                }
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
            Platform.runLater(() -> {
                tableData = data;
                table.setItems(data);
                mainWindow.setStatus("Appointments: " + data.size());
            });
        }).start();
    }

    private String buildQuery(String filter) {
        StringBuilder sb = new StringBuilder(
                "SELECT a.AppointmentID, a.AppointmentDate, a.AppointmentTime, " +
                        "       c.FullName AS CustomerName, " +
                        "       v.LicensePlate || ' ' || v.Make AS VehicleInfo, " +
                        "       a.Status, a.BookingDate " +
                        "FROM APPOINTMENT a " +
                        "JOIN CUSTOMER c ON a.CustomerID = c.CustomerID " +
                        "JOIN VEHICLE  v ON a.VehicleID  = v.VehicleID " +
                        "WHERE 1=1 ");
        if (!session.isAdmin())
            sb.append("AND a.CustomerID = ? ");
        if (filter != null && !filter.equals("All"))
            sb.append("AND a.Status = '").append(filter).append("' ");
        sb.append("ORDER BY a.AppointmentDate DESC");
        return sb.toString();
    }

    private void loadCustomerCombo() {
        new Thread(() -> {
            java.util.List<String> names = new java.util.ArrayList<>();
            java.util.List<Integer> ids  = new java.util.ArrayList<>();
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT CustomerID, FullName FROM CUSTOMER ORDER BY FullName")) {
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    ids.add(rs.getInt("CustomerID"));
                    names.add(rs.getInt("CustomerID") + " - " + rs.getString("FullName"));
                }
            } catch (SQLException ex) { /* silent */ }
            Platform.runLater(() -> {
                customerIds = ids;
                fCustomer.setItems(FXCollections.observableArrayList(names));
                if (!names.isEmpty()) fCustomer.setValue(names.get(0));
            });
        }).start();
    }

    private void loadVehiclesByCustomer() {
        int idx = fCustomer.getSelectionModel().getSelectedIndex();
        if (idx < 0 || customerIds.isEmpty()) return;
        int custId = customerIds.get(idx);
        new Thread(() -> {
            java.util.List<String>  names = new java.util.ArrayList<>();
            java.util.List<Integer> ids   = new java.util.ArrayList<>();
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT VehicleID, LicensePlate, Make FROM VEHICLE WHERE CustomerID = ?")) {
                ps.setInt(1, custId);
                ResultSet rs = ps.executeQuery();
                while (rs.next()) {
                    ids.add(rs.getInt("VehicleID"));
                    names.add(rs.getInt("VehicleID") + " - " + rs.getString("LicensePlate")
                            + " " + rs.getString("Make"));
                }
            } catch (SQLException ex) { /* silent */ }
            Platform.runLater(() -> {
                vehicleIds = ids;
                fVehicle.setItems(FXCollections.observableArrayList(names));
                if (!names.isEmpty()) fVehicle.setValue(names.get(0));
            });
        }).start();
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    private void saveAppointment() {
        String dateStr = fDate.getText().trim();
        String time    = fTime.getText().trim();
        if (dateStr.isEmpty() || time.isEmpty()) {
            showError("Date and Time are required."); return;
        }
        java.sql.Date sqlDate;
        try {
            java.util.Date d = new SimpleDateFormat("yyyy-MM-dd").parse(dateStr);
            sqlDate = new java.sql.Date(d.getTime());
        } catch (Exception ex) {
            showError("Invalid date format. Use yyyy-MM-dd."); return;
        }
        int custIdx = fCustomer.getSelectionModel().getSelectedIndex();
        int vehIdx  = fVehicle.getSelectionModel().getSelectedIndex();
        if (custIdx < 0 || customerIds.isEmpty()) { showError("Select a customer."); return; }
        if (vehIdx  < 0 || vehicleIds.isEmpty())  { showError("Select a vehicle.");  return; }

        int custId    = customerIds.get(custIdx);
        int vehicleId = vehicleIds.get(vehIdx);
        String status = fStatus.getValue();

        new Thread(() -> {
            try (Connection con = DBConnection.getConnection()) {
                if (editingId < 0) {
                    PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO APPOINTMENT (AppointmentDate, AppointmentTime, Status, " +
                                    "CustomerID, VehicleID, BookingDate) VALUES (?,?,?,?,?,SYSDATE)");
                    ps.setDate(1, sqlDate); ps.setString(2, time);
                    ps.setString(3, status); ps.setInt(4, custId); ps.setInt(5, vehicleId);
                    ps.executeUpdate();
                } else {
                    PreparedStatement ps = con.prepareStatement(
                            "UPDATE APPOINTMENT SET AppointmentDate=?, AppointmentTime=?, " +
                                    "Status=?, CustomerID=?, VehicleID=? WHERE AppointmentID=?");
                    ps.setDate(1, sqlDate); ps.setString(2, time);
                    ps.setString(3, status); ps.setInt(4, custId); ps.setInt(5, vehicleId);
                    ps.setInt(6, editingId);
                    ps.executeUpdate();
                }
                Platform.runLater(() -> {
                    showInfo("Appointment saved!");
                    clearForm(); refresh();
                });
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
        }).start();
    }

    private void updateStatus(String status) {
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if (row == null) { showError("Select an appointment."); return; }
        int id = Integer.parseInt(row.get(0));
        new Thread(() -> {
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "UPDATE APPOINTMENT SET Status=? WHERE AppointmentID=?")) {
                ps.setString(1, status); ps.setInt(2, id);
                ps.executeUpdate();
                Platform.runLater(() -> { refresh(); mainWindow.setStatus("Status → " + status); });
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
        }).start();
    }

    private void deleteSelected() {
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if (row == null) return;
        int id = Integer.parseInt(row.get(0));
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete appointment #" + id + "?", ButtonType.YES, ButtonType.NO);
        confirm.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        confirm.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                new Thread(() -> {
                    try (Connection con = DBConnection.getConnection();
                         PreparedStatement ps = con.prepareStatement(
                                 "DELETE FROM APPOINTMENT WHERE AppointmentID=?")) {
                        ps.setInt(1, id);
                        ps.executeUpdate();
                        Platform.runLater(() -> { refresh(); clearForm(); });
                    } catch (SQLException ex) {
                        Platform.runLater(() -> showError(ex.getMessage()));
                    }
                }).start();
            }
        });
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void populateFormFromRow(ObservableList<String> row) {
        if (!session.isAdmin()) return;
        editingId = Integer.parseInt(row.get(0));
        fDate.setText(row.get(1));
        fTime.setText(row.get(2));
        fStatus.setValue(row.get(5));
    }

    private void clearForm() {
        editingId = -1;
        fDate.setText(new SimpleDateFormat("yyyy-MM-dd").format(new Date()));
        fTime.setText("09:00 AM");
        fStatus.setValue("Scheduled");
        table.getSelectionModel().clearSelection();
    }

    @SuppressWarnings("unchecked")
    private TableView<ObservableList<String>> buildTable(String[] cols) {
        TableView<ObservableList<String>> tv = new TableView<>();
        tv.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setEditable(false);

        String[] accentCols = {"Status"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            final String colName = cols[i];
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(colName);
            col.setCellValueFactory(p -> {
                ObservableList<String> r = p.getValue();
                return new SimpleStringProperty(idx < r.size() ? r.get(idx) : "");
            });
            if (colName.equals("Status")) {
                col.setCellFactory(tc -> new TableCell<>() {
                    @Override protected void updateItem(String val, boolean empty) {
                        super.updateItem(val, empty);
                        if (empty || val == null) { setText(null); setStyle(""); return; }
                        setText(val);
                        String color = switch (val) {
                            case "Scheduled"   -> StyleKit.ACCENT;
                            case "In Progress" -> StyleKit.WARN;
                            case "Completed"   -> StyleKit.ACCENT2;
                            case "Cancelled"   -> StyleKit.DANGER;
                            default            -> StyleKit.TEXT_SEC;
                        };
                        setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
                    }
                });
            }
            tv.getColumns().add(col);
        }
        return tv;
    }

    private void styleCombo(ComboBox<String> c) {
        c.setStyle("-fx-background-color: " + StyleKit.BG_CARD + "; " +
                "-fx-border-color: " + StyleKit.BORDER_CLR + ";");
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        a.showAndWait();
    }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        a.showAndWait();
    }
}