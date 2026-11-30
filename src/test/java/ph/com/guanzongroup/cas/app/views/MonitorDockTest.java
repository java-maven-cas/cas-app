package ph.com.guanzongroup.cas.app.views;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** When the monitor floats beside the screens (pane 340 + gaps 16 = 356). */
public class MonitorDockTest {

    private static final double PANE = 356;

    @Test
    public void homeDocksOnCommonWidths() {
        assertTrue(MonitorDock.fits(1920, 0, PANE));
        assertTrue(MonitorDock.fits(1366, 0, PANE));
        assertFalse(MonitorDock.fits(960, 0, PANE)); //less than 640 left
    }

    @Test
    public void wideScreensHideItOnLaptops() {
        assertTrue(MonitorDock.fits(1920, 1487, PANE)); //1,564 left
        assertFalse(MonitorDock.fits(1366, 1487, PANE));
        assertFalse(MonitorDock.fits(1600, 1487, PANE)); //1,244 left
    }

    @Test
    public void notBeforeTheWindowHasAWidth() {
        assertFalse(MonitorDock.fits(0, 0, PANE));
    }
}
