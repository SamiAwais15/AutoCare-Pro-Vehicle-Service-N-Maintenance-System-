package UI;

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

/**
 * DB Objects Panel – Views, Procedures, and Alerts.
 * Admin-only panel.
 */
public class DBObjectsPanel {

    private final MainWindow mainWindow;

    private ComboBox<String>                         viewSelector;
    private TableView<ObservableList<String>>        viewTable;
    private TextArea                                 procOutput;
    private TableView<ObservableList<String>>        alertTable;
    private ObservableList<ObservableList<String>>   alertData;

    // Procedure selector + dynamic input pane
    private ComboBox<String> procSelector;
    private VBox             dynInputPane;   // swapped out per procedure

    private static final String[] VIEW_NAMES = {
            "VW_CUSTOMER_SUMMARY",
            "VW_ACTIVE_APPOINTMENTS",
            "VW_SERVICE_DETAILS",
            "VW_LOW_STOCK_ALERT",
            "VW_MONTHLY_REVENUE",
            "VW_MECHANIC_WORKLOAD"
    };

    // Procedure display names shown in the combo
    private static final String[] PROC_NAMES = {
            "SP_BOOK_APPOINTMENT",
            "SP_COMPLETE_SERVICE_AND_INVOICE",
            "SP_RESTOCK_PART",
            "SP_CANCEL_VEHICLE_APPOINTMENTS",
            "SP_CUSTOMER_HISTORY"
    };

    private static final String[] PROC_DESCRIPTIONS = {
            "Books a new appointment after validating customer, vehicle, and date.",
            "Generates an invoice for a completed service with an optional tax rate.",
            "Restocks a spare part by the given quantity and raises a low-stock alert if still low.",
            "Cancels all Scheduled/In-Progress appointments for a vehicle.",
            "Returns the full service and invoice history for a customer."
    };

    private BorderPane root;

    public DBObjectsPanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getRoot() { return root; }

    private void build() {
        root = new BorderPane();
        root.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        root.setTop(StyleKit.pageHeader("Database Objects – Views, Procedures & Alerts"));

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        tabs.getTabs().addAll(
                buildViewsTab(),
                buildProceduresTab(),
                buildAlertsTab()
        );
        root.setCenter(tabs);
    }

    // ── Views Tab ─────────────────────────────────────────────────────────────

    private Tab buildViewsTab() {
        Tab tab = new Tab("🗃  Views");

        VBox content = new VBox(10);
        content.setPadding(new Insets(14));
        content.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        HBox top = new HBox(10);
        top.setAlignment(Pos.CENTER_LEFT);
        Label lbl = new Label("Select View:");
        lbl.setFont(Font.font("Segoe UI", 13));
        lbl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        viewSelector = StyleKit.darkCombo(VIEW_NAMES);
        viewSelector.setPrefWidth(280);
        Button runBtn = StyleKit.accentBtn("▶  Run View");
        runBtn.setOnAction(e -> runSelectedView());
        top.getChildren().addAll(lbl, viewSelector, runBtn);

        viewTable = new TableView<>();
        viewTable.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        viewTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        viewTable.setPlaceholder(new Label("Select a view above and click Run View"));
        VBox.setVgrow(viewTable, Priority.ALWAYS);

        VBox desc = new VBox(3);
        desc.setPadding(new Insets(8, 0, 0, 0));
        String[] descriptions = {
                "VW_CUSTOMER_SUMMARY     – Customer totals: vehicles, appointments, revenue",
                "VW_ACTIVE_APPOINTMENTS  – All scheduled & in-progress appointments",
                "VW_SERVICE_DETAILS      – Full service info with mechanic and owner",
                "VW_LOW_STOCK_ALERT      – Parts with stock ≤ 10 and supplier contact",
                "VW_MONTHLY_REVENUE      – Revenue grouped by month",
                "VW_MECHANIC_WORKLOAD    – Services and revenue per mechanic"
        };
        for (String d : descriptions) {
            Label dl = new Label(d);
            dl.setFont(Font.font("Consolas", 11));
            dl.setTextFill(Color.web(StyleKit.TEXT_SEC));
            desc.getChildren().add(dl);
        }

        content.getChildren().addAll(top, viewTable, desc);
        tab.setContent(content);
        return tab;
    }

