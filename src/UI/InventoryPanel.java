package UI;

import dao.SparePartDAO;
import dao.SupplierDAO;
import model.SparePart;
import model.Supplier;

import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.*;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Parts Inventory &amp; Suppliers panel – Admin only.
 * Full JavaFX implementation (replaces the Swing version).
 *
 * Tabs:
 *   1. Spare Parts – search, low-stock filter, CRUD form, restock button
 *   2. Suppliers   – full CRUD
 *
 * Stock-level colouring:
 *   Red    = ≤ 10 (Critical)
 *   Yellow = ≤ 20 (Low)
 *   Green  = OK
 */
public class InventoryPanel {

    private final MainWindow   mainWindow;
    private final SparePartDAO partsDAO    = new SparePartDAO();
    private final SupplierDAO  supplierDAO = new SupplierDAO();

    // ── Parts widgets ──────────────────────────────────────────────────────────
    private TableView<ObservableList<String>> partsTable;
    private TextField  searchField;
    private CheckBox   lowStockOnly;

    // Parts form
    private TextField        fPartName, fCategory, fPrice, fStock;
    private ComboBox<String> fSupplier;
    private List<Supplier>   supplierList = new ArrayList<>();
    private int              editingPartId = -1;

    // ── Supplier widgets ───────────────────────────────────────────────────────
    private TableView<ObservableList<String>> suppTable;

    // Supplier form
    private TextField fSuppName, fContact, fPhone, fEmail;
    private int       editingSuppId = -1;

    private BorderPane root;

    public InventoryPanel(MainWindow mainWindow) {
        this.mainWindow = mainWindow;
        build();
    }

    public Node getRoot() { return root; }

    // ── Root layout ───────────────────────────────────────────────────────────

    private void build() {
        root = new BorderPane();
        root.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        // Header
        HBox header = StyleKit.pageHeader("Parts Inventory & Suppliers");
        HBox right  = new HBox(8);
        right.setAlignment(Pos.CENTER_RIGHT);

        searchField = StyleKit.darkField();
        searchField.setPromptText("Search parts...");
        searchField.setPrefWidth(200);
        searchField.setOnAction(e -> doSearch());

        lowStockOnly = new CheckBox("Low Stock Only");
        lowStockOnly.setTextFill(Color.web(StyleKit.WARN));
        lowStockOnly.setFont(Font.font("Segoe UI", 13));
        lowStockOnly.setOnAction(e -> refresh());

        Button srch = StyleKit.accentBtn("Search");
        Button clr  = StyleKit.outlineBtn("Clear");
        srch.setOnAction(e -> doSearch());
        clr.setOnAction(e  -> { searchField.clear(); lowStockOnly.setSelected(false); refresh(); });

        right.getChildren().addAll(searchField, srch, clr, lowStockOnly);
        header.getChildren().add(right);
        root.setTop(header);

        // Tabs
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        tabs.getTabs().addAll(buildPartsTab(), buildSuppliersTab());
        root.setCenter(tabs);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // SPARE PARTS TAB
    // ══════════════════════════════════════════════════════════════════════════

    private Tab buildPartsTab() {
        Tab tab = new Tab("🔩  Spare Parts");

        SplitPane split = new SplitPane(buildPartsTableSection(), buildPartsFormSection());
        split.setDividerPositions(0.62);
        split.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        tab.setContent(split);
        return tab;
    }

    private VBox buildPartsTableSection() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(12, 12, 16, 12));
        panel.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        String[] cols = { "ID", "Part Name", "Category", "Unit Price (Rs)", "Stock Qty", "Supplier" };
        partsTable = new TableView<>();
        partsTable.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        partsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        partsTable.setEditable(false);
        VBox.setVgrow(partsTable, Priority.ALWAYS);

