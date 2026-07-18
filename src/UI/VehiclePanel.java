package UI;


import util.DBConnection;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.sql.*;
import java.util.*;

/** Admin-only: full vehicle CRUD in JavaFX. */
public class VehiclePanel {

    private final MainWindow mainWindow;
    private TableView<ObservableList<String>> table;
    private TextField searchField;
    private TextField fPlate, fMake, fModel, fYear, fColor;
    private ComboBox<String> fCustomer;
    private List<Integer> customerIds = new ArrayList<>();
    private int editingId = -1;
    private BorderPane root;

    public VehiclePanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getRoot() { return root; }

    private void build() {
        root = new BorderPane();
        root.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        root.setTop(buildHeader());
        SplitPane split = new SplitPane(buildTableSection(), buildFormSection());
        split.setDividerPositions(0.62);
        split.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        root.setCenter(split);
    }

    private HBox buildHeader() {
        HBox header = StyleKit.pageHeader("Vehicle Management");
        HBox right = new HBox(8);
        right.setAlignment(Pos.CENTER_RIGHT);
        searchField = StyleKit.darkField();
        searchField.setPromptText("Search vehicles...");
        Button srch = StyleKit.accentBtn("Search");
        Button clr  = StyleKit.outlineBtn("Clear");
        srch.setOnAction(e -> doSearch());
        clr.setOnAction(e  -> { searchField.clear(); refresh(); });
        right.getChildren().addAll(searchField, srch, clr);
        header.getChildren().add(right);
        return header;
    }

