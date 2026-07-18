package UI;


import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/**
 * Central style-kit for AutoCare Pro – JavaFX dark-theme design tokens
 * and factory helpers, replacing Swing's MainFrame static helpers.
 */
public class StyleKit {

    // ── Palette ───────────────────────────────────────────────────────────────
    public static final String BG_DARK    = "#0D1117";
    public static final String BG_PANEL   = "#161B22";
    public static final String BG_CARD    = "#1E2530";
    public static final String ACCENT     = "#38BDF8";   // sky blue
    public static final String ACCENT2    = "#63E6BE";   // mint green
    public static final String DANGER     = "#F85149";
    public static final String WARN       = "#FFA726";
    public static final String TEXT_PRI   = "#38BDF8";
    public static final String TEXT_SEC   = "#8B949E";
    public static final String BORDER_CLR = "#30363D";
    public static final String PURPLE     = "#A78BFA";

    // ── Root style string used in Scene ──────────────────────────────────────
    public static final String BASE_CSS =
            ".root { -fx-background-color: " + BG_DARK + "; }" +
                    ".label { -fx-text-fill: " + TEXT_PRI + "; -fx-font-family: 'Segoe UI'; }" +
                    ".text-field { -fx-background-color: " + BG_DARK + "; -fx-text-fill: " + TEXT_PRI + "; " +
                    "-fx-border-color: " + BORDER_CLR + "; -fx-border-radius: 4; -fx-background-radius: 4; " +
                    "-fx-padding: 6 10 6 10; -fx-font-size: 13px; }" +
                    ".combo-box { -fx-background-color: " + BG_CARD + "; -fx-border-color: " + BORDER_CLR + "; " +
                    "-fx-border-radius: 4; -fx-background-radius: 4; }" +
                    ".combo-box .list-cell { -fx-background-color: " + BG_CARD + "; -fx-text-fill: " + TEXT_PRI + "; }" +
                    ".combo-box-popup .list-view { -fx-background-color: " + BG_CARD + "; }" +
                    ".combo-box-popup .list-view .list-cell { -fx-background-color: " + BG_CARD + "; -fx-text-fill: " + TEXT_PRI + "; }" +
                    ".combo-box-popup .list-view .list-cell:hover { -fx-background-color: #2A3442; }" +
                    ".scroll-pane { -fx-background-color: " + BG_DARK + "; -fx-border-color: transparent; }" +
                    ".scroll-pane .viewport { -fx-background-color: " + BG_DARK + "; }" +
                    ".table-view { -fx-background-color: " + BG_CARD + "; -fx-border-color: " + BORDER_CLR + "; }" +
                    ".table-view .column-header-background { -fx-background-color: " + BG_PANEL + "; }" +
                    ".table-view .column-header { -fx-background-color: " + BG_PANEL + "; }" +
                    ".table-view .column-header .label { -fx-text-fill: " + TEXT_SEC + "; -fx-font-size: 11px; }" +
                    ".table-view .table-cell { -fx-text-fill: " + TEXT_PRI + "; -fx-background-color: " + BG_CARD + "; " +
                    "-fx-border-color: transparent transparent " + BORDER_CLR + " transparent; -fx-font-size: 13px; }" +
                    ".table-view .table-row-cell:selected .table-cell { -fx-background-color: rgba(56,189,248,0.15); }" +
                    ".table-view .table-row-cell:hover .table-cell { -fx-background-color: #232C3A; }" +
                    ".split-pane { -fx-background-color: " + BG_DARK + "; }" +
                    ".split-pane-divider { -fx-background-color: " + BORDER_CLR + "; -fx-padding: 0 2 0 2; }" +
                    ".scroll-bar { -fx-background-color: " + BG_PANEL + "; }" +
                    ".scroll-bar .thumb { -fx-background-color: " + BORDER_CLR + "; -fx-background-radius: 4; }" +
                    ".separator .line { -fx-border-color: " + BORDER_CLR + "; }";

    // ── Button factories ──────────────────────────────────────────────────────

