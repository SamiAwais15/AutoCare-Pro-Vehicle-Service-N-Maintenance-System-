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
import java.util.*;

/**
 * Admin-only: Service Records with parts-used sub-panel and invoice generation.
 */
public class ServicePanel {

    private final MainWindow mainWindow;

    // Main table
    private TableView<ObservableList<String>> table;
    private TextField searchField;
    private int editingId = -1;

    // Form
    private TextField fServiceType, fDescription, fDate, fMileage, fCost;
    private ComboBox<String> fVehicle, fMechanic;
    private List<Integer> vehicleIds  = new ArrayList<>();
    private List<Integer> mechanicIds = new ArrayList<>();

    // Parts sub-panel
    private TableView<ObservableList<String>> partsTable;
    private ComboBox<String> fPart;
    private TextField fQty;
    private List<Integer> partIds       = new ArrayList<>();
    private List<Double>  partPrices    = new ArrayList<>();
    private List<Integer> partStockQtys = new ArrayList<>();

    private BorderPane root;

    public ServicePanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getRoot() { return root; }

    private void build() {
        root = new BorderPane();
        root.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        root.setTop(buildHeader());

        // Top half: table + form split
        SplitPane topSplit = new SplitPane(buildTableSection(), buildFormSection());
        topSplit.setDividerPositions(0.60);
        topSplit.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        // Bottom: parts panel
        VBox partsSection = buildPartsSection();

        SplitPane mainSplit = new SplitPane();
        mainSplit.setOrientation(javafx.geometry.Orientation.VERTICAL);
        mainSplit.getItems().addAll(topSplit, partsSection);
        mainSplit.setDividerPositions(0.58);
        mainSplit.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        root.setCenter(mainSplit);
    }

    // ── Header ────────────────────────────────────────────────────────────────

    private HBox buildHeader() {
        HBox h = StyleKit.pageHeader("Service Records");
        HBox right = new HBox(8);
        right.setAlignment(Pos.CENTER_RIGHT);
        Label fl = new Label("Vehicle ID:");
        fl.setTextFill(Color.web(StyleKit.TEXT_SEC));
        searchField = StyleKit.darkField();
        searchField.setPromptText("Filter by vehicle ID...");
        Button sr = StyleKit.accentBtn("Search");
        Button cl = StyleKit.outlineBtn("All");
        sr.setOnAction(e -> doSearch());
        cl.setOnAction(e -> { searchField.clear(); refresh(); });
        right.getChildren().addAll(fl, searchField, sr, cl);
        h.getChildren().add(right);
        return h;
    }

    // ── Table section ─────────────────────────────────────────────────────────

