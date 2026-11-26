package ph.com.guanzongroup.cas.app.utility;

import de.jensd.fx.glyphs.fontawesome.FontAwesomeIconView;
import java.io.File;
import java.time.LocalDateTime;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.util.Duration;
import org.json.simple.JSONObject;

/**
 * The parts of integsys' JFXUtil the dashboard uses (copied unchanged).
 */
public final class FxUtil {

    private FxUtil() {
    }

    public static void applyHoverFadeToButtons(String firstColorHex, String secondColorHex, Button... buttons) {
        for (Button button : buttons) {
            Node graphic = button.getGraphic();
            if (graphic instanceof FontAwesomeIconView) {
                FontAwesomeIconView icon = (FontAwesomeIconView) graphic;

                button.setOnMouseEntered(e -> animateColorFade(icon, firstColorHex, secondColorHex));
                button.setOnMouseExited(e -> animateColorFade(icon, secondColorHex, firstColorHex));
            }
        }
    }

    private static void animateColorFade(FontAwesomeIconView icon, String fromColorHex, String toColorHex) {
        Color startColor = Color.web(fromColorHex);
        Color endColor = Color.web(toColorHex);

        ObjectProperty<Color> colorProperty = new SimpleObjectProperty<>(startColor);
        colorProperty.addListener((obs, oldVal, newVal) -> icon.setFill(newVal));

        Timeline timeline = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(colorProperty, startColor)),
                new KeyFrame(Duration.millis(300), new KeyValue(colorProperty, endColor))
        );

        timeline.play();
    }

    public static void applyToggleHoverAnimation(ToggleButton... toggleButtons) {
        for (ToggleButton toggleButton : toggleButtons) {
            FontAwesomeIconView icon = extractFontAwesomeIcon(toggleButton);
            if (icon != null) {
                // Hover
                toggleButton.setOnMouseEntered(e -> scaleIcon(icon, 1.2, 150));
                toggleButton.setOnMouseExited(e -> {
                    if (!toggleButton.isSelected()) {
                        scaleIcon(icon, 1.0, 150);
                    }
                });

                // Toggle click
                toggleButton.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
                    if (isSelected) {
                        playClickBounce(icon);
                    } else {
                        scaleIcon(icon, 1.0, 150);
                    }
                });
            }
        }
    }

    private static FontAwesomeIconView extractFontAwesomeIcon(ToggleButton toggleButton) {
        Node graphic = toggleButton.getGraphic();
        if (graphic instanceof FontAwesomeIconView) {
            return (FontAwesomeIconView) graphic;
        }
        return null;
    }

    private static void scaleIcon(FontAwesomeIconView icon, double scaleTo, double durationMillis) {
        ScaleTransition st = new ScaleTransition(Duration.millis(durationMillis), icon);
        st.setToX(scaleTo);
        st.setToY(scaleTo);
        st.play();
    }

    private static void playClickBounce(FontAwesomeIconView icon) {
        ScaleTransition shrink = new ScaleTransition(Duration.millis(80), icon);
        shrink.setToX(0.9);
        shrink.setToY(0.9);

        ScaleTransition expand = new ScaleTransition(Duration.millis(150), icon);
        expand.setToX(1.2);
        expand.setToY(1.2);

        shrink.setOnFinished(e -> expand.play());
        shrink.play();
    }

    public static void placeClockInAnchorPane(AnchorPane anchorPane, double size) {
        if (anchorPane == null) {
            return;
        }

        Pane clockGraphic = createClockGraphic(size);
        anchorPane.getChildren().add(clockGraphic);
    }
    static double hourHand1 = 0.27;
    static double minuteHand1 = 0.3;

    private static Pane createClockGraphic(final double size) {
        final Pane clockPane = new Pane();
        final double center = size / 2;
        final double radius = center - 5;

        Circle clockFace = new Circle(center, center, radius);
        clockFace.setFill(Color.TRANSPARENT);
        clockFace.setStroke(Color.BLACK);
        clockFace.setStrokeWidth(2.5);

        final Line hourHand = new Line(center, center, center, center - radius * hourHand1);
        hourHand.setStrokeWidth(1.3);

        final Line minuteHand = new Line(center, center, center, center - radius * minuteHand1);
        minuteHand.setStrokeWidth(1.3);
        minuteHand.setStroke(Color.BLACK);

        clockPane.getChildren().addAll(clockFace, hourHand, minuteHand);

        Timeline clockUpdater = new Timeline(new KeyFrame(Duration.seconds(1),
                new javafx.event.EventHandler<javafx.event.ActionEvent>() {
            @Override
            public void handle(javafx.event.ActionEvent event) {
                updateHands(hourHand, minuteHand, center);
            }
        }
        ));
        clockUpdater.setCycleCount(Timeline.INDEFINITE);
        clockUpdater.play();

        clockPane.setPrefSize(size, size);
        return clockPane;
    }

    private static void updateHands(Line hourHand, Line minuteHand, double center) {
        LocalDateTime now = LocalDateTime.now();
        double hourAngle = (now.getHour() % 12 + now.getMinute() / 60.0) * 30;
        double minuteAngle = now.getMinute() * 6;

        setHandAngle(hourHand, hourAngle, center, center * hourHand1);
        setHandAngle(minuteHand, minuteAngle, center, center * minuteHand1);
    }

    private static void setHandAngle(Line hand, double angle, double center, double length) {
        double radians = Math.toRadians(angle - 90);
        hand.setEndX(center + length * Math.cos(radians));
        hand.setEndY(center + length * Math.sin(radians));
    }

    /*Checks if the folder exists from path, creates if there is none */
 /*Requires JSONObject and folder path */
    @SuppressWarnings("unchecked")
    public static JSONObject checkIfFolderExists(JSONObject poJSON, String lsExportPath) {
        File folder = new File(lsExportPath);
        if (!folder.exists()) {
            if (folder.mkdirs()) {
                // Folder successfully created
                System.out.println("Folder created at: " + folder.getAbsolutePath());
            } else {
                // Failed to create folder
                poJSON.put("result", "error");
                poJSON.put("message", "Failed to create folder. \n\nEnsure the application has write permissions \"");
                return poJSON;
            }
        }
        return poJSON;
    }

}
