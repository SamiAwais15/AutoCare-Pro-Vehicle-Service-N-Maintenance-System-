package UI;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.text.Font;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;



import javafx.geometry.Insets;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

public class SideNavButton extends ToggleButton {

    private final String routeKey;
    private final MainWindow frame;

    private static final Color HOVER_BG = Color.rgb(30, 37, 48);

    public SideNavButton(String icon,
                         String label,
                         String routeKey,
                         MainWindow frame) {

        super(icon + "  " + label);

        this.routeKey = routeKey;
        this.frame = frame;

        setFont(Font.font("Segoe UI", 13));

        setTextFill(Color.web(StyleKit.TEXT_SEC));

        setMaxWidth(Double.MAX_VALUE);

        setPadding(new Insets(11, 18, 11, 18));

        setStyle(
                "-fx-background-color: " + StyleKit.BG_PANEL + ";" +
                        "-fx-background-radius: 0;" +
                        "-fx-alignment: center-left;"
        );

        addEventHandler(MouseEvent.MOUSE_ENTERED, e -> {
            if (!isSelected()) {
                setBackground(new Background(
                        new BackgroundFill(
                                HOVER_BG,
                                CornerRadii.EMPTY,
                                Insets.EMPTY
                        )));
            }
        });

        addEventHandler(MouseEvent.MOUSE_EXITED, e -> {
            if (!isSelected()) {
                setStyle(
                        "-fx-background-color: " + StyleKit.BG_PANEL + ";" +
                                "-fx-alignment: center-left;"
                );
            }
        });

        selectedProperty().addListener((obs, oldVal, selected) -> {

            if (selected) {

                setStyle(
                        "-fx-background-color: rgb(22,50,72);" +
                                "-fx-alignment: center-left;"
                );

                setTextFill(Color.web(StyleKit.ACCENT));

                frame.navigateTo(routeKey);

            } else {

                setStyle(
                        "-fx-background-color: " + StyleKit.BG_PANEL + ";" +
                                "-fx-alignment: center-left;"
                );

                setTextFill(Color.web(StyleKit.TEXT_SEC));
            }
        });
    }
}
/**
 * Splash / loading screen shown on startup.
 */

class SplashScreen extends Stage {

    public SplashScreen(Runnable onFinish) {

        initStyle(StageStyle.TRANSPARENT);

        StackPane root = new StackPane();

        Stop[] stops = new Stop[]{
                new Stop(0, Color.rgb(13,17,23)),
                new Stop(1, Color.rgb(22,40,60))
        };

        LinearGradient gradient = new LinearGradient(
                0,0,1,1,
                true,
                CycleMethod.NO_CYCLE,
                stops
        );

        BorderPane background = new BorderPane();
        background.setBackground(
                new Background(
                        new BackgroundFill(
                                gradient,
                                new CornerRadii(16),
                                Insets.EMPTY
                        )
                )
        );

        background.setPadding(new Insets(40,50,30,50));

        VBox center = new VBox(10);
        center.setAlignment(Pos.CENTER);

        Label gear = new Label("⚙");
        gear.setFont(Font.font("Segoe UI Emoji", 56));
        gear.setTextFill(Color.web(StyleKit.ACCENT));

        Label title = new Label("AutoCare Pro");
        title.setFont(Font.font("Segoe UI", 28));
        title.setTextFill(Color.web(StyleKit.TEXT_PRI));

        Label sub = new Label(
                "Vehicle Services & Maintenance Management"
        );
        sub.setFont(Font.font("Segoe UI", 13));
        sub.setTextFill(Color.web(StyleKit.TEXT_SEC));

        ProgressBar bar = new ProgressBar(0);
        bar.setPrefWidth(320);

        Label statusLbl = new Label("Initializing...");
        statusLbl.setFont(Font.font("Segoe UI", 11));
        statusLbl.setTextFill(Color.web(StyleKit.TEXT_SEC));

        center.getChildren().addAll(
                gear,
                title,
                sub,
                bar,
                statusLbl
        );

        background.setCenter(center);

        root.getChildren().add(background);

        Scene scene = new Scene(root, 480, 300);
        scene.setFill(Color.TRANSPARENT);

        setScene(scene);

        String[] messages = {
                "Loading Oracle driver...",
                "Connecting to database...",
                "Loading modules...",
                "Starting application..."
        };

        final int[] step = {0};

        Timeline timeline = new Timeline(
                new KeyFrame(Duration.millis(500), e -> {

                    if (step[0] < messages.length) {

                        bar.setProgress((step[0] + 1) / 4.0);

                        statusLbl.setText(messages[step[0]]);

                        step[0]++;
                    }

                    if (step[0] >= 4) {

                        close();

                        if (onFinish != null) {
                            onFinish.run();
                        }
                    }
                })
        );

        timeline.setCycleCount(4);

        show();

        timeline.play();
    }
}
