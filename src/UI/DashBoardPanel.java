package UI;

import util.DBConnection;
import javafx.application.Platform;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;

import java.sql.*;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.Date;


public class DashBoardPanel {

    private final MainWindow mainWindow;

    // KPI labels
    private Label lblCustomers, lblVehicles, lblMechanics,
            lblAppointments, lblInProgress, lblRevenue, lblLowStock;

    private VBox recentBox;
    private ScrollPane scrollPane;
    private VBox root;

    public DashBoardPanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getRoot() { return scrollPane; }

    private void build() {
        root = new VBox(0);
        root.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");


        HBox header = StyleKit.pageHeader("Dashboard");
        Label dateLbl = new Label(new SimpleDateFormat("EEEE, dd MMMM yyyy").format(new Date()));
        dateLbl.setFont(Font.font("Segoe UI", 11));
        dateLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        header.getChildren().add(dateLbl);


        VBox body = new VBox(20);
        body.setPadding(new Insets(0, 24, 24, 24));
        body.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");


        lblCustomers    = new Label("—"); lblVehicles   = new Label("—");
        lblMechanics    = new Label("—"); lblAppointments = new Label("—");
        HBox kpi1 = new HBox(12,
                kpiCard("Customers",    lblCustomers,    StyleKit.ACCENT),
                kpiCard("Vehicles",     lblVehicles,     StyleKit.ACCENT2),
                kpiCard("Mechanics",    lblMechanics,    StyleKit.PURPLE),
                kpiCard("Appointments", lblAppointments, StyleKit.WARN)
        );
        kpi1.setFillHeight(true);
        HBox.setHgrow(kpi1.getChildren().get(0), Priority.ALWAYS);
        for (Node n : kpi1.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);

        // KPI Row 2
        lblInProgress = new Label("—");
        lblRevenue    = new Label("—");
        lblLowStock   = new Label("—");
        HBox kpi2 = new HBox(12,
                kpiCard("In Progress",        lblInProgress, StyleKit.DANGER),
                kpiCard("Monthly Revenue (Rs)", lblRevenue, StyleKit.ACCENT2),
                kpiCard("Low Stock Parts",    lblLowStock,   StyleKit.WARN)
        );
        for (Node n : kpi2.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);

        // Quick Actions
        Label qaTitle = StyleKit.sectionLabel("Quick Actions");

        HBox qa = new HBox(10);
        qa.setAlignment(Pos.CENTER_LEFT);
        String[][] actions = {
                {"New Customer",    "customers"},
                {"New Appointment", "appointments"},
                {"Service Record",  "services"},
                {"View Invoices",   "invoices"},
                {"Inventory",       "inventory"},
        };
        for (String[] act : actions) {
            Button btn = new Button(act[0]);
            btn.setStyle(
                    "-fx-background-color: " + StyleKit.BG_CARD + "; " +
                            "-fx-text-fill: " + StyleKit.TEXT_PRI + "; " +
                            "-fx-border-color: " + StyleKit.ACCENT + "; " +
                            "-fx-border-radius: 5; -fx-background-radius: 5; " +
                            "-fx-cursor: hand; -fx-padding: 7 14 7 14;");
            final String route = act[1];
            btn.setOnAction(e -> mainWindow.navigateTo(route));
            qa.getChildren().add(btn);
        }

        // Today's Appointments
        Label todayTitle = StyleKit.sectionLabel("Today's Appointments");

        recentBox = new VBox(4);
        recentBox.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        body.getChildren().addAll(kpi1, kpi2, qaTitle, qa, todayTitle, recentBox);

        root.getChildren().addAll(header, body);

        scrollPane = new ScrollPane(root);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
    }

    // ── Refresh ───────────────────────────────────────────────────────────────

    public void refresh() {
        new Thread(() -> {
            int customers=0, vehicles=0, mechanics=0, appointments=0, inProgress=0, lowStock=0;
            double revenue = 0;
            try (Connection con = DBConnection.getConnection();
                 Statement st = con.createStatement()) {
                customers    = count(st, "SELECT COUNT(*) FROM CUSTOMER");
                vehicles     = count(st, "SELECT COUNT(*) FROM VEHICLE");
                mechanics    = count(st, "SELECT COUNT(*) FROM MECHANIC");
                appointments = count(st, "SELECT COUNT(*) FROM APPOINTMENT WHERE Status != 'Cancelled'");
                inProgress   = count(st, "SELECT COUNT(*) FROM APPOINTMENT WHERE Status='In Progress'");
                lowStock     = count(st, "SELECT COUNT(*) FROM SPARE_PARTS WHERE StockQuantity <= 10");
                ResultSet rs = st.executeQuery(
                        "SELECT NVL(SUM(TotalAmount),0) FROM INVOICE " +
                                "WHERE TRUNC(InvoiceDate,'MM')=TRUNC(SYSDATE,'MM')");
                if (rs.next()) revenue = rs.getDouble(1);
                rs.close();
            } catch (SQLException ex) {
                System.err.println("Dashboard error: " + ex.getMessage());
            }

            final int fc=customers,fv=vehicles,fm=mechanics,fa=appointments,
                    fi=inProgress,fl=lowStock;
            final double fr = revenue;

            Platform.runLater(() -> {
                lblCustomers.setText(String.valueOf(fc));
                lblVehicles.setText(String.valueOf(fv));
                lblMechanics.setText(String.valueOf(fm));
                lblAppointments.setText(String.valueOf(fa));
                lblInProgress.setText(String.valueOf(fi));
                lblLowStock.setText(String.valueOf(fl));
                lblRevenue.setText("Rs " + new DecimalFormat("#,##0").format(fr));
                refreshTodayAppts();
            });
        }).start();
    }

