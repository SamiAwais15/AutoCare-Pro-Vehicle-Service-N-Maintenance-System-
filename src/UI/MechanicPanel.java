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

/** Admin-only: mechanic CRUD. */
public class MechanicPanel {

    private final MainWindow mainWindow;
    private TableView<ObservableList<String>> table;
    private TextField searchField, fName, fSpec, fPhone, fExp;
    private ComboBox<String> fShift;
    private int editingId = -1;
    private BorderPane root;

    public MechanicPanel(MainWindow mainWindow) {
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
        HBox h = StyleKit.pageHeader("Mechanic Management");
        HBox right = new HBox(8);
        right.setAlignment(Pos.CENTER_RIGHT);
        searchField = StyleKit.darkField();
        searchField.setPromptText("Search mechanics...");
        Button s = StyleKit.accentBtn("Search");
        Button c = StyleKit.outlineBtn("Clear");
        s.setOnAction(e -> doSearch());
        c.setOnAction(e -> { searchField.clear(); refresh(); });
        right.getChildren().addAll(searchField, s, c);
        h.getChildren().add(right);
        return h;
    }

    private VBox buildTableSection() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(0, 12, 16, 24));
        panel.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        String[] cols = {"ID", "Name", "Specialization", "Phone", "Experience", "Shift"};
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
        VBox panel = StyleKit.formPanel("Mechanic Details");
        fName  = StyleKit.darkField(); fSpec  = StyleKit.darkField();
        fPhone = StyleKit.darkField(); fExp   = StyleKit.darkField();
        fShift = StyleKit.darkCombo("Shift-1", "Shift-2", "Shift-3");
        panel.getChildren().addAll(
                StyleKit.formRow("Full Name *",          fName),
                StyleKit.formRow("Specialization",       fSpec),
                StyleKit.formRow("Phone",                fPhone),
                StyleKit.formRow("Experience (Years)",   fExp),
                StyleKit.formRow("Shift",                fShift)
        );
        Button save = StyleKit.accentBtn("Save");
        Button clr  = StyleKit.outlineBtn("Clear");
        save.setOnAction(e -> saveMechanic());
        clr.setOnAction(e  -> clearForm());
        panel.getChildren().add(new HBox(8, save, clr));
        return panel;
    }

    public void refresh() {
        doQuery("SELECT MechanicID, FullName, Specialization, PhoneNumber, YearsOfExperience, ShiftNumber " +
                "FROM MECHANIC ORDER BY FullName");
    }

    private void doSearch() {
        String kw = searchField.getText().trim();
        if (kw.isEmpty()) { refresh(); return; }
        doQuery("SELECT MechanicID, FullName, Specialization, PhoneNumber, YearsOfExperience, ShiftNumber " +
                "FROM MECHANIC WHERE UPPER(FullName) LIKE UPPER('%" + kw + "%') " +
                "OR UPPER(Specialization) LIKE UPPER('%" + kw + "%') ORDER BY FullName");
    }

    private void doQuery(String sql) {
        new Thread(() -> {
            ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
            try (Connection con = DBConnection.getConnection();
                 PreparedStatement ps = con.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    data.add(FXCollections.observableArrayList(
                            String.valueOf(rs.getInt(1)), nullSafe(rs.getString(2)),
                            nullSafe(rs.getString(3)), nullSafe(rs.getString(4)),
                            rs.getInt(5) + " yrs", nullSafe(rs.getString(6))));
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
            Platform.runLater(() -> { table.setItems(data); mainWindow.setStatus("Mechanics: " + data.size()); });
        }).start();
    }

    private void saveMechanic() {
        String name = fName.getText().trim();
        if (name.isEmpty()) { showError("Name is required."); return; }
        int exp = 0;
        try { if (!fExp.getText().trim().isEmpty()) exp = Integer.parseInt(fExp.getText().trim()); }
        catch (NumberFormatException e) { showError("Experience must be a number."); return; }
        final int fexp = exp;
        new Thread(() -> {
            try (Connection con = DBConnection.getConnection()) {
                if (editingId < 0) {
                    PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO MECHANIC (FullName,Specialization,PhoneNumber,YearsOfExperience,ShiftNumber) VALUES(?,?,?,?,?)");
                    ps.setString(1,name); ps.setString(2,fSpec.getText().trim());
                    ps.setString(3,fPhone.getText().trim()); ps.setInt(4,fexp); ps.setString(5,fShift.getValue());
                    ps.executeUpdate();
                } else {
                    PreparedStatement ps = con.prepareStatement(
                            "UPDATE MECHANIC SET FullName=?,Specialization=?,PhoneNumber=?,YearsOfExperience=?,ShiftNumber=? WHERE MechanicID=?");
                    ps.setString(1,name); ps.setString(2,fSpec.getText().trim());
                    ps.setString(3,fPhone.getText().trim()); ps.setInt(4,fexp); ps.setString(5,fShift.getValue()); ps.setInt(6,editingId);
                    ps.executeUpdate();
                }
                Platform.runLater(() -> { showInfo("Mechanic saved!"); clearForm(); refresh(); });
            } catch (SQLException ex) { Platform.runLater(() -> showError(ex.getMessage())); }
        }).start();
    }

    private void deleteSelected() {
        ObservableList<String> row = table.getSelectionModel().getSelectedItem();
        if (row == null) return;
        int id = Integer.parseInt(row.get(0));
        Alert c = new Alert(Alert.AlertType.CONFIRMATION, "Delete mechanic?", ButtonType.YES, ButtonType.NO);
        c.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        c.showAndWait().ifPresent(bt -> { if (bt == ButtonType.YES) {
            new Thread(() -> {
                try (Connection con = DBConnection.getConnection();
                     PreparedStatement ps = con.prepareStatement("DELETE FROM MECHANIC WHERE MechanicID=?")) {
                    ps.setInt(1, id); ps.executeUpdate();
                    Platform.runLater(() -> { refresh(); clearForm(); });
                } catch (SQLException ex) { Platform.runLater(() -> showError(ex.getMessage())); }
            }).start();
        }});
    }

    private void populateFormFromRow(ObservableList<String> row) {
        editingId = Integer.parseInt(row.get(0));
        fName.setText(row.get(1)); fSpec.setText(row.get(2));
        fPhone.setText(row.get(3)); fExp.setText(row.get(4).replace(" yrs",""));
        fShift.setValue(row.get(5));
    }

    private void clearForm() {
        editingId=-1; fName.clear(); fSpec.clear(); fPhone.clear(); fExp.clear();
        fShift.setValue("Shift-1"); table.getSelectionModel().clearSelection();
    }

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

    private String nullSafe(String s) { return s!=null?s:""; }
    private void showError(String m) { Alert a=new Alert(Alert.AlertType.ERROR,m,ButtonType.OK); a.getDialogPane().setStyle("-fx-background-color:"+StyleKit.BG_PANEL+";"); a.showAndWait(); }
    private void showInfo(String m)  { Alert a=new Alert(Alert.AlertType.INFORMATION,m,ButtonType.OK); a.getDialogPane().setStyle("-fx-background-color:"+StyleKit.BG_PANEL+";"); a.showAndWait(); }
}