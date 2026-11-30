package ph.com.guanzongroup.cas.app.views;

import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Region;
import javafx.scene.transform.Scale;

/**
 * Fits a module screen to the space of its tab, whatever the computer's
 * resolution.
 *
 * <p>
 * The PO and quotation screens were drawn for wide monitors (their root has
 * a minimum width of about 1,450-1,490 px). In a tab:</p>
 * <ul>
 * <li>wide enough: the screen fills the tab, as before;</li>
 * <li>narrower: the whole screen is scaled down to the tab's width (not
 * below {@link #MIN_SCALE}), so a laptop shows every field without
 * scrolling sideways;</li>
 * <li>still too narrow, or not tall enough: scroll bars.</li>
 * </ul>
 */
public final class ScreenFit {

    /** Smallest scale before scrolling sideways (80%: text stays readable). */
    static final double MIN_SCALE = 0.8;

    private ScreenFit() {
    }

    /** The screen in a scroll pane that scales it to the tab's width. */
    public static ScrollPane wrap(Parent foScreen) {
        ScrollPane loScroll = new ScrollPane(new FitPane(foScreen));
        loScroll.setFitToWidth(true);
        loScroll.setFitToHeight(true);
        loScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        loScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        loScroll.setStyle("-fx-background-color: transparent; -fx-background: #FFFFFF; -fx-padding: 0; -fx-background-insets: 0;");
        return loScroll;
    }

    /** The width a tab's screen was drawn for (0 when the tab does not hold a wrapped screen). */
    static double designWidth(Node foTabContent) {
        if (foTabContent instanceof ScrollPane && ((ScrollPane) foTabContent).getContent() instanceof FitPane) {
            return ((FitPane) ((ScrollPane) foTabContent).getContent()).designWidth();
        }
        return 0;
    }

    /** Scale for a width: 1 when the screen fits, else width / design width, never below MIN_SCALE. */
    static double scaleFor(double fnWidth, double fnDesignWidth) {
        if (fnDesignWidth <= 0 || fnWidth <= 0 || fnWidth >= fnDesignWidth) {
            return 1;
        }
        return Math.max(MIN_SCALE, fnWidth / fnDesignWidth);
    }

    /** Lays the screen out at (width / scale) and scales it back to the width. */
    static final class FitPane extends Region {

        private final Parent poScreen;
        private final Scale poScale = new Scale(1, 1, 0, 0);

        FitPane(Parent foScreen) {
            poScreen = foScreen;
            poScreen.getTransforms().add(poScale);
            getChildren().add(poScreen);
        }

        /** The width the screen was drawn for: its minimum width. */
        private double designWidth() {
            return Math.max(1, poScreen.minWidth(-1));
        }

        private double scale(double fnWidth) {
            return scaleFor(fnWidth < 0 ? getWidth() : fnWidth, designWidth());
        }

        @Override
        protected double computeMinWidth(double fnHeight) {
            return designWidth() * MIN_SCALE;
        }

        @Override
        protected double computePrefWidth(double fnHeight) {
            return Math.max(designWidth(), poScreen.prefWidth(-1));
        }

        @Override
        protected double computeMinHeight(double fnWidth) {
            return poScreen.minHeight(-1) * scale(fnWidth);
        }

        @Override
        protected double computePrefHeight(double fnWidth) {
            return poScreen.prefHeight(-1) * scale(fnWidth);
        }

        @Override
        protected void layoutChildren() {
            double lnScale = scale(getWidth());
            double lnWidth = Math.max(getWidth() / lnScale, designWidth());
            double lnHeight = Math.max(getHeight() / lnScale, poScreen.minHeight(lnWidth));
            poScreen.resizeRelocate(0, 0, lnWidth, lnHeight);
            poScale.setX(lnScale);
            poScale.setY(lnScale);
        }
    }
}