    private VBox buildTableSection() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(0, 8, 12, 24));
        panel.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        String[] cols = {"ID", "Service Type", "Vehicle", "Mechanic", "Date", "Mileage", "Cost (Rs)"};
        table = buildTable(cols);
        VBox.setVgrow(table, Priority.ALWAYS);

        // Color the cost column
        @SuppressWarnings("unchecked")
        TableColumn<ObservableList<String>, String> costColumn =
                (TableColumn<ObservableList<String>, String>) table.getColumns().get(6);

        costColumn.setCellFactory(tc ->
                new TableCell<ObservableList<String>, String>() {

                    @Override
                    protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);

                        if (empty || v == null) {
                            setText(null);
                            return;
                        }

                        setText(v);
                        setAlignment(Pos.CENTER_RIGHT);
                        setStyle("-fx-text-fill: " + StyleKit.ACCENT2 + ";");
                    }
                });

        table.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, row) -> { if (row != null) populateFormFromRow(row); });

        HBox btnRow = new HBox(8);
        Button del     = StyleKit.dangerBtn("🗑 Delete");
        Button invoice = StyleKit.accentBtn("📄 Generate Invoice");
        del.setOnAction(e     -> deleteSelected());
        invoice.setOnAction(e -> generateInvoice());
        btnRow.getChildren().addAll(del, invoice);

        panel.getChildren().addAll(table, btnRow);
        return panel;
    }

    // ── Form section ──────────────────────────────────────────────────────────

    private VBox buildFormSection() {
        VBox panel = StyleKit.formPanel("Service Details");
        panel.setPrefWidth(300);

        fServiceType = StyleKit.darkField();
        fDescription = StyleKit.darkField();
        fDate        = StyleKit.darkField();
        fDate.setText(new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()));
        fMileage = StyleKit.darkField();
        fCost    = StyleKit.darkField();
        fVehicle  = new ComboBox<>();
        fMechanic = new ComboBox<>();
        styleCombo(fVehicle); styleCombo(fMechanic);

        panel.getChildren().addAll(
                StyleKit.formRow("Service Type *",  fServiceType),
                StyleKit.formRow("Description",     fDescription),
                StyleKit.formRow("Date *",          fDate),
                StyleKit.formRow("Mileage",         fMileage),
                StyleKit.formRow("Cost (Rs)",       fCost),
                StyleKit.formRow("Vehicle *",       fVehicle),
                StyleKit.formRow("Mechanic",        fMechanic)
        );

        Button save = StyleKit.accentBtn("Save");
        Button clr  = StyleKit.outlineBtn("Clear");
        save.setOnAction(e -> saveRecord());
        clr.setOnAction(e  -> clearForm());
        panel.getChildren().add(new HBox(8, save, clr));
        return panel;
    }

    // ── Parts section ─────────────────────────────────────────────────────────

    private VBox buildPartsSection() {
        VBox panel = new VBox(14);
        panel.setPadding(new Insets(12, 24, 20, 24));
        panel.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        Label title = StyleKit.sectionLabel("Parts Used in Selected Service");
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: " + StyleKit.BORDER_CLR + ";");

        String[] pcols = {"Part Name", "Category", "Qty Used", "Unit Price (Rs)", "Line Total (Rs)"};
        partsTable = buildTable(pcols);
        partsTable.setPrefHeight(140);
        VBox.setVgrow(partsTable, Priority.ALWAYS);

        // Add-part controls
        HBox addRow = new HBox(16);
        addRow.setAlignment(Pos.CENTER_LEFT);
        addRow.setPadding(new Insets(12, 16, 12, 16));
        addRow.setStyle("-fx-background-color: " + StyleKit.BG_PANEL + "; " +
                "-fx-border-color: " + StyleKit.BORDER_CLR + "; -fx-border-radius: 5;");

        Label partLbl = StyleKit.bodyLabel("Part:");
        fPart = new ComboBox<>();
        fPart.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        fPart.setPrefWidth(300);

        Label qtyLbl = StyleKit.bodyLabel("Qty:");
        fQty = StyleKit.darkField();
        fQty.setText("1");
        fQty.setPrefWidth(70);

        Button addBtn = StyleKit.accentBtn("Add Part");
        addBtn.setOnAction(e -> addPartToService());

        addRow.getChildren().addAll(partLbl, fPart, qtyLbl, fQty, addBtn);
        panel.getChildren().addAll(title, sep, partsTable, addRow);
        return panel;
    }

    // ── Data / Refresh ────────────────────────────────────────────────────────

    public void refresh() {
        loadCombos();
        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            String sql = "SELECT sr.ServiceID, sr.ServiceType, " +
                    "v.LicensePlate||' '||v.Make AS VehicleInfo, " +
                    "NVL(m.FullName,'—') AS MechanicName, sr.ServiceDate, " +
                    "sr.Mileage, sr.TotalCost " +
                    "FROM SERVICE_RECORD sr " +
                    "JOIN VEHICLE v ON sr.VehicleID=v.VehicleID " +
                    "LEFT JOIN MECHANIC m ON sr.MechanicID=m.MechanicID " +
                    "ORDER BY sr.ServiceDate DESC";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                while (rs.next())
                    data.add(FXCollections.observableArrayList(
                            String.valueOf(rs.getInt(1)), nullSafe(rs.getString(2)),
                            nullSafe(rs.getString(3)), nullSafe(rs.getString(4)),
                            rs.getDate(5) != null ? sdf.format(rs.getDate(5)) : "",
                            String.valueOf(rs.getInt(6)),
                            String.format("%,.2f", rs.getDouble(7))
                    ));
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
            Platform.runLater(() -> { table.setItems(data); mainWindow.setStatus("Service records: " + data.size()); });
        }).start();
    }

    private void loadCombos() {
        new Thread(() -> {
            List<String>  vnames = new ArrayList<>(), mnames = new ArrayList<>(), pnames = new ArrayList<>();
            List<Integer> vids   = new ArrayList<>(), mids   = new ArrayList<>(), pids   = new ArrayList<>();
            List<Double>  prices = new ArrayList<>();
            List<Integer> stocks = new ArrayList<>();

            try (Connection con = DBConnection.getConnection()) {
                // Vehicles
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT VehicleID, LicensePlate, Make FROM VEHICLE ORDER BY LicensePlate");
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        vids.add(rs.getInt(1));
                        vnames.add(rs.getInt(1) + " - " + rs.getString(2) + " " + rs.getString(3));
                    }
                }
                // Mechanics
                mnames.add("-- None --"); mids.add(0);
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT MechanicID, FullName FROM MECHANIC ORDER BY FullName");
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) { mids.add(rs.getInt(1)); mnames.add(rs.getInt(1)+" - "+rs.getString(2)); }
                }
                // Parts
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT PartID, PartName, UnitPrice, StockQuantity FROM SPARE_PARTS ORDER BY PartName");
                     ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        pids.add(rs.getInt(1)); prices.add(rs.getDouble(3)); stocks.add(rs.getInt(4));
                        pnames.add(rs.getInt(1)+" - "+rs.getString(2)+" (Rs "+String.format("%.2f",rs.getDouble(3))+")");
                    }
                }
            } catch (SQLException ex) { /* silent */ }

            Platform.runLater(() -> {
                vehicleIds = vids; mechanicIds = mids;
                partIds = pids; partPrices = prices; partStockQtys = stocks;
                fVehicle.setItems(FXCollections.observableArrayList(vnames));
                if (!vnames.isEmpty()) fVehicle.setValue(vnames.get(0));
                fMechanic.setItems(FXCollections.observableArrayList(mnames));
                fMechanic.setValue(mnames.get(0));
                fPart.setItems(FXCollections.observableArrayList(pnames));
                if (!pnames.isEmpty()) fPart.setValue(pnames.get(0));
            });
        }).start();
    }

    private void doSearch() {
        String txt = searchField.getText().trim();
        if (txt.isEmpty()) { refresh(); return; }
        int vid; try { vid = Integer.parseInt(txt); } catch (NumberFormatException e) {
            showError("Enter a numeric Vehicle ID."); return; }
        final int fvid = vid;
        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            String sql = "SELECT sr.ServiceID, sr.ServiceType, " +
                    "v.LicensePlate||' '||v.Make, NVL(m.FullName,'—'), " +
                    "sr.ServiceDate, sr.Mileage, sr.TotalCost " +
                    "FROM SERVICE_RECORD sr JOIN VEHICLE v ON sr.VehicleID=v.VehicleID " +
                    "LEFT JOIN MECHANIC m ON sr.MechanicID=m.MechanicID " +
                    "WHERE sr.VehicleID=? ORDER BY sr.ServiceDate DESC";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, fvid);
                ResultSet rs = ps.executeQuery();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                while (rs.next())
                    data.add(FXCollections.observableArrayList(
                            String.valueOf(rs.getInt(1)), nullSafe(rs.getString(2)),
                            nullSafe(rs.getString(3)), nullSafe(rs.getString(4)),
                            rs.getDate(5)!=null?sdf.format(rs.getDate(5)):"",
                            String.valueOf(rs.getInt(6)), String.format("%,.2f",rs.getDouble(7))));
            } catch (SQLException ex) { Platform.runLater(() -> showError(ex.getMessage())); }
            Platform.runLater(() -> table.setItems(data));
        }).start();
    }

    private void populateFormFromRow(ObservableList<String> row) {
        editingId = Integer.parseInt(row.get(0));
        fServiceType.setText(row.get(1));
        fDate.setText(row.get(4));
        fMileage.setText(row.get(5));
        fCost.setText(row.get(6).replace(",", ""));
        loadPartsForService(editingId);
    }

    private void loadPartsForService(int serviceId) {
        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            String sql = "SELECT sp.PartName, sp.Category, spt.QuantityUsed, sp.UnitPrice, " +
                    "spt.QuantityUsed * sp.UnitPrice AS LineTotal " +
                    "FROM SERVICE_PART spt JOIN SPARE_PARTS sp ON spt.PartID=sp.PartID " +
                    "WHERE spt.ServiceID=?";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, serviceId);
                ResultSet rs = ps.executeQuery();
                while (rs.next())
                    data.add(FXCollections.observableArrayList(
                            nullSafe(rs.getString(1)), nullSafe(rs.getString(2)),
                            String.valueOf(rs.getInt(3)),
                            String.format("Rs %,.2f", rs.getDouble(4)),
                            String.format("Rs %,.2f", rs.getDouble(5))
                    ));
            } catch (SQLException ex) { /* silent */ }
            Platform.runLater(() -> partsTable.setItems(data));
        }).start();
    }

    // ── CRUD ──────────────────────────────────────────────────────────────────

    private void saveRecord() {
        String type = fServiceType.getText().trim(), dateStr = fDate.getText().trim();
        if (type.isEmpty() || dateStr.isEmpty()) { showError("Service Type and Date required."); return; }
        java.sql.Date sqlDate;
        try { sqlDate = new java.sql.Date(new SimpleDateFormat("yyyy-MM-dd").parse(dateStr).getTime()); }
        catch (Exception ex) { showError("Invalid date. Use yyyy-MM-dd"); return; }
        int vIdx = fVehicle.getSelectionModel().getSelectedIndex();
        if (vIdx < 0 || vehicleIds.isEmpty()) { showError("Select a vehicle."); return; }
        int vid = vehicleIds.get(vIdx);
        int mIdx = fMechanic.getSelectionModel().getSelectedIndex();
        int mid = (mIdx > 0 && mechanicIds.size() > mIdx) ? mechanicIds.get(mIdx) : 0;
        double cost = 0;
        try { if (!fCost.getText().trim().isEmpty()) cost = Double.parseDouble(fCost.getText().trim()); }
        catch (NumberFormatException e) { showError("Cost must be a number."); return; }
        int mileage = 0;
        try { if (!fMileage.getText().trim().isEmpty()) mileage = Integer.parseInt(fMileage.getText().trim()); }
        catch (NumberFormatException e) { showError("Mileage must be a number."); return; }
        final double fc = cost; final int fm = mileage, fvid = vid, fmid = mid;
        new Thread(() -> {
            try (Connection con = DBConnection.getConnection()) {
                if (editingId < 0) {
                    String sql = "INSERT INTO SERVICE_RECORD (ServiceType,Description,ServiceDate,Mileage,TotalCost,VehicleID,MechanicID) VALUES(?,?,?,?,?,?,?)";
                    PreparedStatement ps = con.prepareStatement(sql);
                    ps.setString(1,type); ps.setString(2,fDescription.getText().trim());
                    ps.setDate(3,sqlDate); ps.setInt(4,fm); ps.setDouble(5,fc);
                    ps.setInt(6,fvid);
                    if (fmid > 0) ps.setInt(7,fmid); else ps.setNull(7,java.sql.Types.INTEGER);
                    ps.executeUpdate();
                } else {
                    PreparedStatement ps = con.prepareStatement(
                            "UPDATE SERVICE_RECORD SET ServiceType=?,Description=?,ServiceDate=?,Mileage=?,TotalCost=?,VehicleID=?,MechanicID=? WHERE ServiceID=?");
                    ps.setString(1,type); ps.setString(2,fDescription.getText().trim());
                    ps.setDate(3,sqlDate); ps.setInt(4,fm); ps.setDouble(5,fc);
                    ps.setInt(6,fvid);
                    if (fmid>0) ps.setInt(7,fmid); else ps.setNull(7,java.sql.Types.INTEGER);
                    ps.setInt(8,editingId); ps.executeUpdate();
                }
                Platform.runLater(() -> { showInfo("Service record saved!"); clearForm(); refresh(); });
            } catch (SQLException ex) { Platform.runLater(() -> showError(ex.getMessage())); }
        }).start();
    }

    private void addPartToService() {
        if (editingId < 0) { showError("Save the service record first."); return; }
        int pIdx = fPart.getSelectionModel().getSelectedIndex();
        if (pIdx < 0 || partIds.isEmpty()) { showError("Select a part."); return; }
        int qty; try { qty = Integer.parseInt(fQty.getText().trim()); if (qty<=0) throw new NumberFormatException(); }
        catch (NumberFormatException e) { showError("Qty must be a positive number."); return; }
        int stock = partStockQtys.get(pIdx);
        if (stock < qty) { showError("Insufficient stock. Available: " + stock); return; }
        int pid = partIds.get(pIdx); double price = partPrices.get(pIdx);
        final int fqty = qty; final int fpid = pid; final double fprice = price;
        final int feid = editingId;
        new Thread(() -> {
            try (Connection con = DBConnection.getConnection()) {
                PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO SERVICE_PART (ServiceID,PartID,QuantityUsed,Price) VALUES(?,?,?,?)");
                ps.setInt(1,feid); ps.setInt(2,fpid); ps.setInt(3,fqty); ps.setDouble(4,fprice*fqty);
                ps.executeUpdate();
                PreparedStatement ps2 = con.prepareStatement(
                        "UPDATE SERVICE_RECORD SET TotalCost=TotalCost+? WHERE ServiceID=?");
                ps2.setDouble(1,fprice*fqty); ps2.setInt(2,feid); ps2.executeUpdate();
                Platform.runLater(() -> { showInfo("Part added!"); loadPartsForService(feid); refresh(); });
            } catch (SQLException ex) { Platform.runLater(() -> showError(ex.getMessage())); }
        }).start();
    }

    private void deleteSelected() {
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if (row == null) { showError("Select a record."); return; }
        int id = Integer.parseInt(row.get(0));
        Alert c = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete service record #" + id + " and its parts?", ButtonType.YES, ButtonType.NO);
        c.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        c.showAndWait().ifPresent(bt -> { if (bt==ButtonType.YES) {
            new Thread(() -> {
                try (Connection con=DBConnection.getConnection()) {
                    // Delete child records first to avoid FK integrity constraint violations
                    con.prepareStatement("DELETE FROM INVOICE WHERE ServiceID="+id).executeUpdate();
                    con.prepareStatement("DELETE FROM SERVICE_PART WHERE ServiceID="+id).executeUpdate();
                    con.prepareStatement("DELETE FROM SERVICE_RECORD WHERE ServiceID="+id).executeUpdate();
                    Platform.runLater(() -> { clearForm(); refresh(); });
                } catch (SQLException ex) { Platform.runLater(() -> showError(ex.getMessage())); }
            }).start();
        }});
    }

    private void generateInvoice() {
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if (row == null) { showError("Select a service record first."); return; }
        int sid = Integer.parseInt(row.get(0));
        double base; try { base = Double.parseDouble(row.get(6).replace(",","")); } catch (Exception e) { base=0; }
        final double fbase = base; final int fsid = sid;
        new Thread(() -> {
            try (Connection con = DBConnection.getConnection()) {
                ResultSet rs = con.createStatement().executeQuery(
                        "SELECT c.CustomerID FROM SERVICE_RECORD sr " +
                                "JOIN VEHICLE v ON sr.VehicleID=v.VehicleID " +
                                "JOIN CUSTOMER c ON v.CustomerID=c.CustomerID WHERE sr.ServiceID="+fsid);
                if (!rs.next()) { Platform.runLater(() -> showError("Could not determine customer.")); return; }
                int custId = rs.getInt(1); rs.close();
                double tax = fbase * 0.05, total = fbase + tax;
                PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO INVOICE (ServiceID,CustomerID,InvoiceDate,TaxAmount,TotalAmount) VALUES(?,?,SYSDATE,?,?)");
                ps.setInt(1,fsid); ps.setInt(2,custId); ps.setDouble(3,tax); ps.setDouble(4,total);
                ps.executeUpdate();
                Platform.runLater(() -> {
                    showInfo(String.format("Invoice generated!%n%nBase : Rs %,.2f%nTax  : Rs %,.2f%nTotal: Rs %,.2f",fbase,tax,total));
                    mainWindow.setStatus("Invoice generated for Service #"+fsid);
                });
            } catch (SQLException ex) { Platform.runLater(() -> showError(ex.getMessage())); }
        }).start();
    }

    private void clearForm() {
        editingId=-1; fServiceType.clear(); fDescription.clear();
        fDate.setText(new SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date()));
        fMileage.clear(); fCost.clear();
        if (!fVehicle.getItems().isEmpty()) fVehicle.getSelectionModel().selectFirst();
        if (!fMechanic.getItems().isEmpty()) fMechanic.getSelectionModel().selectFirst();
        partsTable.getItems().clear();
        table.getSelectionModel().clearSelection();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    @SuppressWarnings("unchecked")
    private TableView<ObservableList<String>> buildTable(String[] cols) {
        TableView<ObservableList<String>> tv = new TableView<>();
        tv.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setEditable(false);
        for (int i=0;i<cols.length;i++) {
            final int idx=i;
            TableColumn<ObservableList<String>,String> col=new TableColumn<>(cols[i]);
            col.setCellValueFactory(p->new SimpleStringProperty(idx<p.getValue().size()?p.getValue().get(idx):""));
            tv.getColumns().add(col);
        }
        return tv;
    }

    private void styleCombo(ComboBox<String> c) {
        c.setStyle("-fx-background-color: "+StyleKit.BG_CARD+"; -fx-border-color: "+StyleKit.BORDER_CLR+";");
        c.setMaxWidth(Double.MAX_VALUE);
    }

    private String nullSafe(String s) { return s!=null?s:""; }
    private void showError(String m) { Alert a=new Alert(Alert.AlertType.ERROR,m,ButtonType.OK); a.getDialogPane().setStyle("-fx-background-color:"+StyleKit.BG_PANEL+";"); a.showAndWait(); }
    private void showInfo(String m)  { Alert a=new Alert(Alert.AlertType.INFORMATION,m,ButtonType.OK); a.getDialogPane().setStyle("-fx-background-color:"+StyleKit.BG_PANEL+";"); a.showAndWait(); }
}