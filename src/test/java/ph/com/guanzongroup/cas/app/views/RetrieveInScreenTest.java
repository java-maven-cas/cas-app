package ph.com.guanzongroup.cas.app.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Loading a monitor transaction in a screen (the integsys retrieveBySystemMonitor convention). */
public class RetrieveInScreenTest {

    public static class Supported {
        String loaded;

        public void retrieveBySystemMonitor(String fsTransNo) {
            loaded = fsTransNo;
        }
    }

    public static class Failing {
        public void retrieveBySystemMonitor(String fsTransNo) {
            throw new IllegalStateException("not loaded");
        }
    }

    @Test
    public void screenWithTheMethodLoadsIt() {
        Supported loScreen = new Supported();
        assertTrue(DashboardController.retrieveInScreen(loScreen, "PO001"));
        assertEquals("PO001", loScreen.loaded);
    }

    @Test
    public void otherScreensDoNot() {
        assertFalse(DashboardController.retrieveInScreen(new Object(), "PO001"));
        assertFalse(DashboardController.retrieveInScreen(null, "PO001"));
        assertFalse(DashboardController.retrieveInScreen(new Failing(), "PO001"));
    }
}
