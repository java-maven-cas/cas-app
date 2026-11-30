package ph.com.guanzongroup.cas.app.views;

import java.util.prefs.Preferences;

/**
 * When the system monitor floats beside the screens.
 *
 * <p>
 * It shows by default and hides by itself while the selected screen needs the
 * space: the screen's drawn width (no scaling) must fit in what is left, and
 * never less than {@link #MIN_WORK_WIDTH}. The bell shows it again and the X
 * hides it; that choice is kept per user.</p>
 */
final class MonitorDock {

    /** The screens keep at least this width beside the monitor (Home included). */
    static final double MIN_WORK_WIDTH = 640;

    private MonitorDock() {
    }

    /** True when a screen drawn for {@code fnDesignWidth} still fits beside the pane. */
    static boolean fits(double fnCenterWidth, double fnDesignWidth, double fnPaneSpace) {
        if (fnCenterWidth <= 0) {
            return false;
        }
        return fnCenterWidth - fnPaneSpace >= Math.max(MIN_WORK_WIDTH, fnDesignWidth);
    }

    static boolean isPinned(String fsUserID) {
        try {
            return node().getBoolean(key(fsUserID), true);
        } catch (RuntimeException ex) {
            return true;
        }
    }

    static void setPinned(String fsUserID, boolean fbPinned) {
        try {
            node().putBoolean(key(fsUserID), fbPinned);
        } catch (RuntimeException ex) {
            //not kept: shown again at the next sign-in
        }
    }

    private static Preferences node() {
        return Preferences.userRoot().node("ph/com/guanzongroup/cas-app/monitor");
    }

    private static String key(String fsUserID) {
        return "docked." + (fsUserID == null || fsUserID.trim().isEmpty() ? "default" : fsUserID.trim());
    }
}