        for (int i = 0; i < cols.length; i++) {
            final int    idx  = i;
            final String name = cols[i];
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(name);
            col.setCellValueFactory(p -> {
                ObservableList<String> r = p.getValue();
                return new SimpleStringProperty(idx < r.size() ? r.get(idx) : "");
            });

            // Stock-level colour coding (column index 4)
            if (i == 4) {
                col.setCellFactory(tc -> new TableCell<>() {
                    @Override protected void updateItem(String val, boolean empty) {
                        super.updateItem(val, empty);
                        if (empty || val == null) { setText(null); setStyle(""); return; }
                        setText(val);
                        int qty = 0;
                        try { qty = Integer.parseInt(val); } catch (NumberFormatException ignored) {}
                        String clr = qty <= 10 ? StyleKit.DANGER
                                   : qty <= 20 ? StyleKit.WARN
                                   : StyleKit.ACCENT2;
                        setStyle("-fx-text-fill: " + clr + "; -fx-font-weight: bold;" +
                                 " -fx-alignment: CENTER-RIGHT;");
                    }
                });
            }
            // Right-align price (index 3)
            if (i == 3) {
                col.setCellFactory(tc -> new TableCell<>() {
                    @Override protected void updateItem(String v, boolean empty) {
                        super.updateItem(v, empty);
                        if (empty || v == null) { setText(null); return; }
                        setText(v);
                        setStyle("-fx-text-fill: " + StyleKit.ACCENT2 + "; -fx-alignment: CENTER-RIGHT;");
                    }
                });
            }
            partsTable.getColumns().add(col);
        }

