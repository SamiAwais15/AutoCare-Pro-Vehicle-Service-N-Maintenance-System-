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

import java.sql.*;

/** Admin-only: full customer CRUD in JavaFX. */
import java.sql.*;

/** Admin-only: full customer CRUD in JavaFX. */
public class CustomerPanel {

    private final MainWindow mainWindow;

    private TableView<ObservableList<String>> table;
    private TextField searchField;
    private TextField fName, fPhone, fEmail, fCnic;
    private ComboBox<String> fType;
    private int editingId = -1;

    private BorderPane root;

    public CustomerPanel(MainWindow mainWindow) {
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
        HBox header = StyleKit.pageHeader("Customer Management");
        HBox right = new HBox(8);
        right.setAlignment(Pos.CENTER_RIGHT);
        searchField = StyleKit.darkField();
        searchField.setPromptText("Search customers...");
        searchField.setPrefWidth(220);
        Button srch = StyleKit.accentBtn("Search");
        Button clr  = StyleKit.outlineBtn("Clear");
        srch.setOnAction(e -> doSearch());
        clr.setOnAction(e  -> { searchField.clear(); refresh(); });
        searchField.setOnAction(e -> doSearch());
        right.getChildren().addAll(searchField, srch, clr);
        header.getChildren().add(right);
        return header;
    }