    public static Button accentBtn(String text) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color: " + ACCENT + "; -fx-text-fill: " + BG_DARK + "; " +
                "-fx-background-radius: 5; -fx-cursor: hand; -fx-font-size: 13px; " +
                "-fx-font-weight: bold; -fx-padding: 7 16 7 16;");
        b.setOnMouseEntered(e -> b.setStyle("-fx-background-color: #5BCFFD; -fx-text-fill: " + BG_DARK + "; " +
                "-fx-background-radius: 5; -fx-cursor: hand; -fx-font-size: 13px; " +
                "-fx-font-weight: bold; -fx-padding: 7 16 7 16;"));
        b.setOnMouseExited(e -> b.setStyle("-fx-background-color: " + ACCENT + "; -fx-text-fill: " + BG_DARK + "; " +
                "-fx-background-radius: 5; -fx-cursor: hand; -fx-font-size: 13px; " +
                "-fx-font-weight: bold; -fx-padding: 7 16 7 16;"));
        return b;
    }

    public static Button dangerBtn(String text) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color: " + DANGER + "; -fx-text-fill: white; " +
                "-fx-background-radius: 5; -fx-cursor: hand; -fx-font-size: 13px; " +
                "-fx-padding: 7 16 7 16;");
        return b;
    }

    public static Button outlineBtn(String text) {
        Button b = new Button(text);
        b.setStyle("-fx-background-color: " + BG_CARD + "; -fx-text-fill: " + TEXT_PRI + "; " +
                "-fx-border-color: " + BORDER_CLR + "; -fx-border-radius: 5; " +
                "-fx-background-radius: 5; -fx-cursor: hand; -fx-font-size: 13px; " +
                "-fx-padding: 6 14 6 14;");
        return b;
    }

    // ── Field factories ───────────────────────────────────────────────────────

    public static TextField darkField() {
        TextField f = new TextField();
        f.setStyle("-fx-background-color: " + BG_DARK + "; -fx-text-fill: " + TEXT_PRI + "; " +
                "-fx-border-color: " + BORDER_CLR + "; -fx-border-radius: 4; " +
                "-fx-background-radius: 4; -fx-padding: 6 10 6 10;");
        f.setPrefWidth(200);
        return f;
    }

    public static PasswordField darkPasswordField() {
        PasswordField f = new PasswordField();
        f.setStyle("-fx-background-color: " + BG_DARK + "; -fx-text-fill: " + TEXT_PRI + "; " +
                "-fx-border-color: " + BORDER_CLR + "; -fx-border-radius: 4; " +
                "-fx-background-radius: 4; -fx-padding: 6 10 6 10;");
        f.setPrefWidth(200);
        return f;
    }

    public static ComboBox<String> darkCombo(String... items) {
        ComboBox<String> c = new ComboBox<>();
        c.getItems().addAll(items);
        if (items.length > 0) c.setValue(items[0]);
        c.setStyle("-fx-background-color: " + BG_CARD + "; -fx-border-color: " + BORDER_CLR + ";");
        c.setPrefWidth(200);
        return c;
    }

    // ── Label factories ───────────────────────────────────────────────────────

    public static Label pageTitle(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 20));
        l.setTextFill(Color.web(TEXT_PRI));
        return l;
    }

    public static Label sectionLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Segoe UI", FontWeight.BOLD, 14));
        l.setTextFill(Color.web(TEXT_PRI));
        return l;
    }

    public static Label bodyLabel(String text) {
        Label l = new Label(text);
        l.setFont(Font.font("Segoe UI", 13));
        l.setTextFill(Color.web(TEXT_SEC));
        return l;
    }

    // ── Container helpers ─────────────────────────────────────────────────────

    /** Standard card panel */
    public static VBox card() {
        VBox v = new VBox(10);
        v.setStyle("-fx-background-color: " + BG_CARD + "; -fx-border-color: " + BORDER_CLR + "; " +
                "-fx-border-radius: 6; -fx-background-radius: 6;");
        v.setPadding(new Insets(16, 20, 16, 20));
        return v;
    }

    /** Page header with left-title and right-slot */
    public static HBox pageHeader(String title) {
        HBox h = new HBox();
        h.setAlignment(Pos.CENTER_LEFT);
        h.setPadding(new Insets(20, 24, 12, 24));
        h.setStyle("-fx-background-color: " + BG_DARK + ";");
        Label lbl = pageTitle(title);
        h.getChildren().add(lbl);
        HBox.setHgrow(lbl, Priority.ALWAYS);
        return h;
    }

    /** Form row: label + field */
    public static HBox formRow(String labelText, javafx.scene.Node field) {
        Label l = bodyLabel(labelText);
        l.setMinWidth(160);
        HBox row = new HBox(12, l, field);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(field, Priority.ALWAYS);
        return row;
    }

    /** KPI stat card */
    public static VBox statCard(String label, String value, String accentColor) {
        VBox card = new VBox(6);
        card.setStyle("-fx-background-color: " + BG_CARD + "; -fx-border-color: " + BORDER_CLR + "; " +
                "-fx-border-radius: 6; -fx-background-radius: 6;");
        card.setPadding(new Insets(16, 20, 16, 20));

        Label lbl = new Label(label);
        lbl.setFont(Font.font("Segoe UI", 11));
        lbl.setTextFill(Color.web(TEXT_SEC));

        Label val = new Label(value);
        val.setFont(Font.font("Segoe UI", FontWeight.BOLD, 30));
        val.setTextFill(Color.web(accentColor));

        card.getChildren().addAll(lbl, val);
        return card;
    }

    /** Right-side form panel background */
    public static VBox formPanel(String titleText) {
        VBox panel = new VBox(14);
        panel.setStyle("-fx-background-color: " + BG_PANEL + "; -fx-border-color: " + BORDER_CLR + "; " +
                "-fx-border-width: 0 0 0 1;");
        panel.setPadding(new Insets(20));

        Label title = sectionLabel(titleText);
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: " + BORDER_CLR + ";");

        panel.getChildren().addAll(title, sep);
        return panel;
    }
}