    @SuppressWarnings("unchecked")
    private void runSelectedView() {
        String viewName = viewSelector.getValue();
        if (viewName == null) return;

        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            String[] cols;
            try (Connection con = DBConnection.getConnection();
                 ResultSet rs = con.createStatement().executeQuery("SELECT * FROM " + viewName)) {

                ResultSetMetaData meta = rs.getMetaData();
                int colCount = meta.getColumnCount();
                cols = new String[colCount];
                for (int i = 1; i <= colCount; i++) cols[i - 1] = meta.getColumnName(i);

                while (rs.next()) {
                    ObservableList<String> row = FXCollections.observableArrayList();
                    for (int i = 1; i <= colCount; i++) {
                        Object o = rs.getObject(i);
                        row.add(o != null ? o.toString() : "");
                    }
                    data.add(row);
                }
            } catch (SQLException ex) {
                Platform.runLater(() -> showError("Error running view: " + ex.getMessage() +
                        "\n\nMake sure DB_Objects.sql was executed first."));
                return;
            }

            final String[] finalCols = cols;
            Platform.runLater(() -> {
                viewTable.getColumns().clear();
                for (int i = 0; i < finalCols.length; i++) {
                    final int idx = i;
                    TableColumn<ObservableList<String>, String> col = new TableColumn<>(finalCols[i]);
                    col.setCellValueFactory(p -> {
                        ObservableList<String> r = p.getValue();
                        return new SimpleStringProperty(idx < r.size() ? r.get(idx) : "");
                    });
                    viewTable.getColumns().add(col);
                }
                viewTable.setItems(data);
                mainWindow.setStatus("View " + viewName + " – " + data.size() + " rows.");
            });
        }).start();
    }

    // ── Procedures Tab ────────────────────────────────────────────────────────

    private Tab buildProceduresTab() {
        Tab tab = new Tab("⚙  Procedures");

        VBox content = new VBox(16);
        content.setPadding(new Insets(14));
        content.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        // ── Procedure selector row ──────────────────────────────────────────
        VBox selectorCard = StyleKit.card();
        Label selTitle = StyleKit.sectionLabel("Select Procedure to Execute");

        HBox selRow = new HBox(12);
        selRow.setAlignment(Pos.CENTER_LEFT);
        Label selLbl = new Label("Procedure:");
        selLbl.setFont(Font.font("Segoe UI", 13));
        selLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));

        procSelector = StyleKit.darkCombo(PROC_NAMES);
        procSelector.setPrefWidth(340);

        selRow.getChildren().addAll(selLbl, procSelector);

        // Description label that changes with selection
        Label descLbl = new Label("");
        descLbl.setFont(Font.font("Segoe UI", 12));
        descLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        descLbl.setWrapText(true);

        procSelector.getSelectionModel().selectedIndexProperty().addListener((obs, oldV, newV) -> {
            int idx = newV.intValue();
            if (idx >= 0 && idx < PROC_DESCRIPTIONS.length) {
                descLbl.setText("ℹ  " + PROC_DESCRIPTIONS[idx]);
            }
            swapInputPane(idx);
        });

        selectorCard.getChildren().addAll(selTitle, selRow, descLbl);

        // ── Dynamic input card ─────────────────────────────────────────────
        VBox execCard = StyleKit.card();
        Label execTitle = StyleKit.sectionLabel("Parameters");

        dynInputPane = new VBox(10);   // filled by swapInputPane()

        Button execBtn = StyleKit.accentBtn("▶  Execute Procedure");
        execBtn.setOnAction(e -> executeSelectedProcedure());

        execCard.getChildren().addAll(execTitle, dynInputPane, execBtn);

        // ── Output area ────────────────────────────────────────────────────
        Label outLbl = StyleKit.sectionLabel("Output");
        procOutput = new TextArea("Procedure output will appear here...");
        procOutput.setFont(Font.font("Consolas", 12));
        procOutput.setEditable(false);
        procOutput.setPrefHeight(130);
        procOutput.setStyle("-fx-control-inner-background: " + StyleKit.BG_DARK + "; " +
                "-fx-text-fill: " + StyleKit.ACCENT2 + "; -fx-border-color: " + StyleKit.BORDER_CLR + ";");

        content.getChildren().addAll(selectorCard, execCard, outLbl, procOutput);

        // Select first procedure by default
        procSelector.getSelectionModel().selectFirst();

        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        tab.setContent(sp);
        return tab;
    }

    /**
     * Replaces dynInputPane children with the correct fields for the chosen procedure.
     * Fields are tagged with their parameter name via setId().
     */
    private void swapInputPane(int procIndex) {
        dynInputPane.getChildren().clear();
        switch (procIndex) {
            case 0: // SP_BOOK_APPOINTMENT(CustomerID, VehicleID, Date, Time, Status)
                dynInputPane.getChildren().addAll(
                        inputRow("Customer ID:",   "customerID",   "e.g. 1001",    90),
                        inputRow("Vehicle ID:",    "vehicleID",    "e.g. 5",        90),
                        inputRow("Date (DD-MON-YYYY):", "apptDate", "e.g. 15-JUL-2025", 140),
                        inputRow("Time (HH:MM AM/PM):", "apptTime", "e.g. 10:00 AM",    130),
                        inputRow("Status:",        "apptStatus",   "Scheduled",    120)
                );
                break;
            case 1: // SP_COMPLETE_SERVICE_AND_INVOICE(ServiceID, TaxRate)
                dynInputPane.getChildren().addAll(
                        inputRow("Service ID:", "serviceID", "e.g. 1",    90),
                        inputRow("Tax Rate:",   "taxRate",   "e.g. 0.05", 90)
                );
                break;
            case 2: // SP_RESTOCK_PART(PartID, Quantity)
                dynInputPane.getChildren().addAll(
                        inputRow("Part ID:",  "partID",   "e.g. 3",  90),
                        inputRow("Quantity:", "quantity", "e.g. 50", 90)
                );
                break;
            case 3: // SP_CANCEL_VEHICLE_APPOINTMENTS(VehicleID)
                dynInputPane.getChildren().add(
                        inputRow("Vehicle ID:", "vehicleID", "e.g. 5", 90)
                );
                break;
            case 4: // SP_CUSTOMER_HISTORY(CustomerID)
                dynInputPane.getChildren().add(
                        inputRow("Customer ID:", "customerID", "e.g. 1001", 90)
                );
                break;
            default:
                dynInputPane.getChildren().add(
                        new Label("Select a procedure above."));
        }
    }

    /** Helper: builds a labelled HBox row and returns it. The TextField id = fieldId. */
    private HBox inputRow(String labelText, String fieldId, String prompt, double fieldWidth) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        Label lbl = new Label(labelText);
        lbl.setFont(Font.font("Segoe UI", 13));
        lbl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        lbl.setMinWidth(180);
        TextField tf = StyleKit.darkField();
        tf.setId(fieldId);
        tf.setPromptText(prompt);
        tf.setPrefWidth(fieldWidth);
        row.getChildren().addAll(lbl, tf);
        return row;
    }

    /** Looks up a TextField inside dynInputPane by its id. */
    private String fieldValue(String id) {
        for (Node n : dynInputPane.getChildren()) {
            if (n instanceof HBox) {
                for (Node child : ((HBox) n).getChildren()) {
                    if (child instanceof TextField && id.equals(child.getId())) {
                        return ((TextField) child).getText().trim();
                    }
                }
            }
        }
        return "";
    }

    private void executeSelectedProcedure() {
        int idx = procSelector.getSelectionModel().getSelectedIndex();
        procOutput.setText("Running " + PROC_NAMES[idx] + " ...");

        new Thread(() -> {
            try (Connection con = DBConnection.getConnection()) {
                switch (idx) {
                    case 0: execBookAppointment(con); break;
                    case 1: execCompleteServiceInvoice(con); break;
                    case 2: execRestockPart(con); break;
                    case 3: execCancelVehicleAppointments(con); break;
                    case 4: execCustomerHistory(con); break;
                }
            } catch (Exception ex) {
                Platform.runLater(() -> procOutput.setText("✖  Error: " + ex.getMessage()));
            }
        }).start();
    }

    // ── Individual procedure executors ────────────────────────────────────────

    private void execBookAppointment(Connection con) throws SQLException {
        int    custId = Integer.parseInt(fieldValue("customerID"));
        int    vehId  = Integer.parseInt(fieldValue("vehicleID"));
        String date   = fieldValue("apptDate");
        String time   = fieldValue("apptTime");
        String status = fieldValue("apptStatus");
        if (status.isEmpty()) status = "Scheduled";

        CallableStatement cs = con.prepareCall("{CALL SP_BOOK_APPOINTMENT(?,?,TO_DATE(?,'DD-MON-YYYY'),?,?,?)}");
        cs.setInt(1, custId);
        cs.setInt(2, vehId);
        cs.setString(3, date);
        cs.setString(4, time);
        cs.setString(5, status);
        cs.registerOutParameter(6, Types.INTEGER);
        cs.execute();
        int newId = cs.getInt(6);
        Platform.runLater(() -> {
            procOutput.setText("✔  SP_BOOK_APPOINTMENT executed successfully.\n" +
                    "New Appointment ID: " + newId);
            addAlertRow("NEW_APPOINTMENT_ALERT", "Appointment #" + newId + " booked via Procedures panel");
        });
    }

    private void execCompleteServiceInvoice(Connection con) throws SQLException {
        int    svcId   = Integer.parseInt(fieldValue("serviceID"));
        String taxStr  = fieldValue("taxRate");
        double taxRate = taxStr.isEmpty() ? 0.05 : Double.parseDouble(taxStr);

        CallableStatement cs = con.prepareCall("{CALL SP_COMPLETE_SERVICE_AND_INVOICE(?,?,?)}");
        cs.setInt(1, svcId);
        cs.setDouble(2, taxRate);
        cs.registerOutParameter(3, Types.INTEGER);
        cs.execute();
        int invId = cs.getInt(3);
        Platform.runLater(() -> {
            procOutput.setText("✔  SP_COMPLETE_SERVICE_AND_INVOICE executed successfully.\n" +
                    "Invoice ID: " + invId + "  (Tax Rate: " + taxRate + ")");
            addAlertRow("INVOICE_CREATED_ALERT", "Invoice #" + invId + " generated via Procedures panel");
        });
    }

    private void execRestockPart(Connection con) throws SQLException {
        int partId = Integer.parseInt(fieldValue("partID"));
        int qty    = Integer.parseInt(fieldValue("quantity"));

        CallableStatement cs = con.prepareCall("{CALL SP_RESTOCK_PART(?,?)}");
        cs.setInt(1, partId);
        cs.setInt(2, qty);
        cs.execute();
        Platform.runLater(() -> {
            procOutput.setText("✔  SP_RESTOCK_PART executed successfully.\n" +
                    "Part #" + partId + " restocked by +" + qty + " units.");
            addAlertRow("RESTOCK", "Part #" + partId + " restocked +" + qty + " units");
        });
    }

    private void execCancelVehicleAppointments(Connection con) throws SQLException {
        int vehId = Integer.parseInt(fieldValue("vehicleID"));

        CallableStatement cs = con.prepareCall("{CALL SP_CANCEL_VEHICLE_APPOINTMENTS(?,?)}");
        cs.setInt(1, vehId);
        cs.registerOutParameter(2, Types.INTEGER);
        cs.execute();
        int cancelled = cs.getInt(2);
        Platform.runLater(() ->
                procOutput.setText("✔  SP_CANCEL_VEHICLE_APPOINTMENTS executed.\n" +
                        cancelled + " appointment(s) cancelled for Vehicle #" + vehId + ".")
        );
    }

    private void execCustomerHistory(Connection con) throws SQLException {
        int custId = Integer.parseInt(fieldValue("customerID"));

        CallableStatement cs = con.prepareCall("{CALL SP_CUSTOMER_HISTORY(?,?)}");
        cs.setInt(1, custId);
        cs.registerOutParameter(2, Types.REF_CURSOR);
        cs.execute();

        ResultSet rs = (ResultSet) cs.getObject(2);
        StringBuilder sb = new StringBuilder();
        sb.append("✔  SP_CUSTOMER_HISTORY – Customer #").append(custId).append("\n");
        sb.append(String.format("%-6s  %-12s  %-20s  %-14s  %-10s%n",
                "SvcID", "Date", "Type", "Vehicle", "Cost"));
        sb.append("─".repeat(70)).append("\n");
        int rows = 0;
        while (rs.next()) {
            sb.append(String.format("%-6s  %-12s  %-20s  %-14s  Rs%-8s%n",
                    rs.getString("ServiceID"),
                    rs.getString("ServiceDate"),
                    truncate(rs.getString("ServiceType"), 20),
                    truncate(rs.getString("LicensePlate"), 14),
                    rs.getString("TotalCost")));
            rows++;
        }
        rs.close();
        if (rows == 0) sb.append("  (No service records found for this customer.)");
        final String output = sb.toString();
        Platform.runLater(() -> procOutput.setText(output));
    }

    private String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    // ── Alerts Tab ────────────────────────────────────────────────────────────

    private Tab buildAlertsTab() {
        Tab tab = new Tab("🔔  Alerts Log");

        VBox content = new VBox(10);
        content.setPadding(new Insets(14));
        content.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        Label info = new Label(
                "Alert log records events triggered by DB triggers (TRG_ALERT_*).\n" +
                        "Alerts are fired for: new appointments, low stock, and new invoices.");
        info.setFont(Font.font("Segoe UI", 12));
        info.setTextFill(Color.web(StyleKit.TEXT_SEC));
        info.setWrapText(true);

        HBox btns = new HBox(10);
        btns.setAlignment(Pos.CENTER_LEFT);
        Button checkBtn = StyleKit.accentBtn("🔍 Check DB Alerts");
        Button clearBtn = StyleKit.outlineBtn("🗑 Clear Log");
        checkBtn.setOnAction(e -> checkDBAlerts());
        clearBtn.setOnAction(e -> { alertData.clear(); mainWindow.setStatus("Alert log cleared."); });
        btns.getChildren().addAll(checkBtn, clearBtn);

        alertData = FXCollections.observableArrayList();
        alertTable = buildAlertTable();
        alertTable.setItems(alertData);
        VBox.setVgrow(alertTable, Priority.ALWAYS);

        HBox legend = new HBox(16);
        legend.setPadding(new Insets(6, 0, 0, 0));
        String[] alertTypes = {
                "🔵 NEW_APPOINTMENT_ALERT – Fired when a new appointment is booked",
                "🟡 LOW_STOCK_ALERT       – Fired when part stock falls to 10 or below",
                "🟢 INVOICE_CREATED_ALERT – Fired when a new invoice is generated"
        };
        for (String at : alertTypes) {
            Label al = new Label(at);
            al.setFont(Font.font("Segoe UI", 11));
            al.setTextFill(Color.web(StyleKit.TEXT_SEC));
            legend.getChildren().add(al);
        }

        content.getChildren().addAll(info, btns, alertTable, legend);
        tab.setContent(content);
        return tab;
    }

    @SuppressWarnings("unchecked")
    private TableView<ObservableList<String>> buildAlertTable() {
        TableView<ObservableList<String>> tv = new TableView<>();
        tv.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        tv.setEditable(false);
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        String[] cols   = {"Timestamp", "Alert Name", "Message"};
        double[] widths = {0.2, 0.25, 0.55};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(p -> {
                ObservableList<String> r = p.getValue();
                return new SimpleStringProperty(idx < r.size() ? r.get(idx) : "");
            });
            col.setMaxWidth(1f * Integer.MAX_VALUE * widths[i] * 100);
            tv.getColumns().add(col);
        }
        return tv;
    }

    private void checkDBAlerts() {
        new Thread(() -> {
            try (Connection con = DBConnection.getConnection()) {

                ResultSet rs1 = con.createStatement().executeQuery(
                        "SELECT AppointmentID, AppointmentDate, AppointmentTime, CustomerID " +
                                "FROM APPOINTMENT WHERE BookingDate >= TRUNC(SYSDATE) ORDER BY AppointmentID DESC");
                while (rs1.next())
                    addAlertRow("NEW_APPOINTMENT_ALERT",
                            "Appointment #" + rs1.getInt(1) + " on " + rs1.getString(2) +
                                    " at " + rs1.getString(3) + " (Customer #" + rs1.getInt(4) + ")");
                rs1.close();

                ResultSet rs2 = con.createStatement().executeQuery(
                        "SELECT PartID, PartName, StockQuantity FROM SPARE_PARTS WHERE StockQuantity <= 10 ORDER BY StockQuantity");
                while (rs2.next())
                    addAlertRow("LOW_STOCK_ALERT",
                            "Part \"" + rs2.getString(2) + "\" (#" + rs2.getInt(1) +
                                    ") stock = " + rs2.getInt(3) + " units");
                rs2.close();

                ResultSet rs3 = con.createStatement().executeQuery(
                        "SELECT InvoiceID, CustomerID, TotalAmount FROM INVOICE " +
                                "WHERE InvoiceDate >= TRUNC(SYSDATE) ORDER BY InvoiceID DESC");
                while (rs3.next())
                    addAlertRow("INVOICE_CREATED_ALERT",
                            "Invoice #" + rs3.getInt(1) + " for Customer #" + rs3.getInt(2) +
                                    " – Total: Rs " + String.format("%,.2f", rs3.getDouble(3)));
                rs3.close();

                Platform.runLater(() -> mainWindow.setStatus(
                        "Alert check complete. " + alertData.size() + " entries in log."));
            } catch (SQLException ex) {
                Platform.runLater(() -> showError("Error checking alerts: " + ex.getMessage()));
            }
        }).start();
    }

    private void addAlertRow(String alertName, String message) {
        String ts = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        Platform.runLater(() ->
                alertData.add(FXCollections.observableArrayList(ts, alertName, message)));
    }

    public void refresh() {
        viewTable.getColumns().clear();
        viewTable.setPlaceholder(new Label("Select a view above and click Run View"));
        mainWindow.setStatus("DB Objects panel ready.");
    }

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        a.showAndWait();
    }
}