    private VBox buildTableSection() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(0, 12, 16, 24));
        panel.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        String[] cols = {"ID", "Full Name", "Phone", "Email", "CNIC", "Type"};
        table = buildTable(cols);
        VBox.setVgrow(table, Priority.ALWAYS);

        table.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (row != null) populateFormFromRow(row);
        });

        Button del = StyleKit.dangerBtn("🗑 Delete Selected");
        del.setOnAction(e -> deleteSelected());

        panel.getChildren().addAll(table, del);
        return panel;
    }

    private VBox buildFormSection() {
        VBox panel = StyleKit.formPanel("Customer Details");
        panel.setPrefWidth(300);

        fName  = StyleKit.darkField();
        fPhone = StyleKit.darkField();
        fEmail = StyleKit.darkField();
        fCnic  = StyleKit.darkField();
        fType  = StyleKit.darkCombo("Regular", "VIP", "Corporate");

        panel.getChildren().addAll(
                StyleKit.formRow("Full Name *",     fName),
                StyleKit.formRow("Phone *",         fPhone),
                StyleKit.formRow("Email",           fEmail),
                StyleKit.formRow("CNIC *",          fCnic),
                StyleKit.formRow("Customer Type",   fType)
        );

        Button save = StyleKit.accentBtn("Save");
        Button clr  = StyleKit.outlineBtn("Clear");
        save.setOnAction(e -> saveCustomer());
        clr.setOnAction(e  -> clearForm());
        HBox btnRow = new HBox(8, save, clr);
        panel.getChildren().add(btnRow);
        return panel;
    }

    public void refresh() {
        doQuery("SELECT CustomerID, FullName, PhoneNumber, Email, CNIC, CustomerType " +
                "FROM CUSTOMER ORDER BY FullName");
    }

    private void doSearch() {
        String kw = searchField.getText().trim();
        if (kw.isEmpty()) { refresh(); return; }
        doQuery("SELECT CustomerID, FullName, PhoneNumber, Email, CNIC, CustomerType " +
                "FROM CUSTOMER WHERE UPPER(FullName) LIKE UPPER('%" + kw + "%') " +
                "OR UPPER(PhoneNumber) LIKE UPPER('%" + kw + "%') " +
                "OR UPPER(Email) LIKE UPPER('%" + kw + "%') ORDER BY FullName");
    }

    private void doQuery(String sql) {
        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    data.add(FXCollections.observableArrayList(
                            String.valueOf(rs.getInt(1)),
                            nullSafe(rs.getString(2)),
                            nullSafe(rs.getString(3)),
                            nullSafe(rs.getString(4)),
                            nullSafe(rs.getString(5)),
                            nullSafe(rs.getString(6))
                    ));
                }
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
            Platform.runLater(() -> {
                table.setItems(data);
                mainWindow.setStatus("Customers: " + data.size());
            });
        }).start();
    }

    private void saveCustomer() {
        String name  = fName.getText().trim();
        String phone = fPhone.getText().trim();
        String cnic  = fCnic.getText().trim();
        if (name.isEmpty() || phone.isEmpty() || cnic.isEmpty()) {
            showError("Name, Phone, and CNIC are required."); return;
        }
        new Thread(() -> {
            try (Connection con = DBConnection.getConnection()) {
                if (editingId < 0) {
                    // Insert customer
                    PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO CUSTOMER (FullName, PhoneNumber, Email, CNIC, CustomerType) " +
                                    "VALUES (?,?,?,?,?)");
                    ps.setString(1, name); ps.setString(2, phone);
                    ps.setString(3, fEmail.getText().trim());
                    ps.setString(4, cnic); ps.setString(5, fType.getValue());
                    ps.executeUpdate();

                    // Retrieve the new CustomerID
                    ResultSet rsId = con.createStatement().executeQuery(
                            "SELECT seq_customer.CURRVAL FROM DUAL");
                    int newCustId = rsId.next() ? rsId.getInt(1) : -1;
                    rsId.close();

                    if (newCustId > 0) {
                        // Auto-generate username: firstname.lastname (lowercased, spaces → dot)
                        String[] parts = name.toLowerCase().trim().split("\\s+", 2);
                        String username = parts.length > 1
                                ? parts[0] + "." + parts[1].replace(" ", "")
                                : parts[0];

                        // Make username unique by appending ID if it already exists
                        ResultSet chk = con.createStatement().executeQuery(
                                "SELECT COUNT(*) FROM APP_USER WHERE Username='" + username + "'");
                        chk.next();
                        if (chk.getInt(1) > 0) username = username + newCustId;
                        chk.close();

                        PreparedStatement psUser = con.prepareStatement(
                                "INSERT INTO APP_USER (Username, Password, Role, CustomerID) " +
                                        "VALUES (?,?,?,?)");
                        psUser.setString(1, username);
                        psUser.setString(2, "customer123");   // default password
                        psUser.setString(3, "USER");
                        psUser.setInt(4, newCustId);
                        psUser.executeUpdate();

                        final String uname = username;
                        Platform.runLater(() ->
                                showInfo("Customer saved!\n\nLogin credentials created:\n" +
                                        "  Username : " + uname + "\n" +
                                        "  Password : customer123\n\n" +
                                        "The customer can now log in with these credentials.")
                        );
                    }
                } else {
                    PreparedStatement ps = con.prepareStatement(
                            "UPDATE CUSTOMER SET FullName=?, PhoneNumber=?, Email=?, CNIC=?, CustomerType=? " +
                                    "WHERE CustomerID=?");
                    ps.setString(1, name); ps.setString(2, phone);
                    ps.setString(3, fEmail.getText().trim());
                    ps.setString(4, cnic); ps.setString(5, fType.getValue());
                    ps.setInt(6, editingId);
                    ps.executeUpdate();
                }
                Platform.runLater(() -> { clearForm(); refresh(); });
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
        }).start();
    }

    private void deleteSelected() {
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if (row == null) { showError("Select a customer."); return; }
        int id = Integer.parseInt(row.get(0));
        String name = row.get(1);
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete customer \"" + name + "\"?\nThis will cascade-delete their vehicles, appointments, and invoices.",
                ButtonType.YES, ButtonType.NO);
        confirm.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        confirm.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                new Thread(() -> {
                    try (Connection con = DBConnection.getConnection()) {
                        // Delete child records in dependency order to avoid FK violations
                        PreparedStatement delInv = con.prepareStatement(
                                "DELETE FROM INVOICE WHERE CustomerID=?");
                        delInv.setInt(1, id); delInv.executeUpdate();

                        // Get vehicle IDs for this customer to cascade service/appointment deletes
                        PreparedStatement selV = con.prepareStatement(
                                "SELECT VehicleID FROM VEHICLE WHERE CustomerID=?");
                        selV.setInt(1, id);
                        java.sql.ResultSet rv = selV.executeQuery();
                        while (rv.next()) {
                            int vid = rv.getInt(1);
                            // Delete service parts & records linked to this vehicle
                            con.prepareStatement(
                                    "DELETE FROM SERVICE_PART WHERE ServiceID IN " +
                                            "(SELECT ServiceID FROM SERVICE_RECORD WHERE VehicleID=" + vid + ")"
                            ).executeUpdate();
                            con.prepareStatement(
                                    "DELETE FROM SERVICE_RECORD WHERE VehicleID=" + vid
                            ).executeUpdate();
                        }
                        rv.close();

                        PreparedStatement delAppt = con.prepareStatement(
                                "DELETE FROM APPOINTMENT WHERE CustomerID=?");
                        delAppt.setInt(1, id); delAppt.executeUpdate();

                        PreparedStatement delVeh = con.prepareStatement(
                                "DELETE FROM VEHICLE WHERE CustomerID=?");
                        delVeh.setInt(1, id); delVeh.executeUpdate();

                        PreparedStatement delUser = con.prepareStatement(
                                "DELETE FROM APP_USER WHERE CustomerID=?");
                        delUser.setInt(1, id); delUser.executeUpdate();

                        PreparedStatement ps = con.prepareStatement(
                                "DELETE FROM CUSTOMER WHERE CustomerID=?");
                        ps.setInt(1, id); ps.executeUpdate();

                        Platform.runLater(() -> { refresh(); clearForm(); });
                    } catch (SQLException ex) {
                        Platform.runLater(() -> showError(ex.getMessage()));
                    }
                }).start();
            }
        });
    }

    private void populateFormFromRow(ObservableList<String> row) {
        editingId = Integer.parseInt(row.get(0));
        fName.setText(row.get(1));  fPhone.setText(row.get(2));
        fEmail.setText(row.get(3)); fCnic.setText(row.get(4));
        fType.setValue(row.get(5));
    }

    private void clearForm() {
        editingId = -1;
        fName.clear(); fPhone.clear(); fEmail.clear(); fCnic.clear();
        fType.setValue("Regular");
        table.getSelectionModel().clearSelection();
    }

    @SuppressWarnings("unchecked")
    private TableView<ObservableList<String>> buildTable(String[] cols) {
        TableView<ObservableList<String>> tv = new TableView<>();
        tv.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setEditable(false);
        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(p -> {
                ObservableList<String> r = p.getValue();
                return new SimpleStringProperty(idx < r.size() ? r.get(idx) : "");
            });
            tv.getColumns().add(col);
        }
        return tv;
    }

    private String nullSafe(String s) { return s != null ? s : ""; }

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