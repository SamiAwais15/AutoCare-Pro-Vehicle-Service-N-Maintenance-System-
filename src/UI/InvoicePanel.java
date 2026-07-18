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
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;

/**
 * Invoice panel.
 * ADMIN : see all invoices, filter by customer, print.
 * USER  : see only their own invoices, print only.
 */
public class InvoicePanel {

    private final MainWindow     mainWindow;
    private final SessionManager session = SessionManager.getInstance();

    private TableView<ObservableList<String>> table;
    private Label lblCount, lblTotal, lblTax;
    private ComboBox<String> fCustomerFilter;
    private java.util.List<Integer> customerIds = new java.util.ArrayList<>();

    private BorderPane root;

    public InvoicePanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getRoot() { return root; }

    private void build() {
        root = new BorderPane();
        root.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        root.setTop(buildHeader());
        root.setCenter(buildTableArea());
        root.setBottom(buildSummaryBar());
    }

    private HBox buildHeader() {
        HBox header = StyleKit.pageHeader(session.isAdmin() ? "Invoices & Billing" : "My Invoices");

        HBox right = new HBox(8);
        right.setAlignment(Pos.CENTER_RIGHT);

        if (session.isAdmin()) {
            Label fl = new Label("Filter by customer:");
            fl.setTextFill(Color.web(StyleKit.TEXT_SEC));
            fCustomerFilter = new ComboBox<>();
            fCustomerFilter.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
            fCustomerFilter.setPrefWidth(240);
            Button filterBtn = StyleKit.accentBtn("Filter");
            Button allBtn    = StyleKit.outlineBtn("Show All");
            filterBtn.setOnAction(e -> filterByCustomer());
            allBtn.setOnAction(e    -> refresh());
            right.getChildren().addAll(fl, fCustomerFilter, filterBtn, allBtn);
        } else {
            Label infoLbl = new Label("🔒 Read-only — your invoices");
            infoLbl.setFont(Font.font("Segoe UI", 12));
            infoLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));
            right.getChildren().add(infoLbl);
        }

        Button printBtn = StyleKit.outlineBtn("🖨 Print Selected");
        printBtn.setOnAction(e -> printInvoice());
        right.getChildren().add(printBtn);
        header.getChildren().add(right);
        return header;
    }

    private VBox buildTableArea() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(0, 24, 0, 24));
        panel.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        String[] cols = {"Invoice ID", "Date", "Customer", "Service Type",
                "Base Cost (Rs)", "Tax (Rs)", "Total (Rs)"};
        table = new TableView<>();
        table.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setEditable(false);
        VBox.setVgrow(table, Priority.ALWAYS);

        String[] moneyIdxs = {"4", "5", "6"};
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;

            TableColumn<ObservableList<String>, String> col =
                    new TableColumn<>(cols[i]);

            col.setCellValueFactory(p -> {
                ObservableList<String> r = p.getValue();
                return new SimpleStringProperty(idx < r.size() ? r.get(idx) : "");
            });

            if (idx >= 4) {
                final String accentColor =
                        (idx == 6) ? StyleKit.ACCENT : StyleKit.ACCENT2;

                col.setCellFactory(tc -> new TableCell<>() {
                    @Override
                    protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);

                        if (empty || v == null) {
                            setText(null);
                            return;
                        }

                        setText(v);
                        setAlignment(Pos.CENTER_RIGHT);
                        setStyle(
                                "-fx-text-fill: " + accentColor + ";" +
                                        (idx == 6 ? " -fx-font-weight: bold;" : "")
                        );
                    }
                });
            }

            table.getColumns().add(col);
        }

        panel.getChildren().add(table);
        return panel;
    }

    private HBox buildSummaryBar() {
        HBox bar = new HBox(12);
        bar.setPadding(new Insets(12, 24, 20, 24));
        bar.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        lblCount = new Label("—");
        lblTotal = new Label("—");
        lblTax   = new Label("—");

        bar.getChildren().addAll(
                summaryCard("Total Invoices",         lblCount, StyleKit.ACCENT),
                summaryCard("Total Revenue (Rs)",     lblTotal, StyleKit.ACCENT2),
                summaryCard("Tax Collected (Rs)",     lblTax,   StyleKit.WARN)
        );
        for (Node n : bar.getChildren()) HBox.setHgrow(n, Priority.ALWAYS);
        return bar;
    }

    private VBox summaryCard(String label, Label valLbl, String accent) {
        VBox card = new VBox(4);
        card.setStyle("-fx-background-color: " + StyleKit.BG_CARD + "; " +
                "-fx-border-color: " + StyleKit.BORDER_CLR + "; " +
                "-fx-border-radius: 6; -fx-background-radius: 6;");
        card.setPadding(new Insets(12, 16, 12, 16));
        Label lbl = new Label(label);
        lbl.setFont(Font.font("Segoe UI", 11));
        lbl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        valLbl.setFont(Font.font("Segoe UI", FontWeight.BOLD, 22));
        valLbl.setTextFill(Color.web(accent));
        card.getChildren().addAll(lbl, valLbl);
        return card;
    }

    // ── Data ─────────────────────────────────────────────────────────────────

    public void refresh() {
        if (session.isAdmin()) loadCustomerFilter();
        loadInvoices(null);
    }

    private void loadCustomerFilter() {
        new Thread(() -> {
            java.util.List<String>  names = new java.util.ArrayList<>();
            java.util.List<Integer> ids   = new java.util.ArrayList<>();
            names.add("-- All Customers --");
            ids.add(-1);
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
                fCustomerFilter.setItems(FXCollections.observableArrayList(names));
                fCustomerFilter.setValue(names.get(0));
            });
        }).start();
    }

    private void filterByCustomer() {
        int idx = fCustomerFilter.getSelectionModel().getSelectedIndex();
        if (idx <= 0 || customerIds.isEmpty()) { refresh(); return; }
        loadInvoices(customerIds.get(idx));
    }

    private void loadInvoices(Integer custIdFilter) {
        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            double totalAmt = 0, totalTax = 0;

            String sql = "SELECT i.InvoiceID, i.InvoiceDate, c.FullName, " +
                    "sr.ServiceType, i.TotalAmount, i.TaxAmount " +
                    "FROM INVOICE i " +
                    "JOIN CUSTOMER c ON i.CustomerID = c.CustomerID " +
                    "LEFT JOIN SERVICE_RECORD sr ON i.ServiceID = sr.ServiceID " +
                    "WHERE 1=1 ";
            if (!session.isAdmin())
                sql += "AND i.CustomerID = " + session.getCustomerId() + " ";
            else if (custIdFilter != null && custIdFilter > 0)
                sql += "AND i.CustomerID = " + custIdFilter + " ";
            sql += "ORDER BY i.InvoiceDate DESC";

            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {

                DecimalFormat df = new DecimalFormat("#,##0.00");
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

                while (rs.next()) {
                    double total = rs.getDouble("TotalAmount");
                    double tax   = rs.getDouble("TaxAmount");
                    double base  = total - tax;
                    totalAmt += total;
                    totalTax += tax;

                    data.add(FXCollections.observableArrayList(
                            "INV-" + rs.getInt("InvoiceID"),
                            rs.getDate("InvoiceDate") != null
                                    ? sdf.format(rs.getDate("InvoiceDate")) : "",
                            rs.getString("FullName"),
                            rs.getString("ServiceType") != null ? rs.getString("ServiceType") : "—",
                            df.format(base),
                            df.format(tax),
                            df.format(total)
                    ));
                }
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }

            final double ft = totalAmt, ftx = totalTax;
            final int cnt = data.size();
            final DecimalFormat df2 = new DecimalFormat("#,##0.00");

            Platform.runLater(() -> {
                table.setItems(data);
                lblCount.setText(String.valueOf(cnt));
                lblTotal.setText(df2.format(ft));
                lblTax.setText(df2.format(ftx));
                mainWindow.setStatus("Invoices: " + cnt);
            });
        }).start();
    }

    // ── Print ─────────────────────────────────────────────────────────────────

    private void printInvoice() {
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if (row == null) {
            showInfo("Select an invoice to print."); return;
        }
        String invId   = row.get(0);
        String date    = row.get(1);
        String cust    = row.get(2);
        String service = row.get(3);
        String base    = row.get(4);
        String tax     = row.get(5);
        String total   = row.get(6);

        String receipt = String.format(
                "╔══════════════════════════════════════════╗%n" +
                        "║         AUTOCARE PRO – TAX INVOICE       ║%n" +
                        "╠══════════════════════════════════════════╣%n" +
                        "║  Invoice No : %-28s║%n" +
                        "║  Date       : %-28s║%n" +
                        "║  Customer   : %-28s║%n" +
                        "║  Service    : %-28s║%n" +
                        "╠══════════════════════════════════════════╣%n" +
                        "║  Base Cost  : Rs %-25s║%n" +
                        "║  Tax (5%%)   : Rs %-25s║%n" +
                        "║  TOTAL      : Rs %-25s║%n" +
                        "╚══════════════════════════════════════════╝%n" +
                        "         Thank you for your business!",
                invId, date, cust, service, base, tax, total);

        TextArea ta = new TextArea(receipt);
        ta.setFont(Font.font("Consolas", 13));
        ta.setEditable(false);
        ta.setStyle("-fx-control-inner-background: " + StyleKit.BG_PANEL + "; " +
                "-fx-text-fill: " + StyleKit.TEXT_PRI + ";");
        ta.setPrefSize(500, 320);

        Dialog<Void> dlg = new Dialog<>();
        dlg.setTitle("Invoice Preview – " + invId);
        dlg.getDialogPane().setContent(ta);
        dlg.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.CLOSE);
        dlg.showAndWait();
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