    private void refreshTodayAppts() {
        recentBox.getChildren().clear();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT a.AppointmentID, c.FullName, v.LicensePlate, " +
                             "a.AppointmentTime, a.Status " +
                             "FROM APPOINTMENT a " +
                             "JOIN CUSTOMER c ON a.CustomerID = c.CustomerID " +
                             "JOIN VEHICLE  v ON a.VehicleID  = v.VehicleID " +
                             "WHERE TRUNC(a.AppointmentDate) = TRUNC(SYSDATE) " +
                             "ORDER BY a.AppointmentTime")) {
            ResultSet rs = ps.executeQuery();
            boolean any = false;
            while (rs.next()) {
                any = true;
                HBox row = buildApptRow(
                        rs.getInt("AppointmentID"),
                        rs.getString("FullName"),
                        rs.getString("LicensePlate"),
                        rs.getString("AppointmentTime"),
                        rs.getString("Status")
                );
                recentBox.getChildren().add(row);
            }
            if (!any) {
                Label none = new Label("  No appointments scheduled for today.");
                none.setFont(Font.font("Segoe UI", 13));
                none.setTextFill(Color.web(StyleKit.TEXT_SEC));
                recentBox.getChildren().add(none);
            }
        } catch (SQLException ex) {
            Label err = new Label("Error loading: " + ex.getMessage());
            err.setTextFill(Color.web(StyleKit.DANGER));
            recentBox.getChildren().add(err);
        }
    }

    private HBox buildApptRow(int id, String cust, String plate, String time, String status) {
        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(8, 12, 8, 12));
        row.setMaxWidth(Double.MAX_VALUE);
        row.setStyle(
                "-fx-background-color: " + StyleKit.BG_CARD + "; " +
                        "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                        "-fx-border-radius: 5; -fx-background-radius: 5;");

        Label idLbl = new Label("#" + id);
        idLbl.setFont(Font.font("Consolas", 13));
        idLbl.setTextFill(Color.web(StyleKit.ACCENT));
        idLbl.setMinWidth(50);

        Label custLbl = new Label(cust);
        custLbl.setFont(Font.font("Segoe UI", 13));
        custLbl.setTextFill(Color.web(StyleKit.TEXT_PRI));
        HBox.setHgrow(custLbl, Priority.ALWAYS);

        Label plateLbl = new Label(plate);
        plateLbl.setFont(Font.font("Segoe UI", 11));
        plateLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));

        Label timeLbl = new Label(time != null ? time : "");
        timeLbl.setFont(Font.font("Segoe UI", 13));
        timeLbl.setTextFill(Color.web(StyleKit.ACCENT2));

        Label statusLbl = new Label(" " + status + " ");
        statusLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 11));
        statusLbl.setTextFill(Color.WHITE);
        String sc = switch (status == null ? "" : status) {
            case "Scheduled"   -> StyleKit.ACCENT;
            case "In Progress" -> StyleKit.WARN;
            case "Completed"   -> StyleKit.ACCENT2;
            case "Cancelled"   -> StyleKit.DANGER;
            default            -> StyleKit.TEXT_SEC;
        };
        statusLbl.setStyle("-fx-background-color: " + sc + "; " +
                "-fx-background-radius: 4; -fx-padding: 2 6 2 6;");

        row.getChildren().addAll(idLbl, custLbl, plateLbl, timeLbl, statusLbl);
        return row;
    }

    private VBox kpiCard(String label, Label valLabel, String accent) {
        VBox card = new VBox(6);
        card.setStyle("-fx-background-color: " + StyleKit.BG_CARD + "; " +
                "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                "-fx-border-radius: 6; -fx-background-radius: 6;");
        card.setPadding(new Insets(16, 20, 16, 20));

        Label lbl = new Label(label);
        lbl.setFont(Font.font("Segoe UI", 11));
        lbl.setTextFill(Color.web(StyleKit.TEXT_SEC));

        valLabel.setFont(Font.font("Segoe UI", FontWeight.BOLD, 30));
        valLabel.setTextFill(Color.web(accent));

        card.getChildren().addAll(lbl, valLabel);
        return card;
    }

    private int count(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}