        // Row click → populate form
        partsTable.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (row != null) populatePartForm(row);
        });

        // Stock legend
        HBox legend = new HBox(16);
        legend.setPadding(new Insets(4, 0, 0, 0));
        legend.setAlignment(Pos.CENTER_LEFT);
        legend.getChildren().addAll(
                legendDot(StyleKit.DANGER,  "≤ 10 Critical"),
                legendDot(StyleKit.WARN,    "≤ 20 Low"),
                legendDot(StyleKit.ACCENT2, "OK")
        );

        Button del     = StyleKit.dangerBtn("🗑 Delete");
        Button restock = StyleKit.accentBtn("+ Restock");
        del.setOnAction(e     -> deleteSelectedPart());
        restock.setOnAction(e -> restockDialog());
        HBox btnRow = new HBox(8, del, restock);

        panel.getChildren().addAll(partsTable, legend, btnRow);
        return panel;
    }

    private Label legendDot(String color, String label) {
        Label l = new Label("● " + label);
        l.setFont(Font.font("Segoe UI", 11));
        l.setTextFill(Color.web(color));
        return l;
    }

    private VBox buildPartsFormSection() {
        VBox panel = StyleKit.formPanel("Part Details");

        fPartName = StyleKit.darkField();
        fCategory = StyleKit.darkField();
        fPrice    = StyleKit.darkField();
        fStock    = StyleKit.darkField();

        fSupplier = new ComboBox<>();
        fSupplier.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";" +
                           "-fx-border-color: " + StyleKit.BORDER_CLR + ";");
        fSupplier.setMaxWidth(Double.MAX_VALUE);

        panel.getChildren().addAll(
                StyleKit.formRow("Part Name *",       fPartName),
                StyleKit.formRow("Category",          fCategory),
                StyleKit.formRow("Unit Price (Rs) *", fPrice),
                StyleKit.formRow("Stock Qty *",       fStock),
                StyleKit.formRow("Supplier",          fSupplier)
        );

        Button save = StyleKit.accentBtn("Save");
        Button clr  = StyleKit.outlineBtn("Clear");
        save.setOnAction(e -> savePart());
        clr.setOnAction(e  -> clearPartForm());
        panel.getChildren().add(new HBox(8, save, clr));
        return panel;
    }

    // ══════════════════════════════════════════════════════════════════════════
    // SUPPLIERS TAB
    // ══════════════════════════════════════════════════════════════════════════

    private Tab buildSuppliersTab() {
        Tab tab = new Tab("🏭  Suppliers");

        SplitPane split = new SplitPane(buildSuppTableSection(), buildSuppFormSection());
        split.setDividerPositions(0.62);
        split.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");
        tab.setContent(split);
        return tab;
    }

    private VBox buildSuppTableSection() {
        VBox panel = new VBox(10);
        panel.setPadding(new Insets(12, 12, 16, 12));
        panel.setStyle("-fx-background-color: " + StyleKit.BG_DARK + ";");

        String[] cols = { "ID", "Supplier Name", "Contact Person", "Phone", "Email" };
        suppTable = new TableView<>();
        suppTable.setStyle("-fx-background-color: " + StyleKit.BG_CARD + ";");
        suppTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        suppTable.setEditable(false);
        VBox.setVgrow(suppTable, Priority.ALWAYS);

        for (int i = 0; i < cols.length; i++) {
            final int idx = i;
            TableColumn<ObservableList<String>, String> col = new TableColumn<>(cols[i]);
            col.setCellValueFactory(p -> {
                ObservableList<String> r = p.getValue();
                return new SimpleStringProperty(idx < r.size() ? r.get(idx) : "");
            });
            suppTable.getColumns().add(col);
        }

        suppTable.getSelectionModel().selectedItemProperty().addListener((obs, old, row) -> {
            if (row != null) populateSuppForm(row);
        });

        Button del = StyleKit.dangerBtn("🗑 Delete");
        del.setOnAction(e -> deleteSelectedSupplier());
        panel.getChildren().addAll(suppTable, new HBox(8, del));
        return panel;
    }

    private VBox buildSuppFormSection() {
        VBox panel = StyleKit.formPanel("Supplier Details");

        fSuppName = StyleKit.darkField();
        fContact  = StyleKit.darkField();
        fPhone    = StyleKit.darkField();
        fEmail    = StyleKit.darkField();

        panel.getChildren().addAll(
                StyleKit.formRow("Supplier Name *", fSuppName),
                StyleKit.formRow("Contact Person",  fContact),
                StyleKit.formRow("Phone Number",    fPhone),
                StyleKit.formRow("Email",           fEmail)
        );

        Button save = StyleKit.accentBtn("Save");
        Button clr  = StyleKit.outlineBtn("Clear");
        save.setOnAction(e -> saveSupplier());
        clr.setOnAction(e  -> clearSuppForm());
        panel.getChildren().add(new HBox(8, save, clr));
        return panel;
    }

    // ══════════════════════════════════════════════════════════════════════════
    // DATA LOADING
    // ══════════════════════════════════════════════════════════════════════════

    public void refresh() {
        loadSupplierCombo();
        new Thread(() -> {
            try {
                List<SparePart> parts = lowStockOnly.isSelected()
                        ? partsDAO.getLowStockParts(10)
                        : partsDAO.getAllSpareParts();
                List<Supplier>  supps = supplierDAO.getAllSuppliers();
                Platform.runLater(() -> {
                    populatePartsTable(parts);
                    populateSuppTable(supps);
                    mainWindow.setStatus("Parts: " + parts.size() + "  |  Suppliers: " + supps.size());
                });
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
        }).start();
    }

    private void loadSupplierCombo() {
        new Thread(() -> {
            try {
                List<Supplier> list = supplierDAO.getAllSuppliers();
                Platform.runLater(() -> {
                    supplierList = list;
                    fSupplier.getItems().clear();
                    fSupplier.getItems().add("-- None --");
                    for (Supplier s : list)
                        fSupplier.getItems().add(s.getSupplierId() + " - " + s.getSupplierName());
                    if (!fSupplier.getItems().isEmpty())
                        fSupplier.setValue(fSupplier.getItems().get(0));
                });
            } catch (SQLException ex) { /* silent – supplier combo just stays empty */ }
        }).start();
    }

    private void doSearch() {
        String kw = searchField.getText().trim();
        if (kw.isEmpty()) { refresh(); return; }
        new Thread(() -> {
            try {
                List<SparePart> list = partsDAO.searchSpareParts(kw);
                Platform.runLater(() -> populatePartsTable(list));
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
        }).start();
    }

    private void populatePartsTable(List<SparePart> list) {
        ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
        for (SparePart sp : list)
            data.add(FXCollections.observableArrayList(
                    String.valueOf(sp.getPartId()),
                    sp.getPartName() != null ? sp.getPartName() : "",
                    sp.getCategory() != null ? sp.getCategory() : "—",
                    String.format("%,.2f", sp.getUnitPrice()),
                    String.valueOf(sp.getStockQuantity()),
                    sp.getSupplierName() != null ? sp.getSupplierName() : "—"
            ));
        partsTable.setItems(data);
    }

    private void populateSuppTable(List<Supplier> list) {
        ObservableList<ObservableList<String>> data = FXCollections.observableArrayList();
        for (Supplier s : list)
            data.add(FXCollections.observableArrayList(
                    String.valueOf(s.getSupplierId()),
                    s.getSupplierName()  != null ? s.getSupplierName()  : "",
                    s.getContactPerson() != null ? s.getContactPerson() : "—",
                    s.getPhoneNumber()   != null ? s.getPhoneNumber()   : "—",
                    s.getEmail()         != null ? s.getEmail()         : "—"
            ));
        suppTable.setItems(data);
    }

    // ══════════════════════════════════════════════════════════════════════════
    // PARTS CRUD
    // ══════════════════════════════════════════════════════════════════════════

    private void populatePartForm(ObservableList<String> row) {
        editingPartId = Integer.parseInt(row.get(0));
        fPartName.setText(row.get(1));
        fCategory.setText(row.get(2).equals("—") ? "" : row.get(2));
        fPrice.setText(row.get(3).replace(",", ""));
        fStock.setText(row.get(4));
    }

    private void savePart() {
        String name     = fPartName.getText().trim();
        String priceStr = fPrice.getText().trim();
        String stockStr = fStock.getText().trim();

        if (name.isEmpty() || priceStr.isEmpty() || stockStr.isEmpty()) {
            showError("Part Name, Price, and Stock are required."); return;
        }
        double price; int stock;
        try { price = Double.parseDouble(priceStr); }
        catch (NumberFormatException e) { showError("Price must be a number."); return; }
        try { stock = Integer.parseInt(stockStr); }
        catch (NumberFormatException e) { showError("Stock must be a whole number."); return; }

        int suppId = 0;
        int selIdx = fSupplier.getSelectionModel().getSelectedIndex();
        if (selIdx > 0 && supplierList != null && selIdx - 1 < supplierList.size())
            suppId = supplierList.get(selIdx - 1).getSupplierId();

        SparePart sp = new SparePart(editingPartId, name, fCategory.getText().trim(),
                price, stock, suppId);
        new Thread(() -> {
            try {
                if (editingPartId < 0) partsDAO.addSparePart(sp);
                else                   partsDAO.updateSparePart(sp);
                Platform.runLater(() -> { showInfo("Part saved successfully!"); clearPartForm(); refresh(); });
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
        }).start();
    }

    private void deleteSelectedPart() {
        ObservableList<String> row = partsTable.getSelectionModel().getSelectedItem();
        if (row == null) { showError("Select a part to delete."); return; }
        int id = Integer.parseInt(row.get(0));
        String name = row.get(1);
        Alert c = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete part \"" + name + "\"?\nThis will also remove it from all service records.",
                ButtonType.YES, ButtonType.NO);
        c.setTitle("Confirm Delete");
        c.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        c.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                new Thread(() -> {
                    try {
                        partsDAO.deleteSparePart(id);
                        Platform.runLater(() -> { clearPartForm(); refresh(); });
                    } catch (SQLException ex) {
                        Platform.runLater(() -> showError(ex.getMessage()));
                    }
                }).start();
            }
        });
    }

    private void restockDialog() {
        ObservableList<String> row = partsTable.getSelectionModel().getSelectedItem();
        if (row == null) { showError("Select a part to restock."); return; }
        int    id   = Integer.parseInt(row.get(0));
        String name = row.get(1);
        int    curr = Integer.parseInt(row.get(4));

        TextInputDialog dlg = new TextInputDialog();
        dlg.setTitle("Restock Part");
        dlg.setHeaderText("Restock:  " + name);
        dlg.setContentText("Current stock: " + curr + "\nQuantity to add:");
        dlg.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");

        dlg.showAndWait().ifPresent(qty -> {
            if (qty.trim().isEmpty()) return;
            try {
                int q = Integer.parseInt(qty.trim());
                if (q <= 0) { showError("Quantity must be a positive number."); return; }
                new Thread(() -> {
                    try {
                        partsDAO.restockPart(id, q);
                        Platform.runLater(() -> { showInfo("✔ Restocked +" + q + " units for \"" + name + "\"."); refresh(); });
                    } catch (SQLException ex) {
                        Platform.runLater(() -> showError(ex.getMessage()));
                    }
                }).start();
            } catch (NumberFormatException e) { showError("Enter a valid integer quantity."); }
        });
    }

    private void clearPartForm() {
        editingPartId = -1;
        fPartName.clear(); fCategory.clear(); fPrice.clear(); fStock.clear();
        if (!fSupplier.getItems().isEmpty())
            fSupplier.setValue(fSupplier.getItems().get(0));
        partsTable.getSelectionModel().clearSelection();
    }

    // ══════════════════════════════════════════════════════════════════════════
    // SUPPLIER CRUD
    // ══════════════════════════════════════════════════════════════════════════

    private void populateSuppForm(ObservableList<String> row) {
        editingSuppId = Integer.parseInt(row.get(0));
        fSuppName.setText(row.get(1));
        fContact.setText(row.get(2).equals("—") ? "" : row.get(2));
        fPhone.setText(row.get(3).equals("—") ? "" : row.get(3));
        fEmail.setText(row.get(4).equals("—") ? "" : row.get(4));
    }

    private void saveSupplier() {
        String name = fSuppName.getText().trim();
        if (name.isEmpty()) { showError("Supplier name is required."); return; }

        Supplier s = new Supplier(editingSuppId, name,
                fContact.getText().trim(),
                fPhone.getText().trim(),
                fEmail.getText().trim());
        new Thread(() -> {
            try {
                if (editingSuppId < 0) supplierDAO.addSupplier(s);
                else                   supplierDAO.updateSupplier(s);
                Platform.runLater(() -> { showInfo("Supplier saved successfully!"); clearSuppForm(); refresh(); });
            } catch (SQLException ex) {
                Platform.runLater(() -> showError(ex.getMessage()));
            }
        }).start();
    }

    private void deleteSelectedSupplier() {
        ObservableList<String> row = suppTable.getSelectionModel().getSelectedItem();
        if (row == null) { showError("Select a supplier to delete."); return; }
        int id = Integer.parseInt(row.get(0));
        Alert c = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete supplier \"" + row.get(1) + "\"?\nParts linked to this supplier will be unlinked.",
                ButtonType.YES, ButtonType.NO);
        c.setTitle("Confirm Delete");
        c.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        c.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) {
                new Thread(() -> {
                    try {
                        supplierDAO.deleteSupplier(id);
                        Platform.runLater(() -> { clearSuppForm(); refresh(); });
                    } catch (SQLException ex) {
                        Platform.runLater(() -> showError(ex.getMessage()));
                    }
                }).start();
            }
        });
    }

    private void clearSuppForm() {
        editingSuppId = -1;
        fSuppName.clear(); fContact.clear(); fPhone.clear(); fEmail.clear();
        suppTable.getSelectionModel().clearSelection();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private void showError(String msg) {
        Alert a = new Alert(Alert.AlertType.ERROR, msg, ButtonType.OK);
        a.setTitle("Error");
        a.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        a.showAndWait();
    }

    private void showInfo(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setTitle("Success");
        a.getDialogPane().setStyle("-fx-background-color: " + StyleKit.BG_PANEL + ";");
        a.showAndWait();
    }
}
