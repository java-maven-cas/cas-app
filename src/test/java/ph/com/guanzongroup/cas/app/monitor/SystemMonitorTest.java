package ph.com.guanzongroup.cas.app.monitor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.junit.Test;
import org.mockito.ArgumentMatchers;
import ph.com.guanzongroup.cas.sysmonitor.SystemMonitorMenu;

/** Reading the cas-sysmonitor data into the dashboard's monitor items. */
public class SystemMonitorTest {

    @SuppressWarnings("unchecked")
    private static JSONObject json(Object... faPairs) {
        JSONObject loJSON = new JSONObject();
        for (int lnCtr = 0; lnCtr < faPairs.length; lnCtr += 2) {
            loJSON.put(faPairs[lnCtr], faPairs[lnCtr + 1]);
        }
        return loJSON;
    }

    @SuppressWarnings("unchecked")
    private static JSONArray array(Object... faItems) {
        JSONArray laArray = new JSONArray();
        for (Object loItem : faItems) {
            laArray.add(loItem);
        }
        return laArray;
    }

    /** Purchasing (1) > Unapproved PO (2 transactions, one without a display name). */
    private static JSONArray data() {
        JSONObject loChild = json("sSysMnuCd", "M02", "sMenuName", "Unapproved PO (2)", "sDescript", "POs to approve",
                "sMenuCDxx", "2500000039", "sIndstCdx", "09", "sCategrCd", "0001", "subModule", array(),
                "transaction", array(
                        json("sTransNox", "PO001", "sDisplayNme", "PO001 - Acme", "sToolTipx", "Acme, 2 items",
                                "sIndstCdx", "09", "sCategrCd", "0001"),
                        json("sTransNox", "PO002", "sIndstCdx", "09")));
        return array(json("sSysMnuCd", "M01", "sMenuName", "Purchasing (1)", "sDescript", null, "sMenuCDxx", "",
                "subModule", array(loChild), "transaction", array()));
    }

    @Test
    public void itemsFollowTheMonitorTree() {
        List<MonitorItem> laItems = SystemMonitor.toItems(data());
        assertEquals(1, laItems.size());
        MonitorItem loGroup = laItems.get(0);
        assertEquals("Purchasing (1)", loGroup.getName());
        assertFalse(loGroup.isTransaction());
        assertFalse(loGroup.canOpen());
        assertEquals("", loGroup.getDescription());

        MonitorItem loMonitor = loGroup.getChildren().get(0);
        assertEquals("Unapproved PO (2)", loMonitor.getName());
        assertEquals(2, loMonitor.getChildren().size());

        MonitorItem loFirst = loMonitor.getChildren().get(0);
        assertTrue(loFirst.isTransaction());
        assertTrue(loFirst.canOpen());
        assertEquals("PO001", loFirst.getId());
        assertEquals("PO001 - Acme", loFirst.getName());
        assertEquals("Acme, 2 items", loFirst.getDescription());
        assertEquals("2500000039", loFirst.getMenuCode());
        assertEquals("09", loFirst.getIndustry());
        assertEquals("0001", loFirst.getCategory());
        //the monitor it belongs to (a screen can claim it: ScreenEntry.withMonitors)
        assertEquals("M02", loFirst.getMonitorCode());
        assertEquals("Unapproved PO", loFirst.getMonitorName());
        assertEquals("", loMonitor.getMonitorCode());

        MonitorItem loSecond = loMonitor.getChildren().get(1);
        assertEquals("PO002", loSecond.getName()); //no display name: the transaction number
        assertEquals("Transaction", loSecond.getDescription());
        assertEquals("", loSecond.getCategory());
        assertEquals("PO002", loSecond.toString());
    }

    @Test
    public void noDataNoItems() {
        assertTrue(SystemMonitor.toItems(null).isEmpty());
        assertFalse(MonitorItem.note("Nothing pending.").canOpen());
    }

    /** SystemMonitor with the cas-sysmonitor reader replaced. */
    private static SystemMonitor monitor(SystemMonitorMenu foMenu) {
        return new SystemMonitor(mock(GRiderCAS.class)) {
            @Override
            protected SystemMonitorMenu newMenu() {
                return foMenu;
            }
        };
    }

    @Test
    public void loadPassesTheDashboardContext() {
        SystemMonitorMenu loMenu = mock(SystemMonitorMenu.class);
        when(loMenu.processMonitoring()).thenReturn(json("result", "success", "data", data()));
        when(loMenu.getMonitoringCount()).thenReturn(2);

        SystemMonitor.Result loResult = monitor(loMenu).load("09", null, "C001");
        assertEquals(2, loResult.getCount());
        assertEquals(1, loResult.getItems().size());
        assertNull(loResult.getMessage());
        verify(loMenu).setIndustryCode("09");
        verify(loMenu).setCategoryCode(""); //never null: processMonitoring would fail
        verify(loMenu).setCompanyFilter(new String[]{"C001"});
    }

    @Test
    public void nothingPendingOrBroken() {
        SystemMonitorMenu loMenu = mock(SystemMonitorMenu.class);
        when(loMenu.processMonitoring()).thenReturn(json("result", "error", "message", "No record found!"));
        SystemMonitor.Result loResult = monitor(loMenu).load("09", "0001", "");
        assertEquals(0, loResult.getCount());
        assertTrue(loResult.getItems().isEmpty());
        assertEquals("No record found!", loResult.getMessage());
        verify(loMenu, never()).setCompanyFilter(ArgumentMatchers.any());

        when(loMenu.processMonitoring()).thenThrow(new NullPointerException("no industry"));
        loResult = monitor(loMenu).load(null, null, null);
        assertEquals(0, loResult.getCount());
        assertEquals("no industry", loResult.getMessage());
    }

    @Test
    public void cardsAreTheMonitorsWithTransactions() {
        List<SystemMonitor.Card> laCards = SystemMonitor.cards(SystemMonitor.toItems(data()));
        assertEquals(1, laCards.size());
        assertEquals("Unapproved PO", laCards.get(0).getTitle()); //the count is shown apart
        assertEquals(2, laCards.get(0).getCount());
        assertEquals("M02", laCards.get(0).getItem().getId());
        assertTrue(SystemMonitor.cards(SystemMonitor.toItems(null)).isEmpty());
    }
}
