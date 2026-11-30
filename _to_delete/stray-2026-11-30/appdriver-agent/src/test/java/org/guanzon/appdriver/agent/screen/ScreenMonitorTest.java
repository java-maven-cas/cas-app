package org.guanzon.appdriver.agent.screen;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.guanzon.appdriver.base.GRiderCAS;
import org.junit.After;
import org.junit.Test;

/** A screen can claim the transactions of a system monitor (cas-app opens it instead of the monitor's menu item). */
public class ScreenMonitorTest {

    public static class HistoryScreen implements ScreenInterface {
        @Override public void setGRider(GRiderCAS foValue) { }
        @Override public void setIndustryID(String fsValue) { }
        @Override public void setCompanyID(String fsValue) { }
        @Override public void setCategoryID(String fsValue) { }
    }

    @After
    public void tearDown() {
        ScreenRegistry.reload();
    }

    @Test
    public void monitorsAreKeptWithTheActions() {
        ScreenEntry loEntry = ScreenEntry.of(HistoryScreen.class, "/x/History.fxml", "MENU01")
                .withMonitors("Undelivered Purchase Order", " ", null)
                .withActions(ScreenAction.of("PRINT", "Print"));
        assertEquals("[Undelivered Purchase Order]", loEntry.getMonitors().toString());
        assertEquals(1, loEntry.getActions().size());
        assertTrue(loEntry.opensMonitor("SM0012", "undelivered purchase order"));
        assertFalse(loEntry.opensMonitor("Unposted PO Receiving"));
        assertFalse(loEntry.opensMonitor((String[]) null));
    }

    @Test
    public void theRegistryFindsTheScreenOfAMonitor() {
        ScreenEntry loEntry = ScreenEntry.of(HistoryScreen.class, "/x/History.fxml", "MENU01").withMonitors("SM0012");
        ScreenRegistry.register("test", loEntry);
        assertSame(loEntry, ScreenRegistry.findByMonitor("SM0012", "Some name"));
        assertNull(ScreenRegistry.findByMonitor("SM9999", "Other"));
    }
}