    private VBox buildTableSection() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(0, 12, 16, 24));
        panel.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        String[] cols = {"ID", "License Plate", "Make", "Model", "Year", "Color", "Owner"};
        table = buildTable(cols);
        VBox.setVgrow(table, Priority.ALWAYS);
        table.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, row) -> { if (row != null) populateFormFromRow(row); });
        Button del = StyleKit.dangerBtn("🗑 Delete");
        del.setOnAction(e -> deleteSelected());
        panel.getChildren().addAll(table, del);
        return panel;
    }

    private VBox buildFormSection() {
        VBox panel = StyleKit.formPanel("Vehicle Details");
        fPlate = StyleKit.darkField(); fMake = StyleKit.darkField();
        fModel = StyleKit.darkField(); fYear = StyleKit.darkField();
        fColor = StyleKit.darkField();
        fCustomer = new ComboBox<>();
        fCustomer.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        fCustomer.setMaxWidth(Double.MAX_VALUE);
        panel.getChildren().addAll(
                StyleKit.formRow("License Plate *", fPlate),
                StyleKit.formRow("Make *",          fMake),
                StyleKit.formRow("Model *",         fModel),
                StyleKit.formRow("Year *",          fYear),
                StyleKit.formRow("Color",           fColor),
                StyleKit.formRow("Owner *",         fCustomer)
        );
        Button save = StyleKit.accentBtn("Save");
        Button clr  = StyleKit.outlineBtn("Clear");
        save.setOnAction(e -> saveVehicle());
        clr.setOnAction(e  -> clearForm());
        panel.getChildren().add(new HBox(8, save, clr));
        return panel;
    }

    public void refresh() {
        loadCustomerCombo();
        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            String sql = "SELECT v.VehicleID, v.LicensePlate, v.Make, v.Model, v.YearOfManufacture, " +
                    "v.Color, c.FullName FROM VEHICLE v JOIN CUSTOMER c ON v.CustomerID=c.CustomerID ORDER BY v.LicensePlate";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    data.add(FXCollections.observableArrayList(
                            String.valueOf(rs.getInt(1)), nullSafe(rs.getString(2)),
                            nullSafe(rs.getString(3)), nullSafe(rs.getString(4)),
                            nullSafe(rs.getString(5)), nullSafe(rs.getString(6)),
                            nullSafe(rs.getString(7))));
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
            Platform.runLater(() -> { table.setItems(data); mainWindow.setStatus("Vehicles: "+data.size()); });
        }).start();
    }

    private void doSearch() {
        String kw = searchField.getText().trim();
        if (kw.isEmpty()) { refresh(); return; }
        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            String sql = "SELECT v.VehicleID, v.LicensePlate, v.Make, v.Model, v.YearOfManufacture, " +
                    "v.Color, c.FullName FROM VEHICLE v JOIN CUSTOMER c ON v.CustomerID=c.CustomerID " +
                    "WHERE UPPER(v.LicensePlate) LIKE UPPER('%"+kw+"%') OR UPPER(v.Make) LIKE UPPER('%"+kw+"%') " +
                    "OR UPPER(c.FullName) LIKE UPPER('%"+kw+"%') ORDER BY v.LicensePlate";
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    data.add(FXCollections.observableArrayList(
                            String.valueOf(rs.getInt(1)), nullSafe(rs.getString(2)),
                            nullSafe(rs.getString(3)), nullSafe(rs.getString(4)),
                            nullSafe(rs.getString(5)), nullSafe(rs.getString(6)), nullSafe(rs.getString(7))));
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
            Platform.runLater(() -> table.setItems(data));
        }).start();
    }

    private void loadCustomerCombo() {
        new Thread(() -> {
            List<String> names = new ArrayList<>();
            List<Integer> ids  = new ArrayList<>();
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(
                         "SELECT CustomerID, FullName FROM CUSTOMER ORDER BY FullName");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) { ids.add(rs.getInt(1)); names.add(rs.getInt(1)+" - "+rs.getString(2)); }
            } catch (SQLException ex) { /* silent */ }
            Platform.runLater(() -> {
                customerIds = ids;
                fCustomer.setItems(FXCollections.observableArrayList(names));
                if (!names.isEmpty()) fCustomer.setValue(names.get(0));
            });
        }).start();
    }

    private void saveVehicle() {
        String plate = fPlate.getText().trim(), make = fMake.getText().trim(),
                model = fModel.getText().trim(), yr   = fYear.getText().trim();
        if (plate.isEmpty()||make.isEmpty()||model.isEmpty()||yr.isEmpty()) {
            showError("Plate, Make, Model, Year are required."); return; }
        int year; try { year = Integer.parseInt(yr); }
        catch (NumberFormatException e) { showError("Year must be a number."); return; }
        int idx = fCustomer.getSelectionModel().getSelectedIndex();
        if (idx < 0 || customerIds.isEmpty()) { showError("Select an owner."); return; }
        int custId = customerIds.get(idx);
        new Thread(() -> {
            try (Connection con = DBConnection.getConnection()) {
                if (editingId < 0) {
                    PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO VEHICLE (LicensePlate,Make,Model,YearOfManufacture,Color,CustomerID) VALUES(?,?,?,?,?,?)");
                    ps.setString(1,plate); ps.setString(2,make); ps.setString(3,model);
                    ps.setInt(4,year); ps.setString(5,fColor.getText().trim()); ps.setInt(6,custId);
                    ps.executeUpdate();
                } else {
                    PreparedStatement ps = con.prepareStatement(
                            "UPDATE VEHICLE SET LicensePlate=?,Make=?,Model=?,YearOfManufacture=?,Color=?,CustomerID=? WHERE VehicleID=?");
                    ps.setString(1,plate); ps.setString(2,make); ps.setString(3,model);
                    ps.setInt(4,year); ps.setString(5,fColor.getText().trim()); ps.setInt(6,custId); ps.setInt(7,editingId);
                    ps.executeUpdate();
                }
                Platform.runLater(() -> { showInfo("Vehicle saved!"); clearForm(); refresh(); });
            } catch (SQLException ex) { Platform.runLater(() -> showError(ex.getMessage())); }
        }).start();
    }

    private void deleteSelected() {
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if (row == null) return;
        int id = Integer.parseInt(row.get(0));
        Alert c = new Alert(Alert.AlertType.CONFIRMATION, "Delete vehicle?", ButtonType.YES, ButtonType.NO);
        c.getDialogPane().setStyle("-fx-background-color: "+StyleKit.BG_PANEL+";");
        c.showAndWait().ifPresent(bt -> { if (bt==ButtonType.YES) {
            new Thread(() -> {
                try (Connection con=DBConnection.getConnection()) {
                    // Delete child records in order before deleting the vehicle
                    con.prepareStatement(
                            "DELETE FROM INVOICE WHERE ServiceID IN " +
                                    "(SELECT ServiceID FROM SERVICE_RECORD WHERE VehicleID=" + id + ")"
                    ).executeUpdate();
                    con.prepareStatement(
                            "DELETE FROM SERVICE_PART WHERE ServiceID IN " +
                                    "(SELECT ServiceID FROM SERVICE_RECORD WHERE VehicleID=" + id + ")"
                    ).executeUpdate();
                    con.prepareStatement(
                            "DELETE FROM SERVICE_RECORD WHERE VehicleID=" + id
                    ).executeUpdate();
                    con.prepareStatement(
                            "DELETE FROM APPOINTMENT WHERE VehicleID=" + id
                    ).executeUpdate();
                    PreparedStatement ps=con.prepareStatement("DELETE FROM VEHICLE WHERE VehicleID=?");
                    ps.setInt(1,id); ps.executeUpdate();
                    Platform.runLater(() -> { refresh(); clearForm(); });
                } catch (SQLException ex) { Platform.runLater(() -> showError(ex.getMessage())); }
            }).start();
        }});
    }

    private void populateFormFromRow(ObservableList<String> row) {
        editingId=Integer.parseInt(row.get(0)); fPlate.setText(row.get(1));
        fMake.setText(row.get(2)); fModel.setText(row.get(3));
        fYear.setText(row.get(4)); fColor.setText(row.get(5));
    }

    private void clearForm() {
        editingId=-1; fPlate.clear(); fMake.clear(); fModel.clear();
        fYear.clear(); fColor.clear(); table.getSelectionModel().clearSelection();
    }

    @SuppressWarnings("unchecked")
    private TableView<ObservableList<String>> buildTable(String[] cols) {
        TableView<ObservableList<String>> tv = new TableView<>();
        tv.setStyle("-fx-background-color: "+StyleKit.BG_CARD+";");
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setEditable(false);
        for (int i=0;i<cols.length;i++) {
            final int idx=i;
            TableColumn<ObservableList<String>,String> col=new TableColumn<>(cols[i]);
            col.setCellValueFactory(p -> new SimpleStringProperty(idx<p.getValue().size()?p.getValue().get(idx):""));
            tv.getColumns().add(col);
        }
        return tv;
    }

    private String nullSafe(String s) { return s!=null?s:""; }
    private void showError(String m) { Alert a=new Alert(Alert.AlertType.ERROR,m,ButtonType.OK); a.getDialogPane().setStyle("-fx-background-color:"+StyleKit.BG_PANEL+";"); a.showAndWait(); }
    private void showInfo(String m)  { Alert a=new Alert(Alert.AlertType.INFORMATION,m,ButtonType.OK); a.getDialogPane().setStyle("-fx-background-color:"+StyleKit.BG_PANEL+";"); a.showAndWait(); }
}