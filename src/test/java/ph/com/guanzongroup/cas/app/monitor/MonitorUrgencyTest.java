package ph.com.guanzongroup.cas.app.monitor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.junit.After;
import org.junit.Test;

/** Past due / due soon, the drawer's bands and the home card tags. */
public class MonitorUrgencyTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 29);

    @SuppressWarnings("unchecked")
    private static JSONObject tx(String fsNo, Object foDue) {
        JSONObject loTx = new JSONObject();
        loTx.put("sTransNox", fsNo);
        loTx.put("sDisplayNme", fsNo + " - display");
        loTx.put("dDueDatex", foDue);
        return loTx;
    }

    @SuppressWarnings("unchecked")
    private static JSONObject monitor(String fsCode, String fsName, JSONObject... faTx) {
        JSONObject loMon = new JSONObject();
        loMon.put("sSysMnuCd", fsCode);
        loMon.put("sMenuName", fsName + " (" + faTx.length + ")");
        loMon.put("sMenuCDxx", "MENU" + fsCode);
        JSONArray laTx = new JSONArray();
        laTx.addAll(Arrays.asList(faTx));
        loMon.put("transaction", laTx);
        loMon.put("subModule", new JSONArray());
        return loMon;
    }

    /** Delivery acceptance: 2 past due, 1 due today, 1 in 5 days, 1 in 6 days; PO monitor without due dates. */
    @SuppressWarnings("unchecked")
    private static List<MonitorItem> items() {
        JSONArray laData = new JSONArray();
        laData.add(monitor("DA", "Unpaid Delivery Acceptance",
                tx("DA1", "2026-11-22"), tx("DA2", "2026-11-26 00:00:00.0"), tx("DA3", java.sql.Date.valueOf(TODAY)),
                tx("DA4", Timestamp.valueOf("2026-12-04 00:00:00")), tx("DA5", "2026-12-05")));
        laData.add(monitor("PO", "Undelivered Purchase Order", tx("PO1", null), tx("PO2", "")));
        return SystemMonitor.toItems(laData);
    }

    @After
    public void clearSetting() {
        System.clearProperty(MonitorUrgency.SOON_DAYS_KEY);
    }

    @Test
    public void dueDatesAreReadInEveryForm() {
        List<MonitorItem> laTx = items().get(0).getChildren();
        assertEquals(LocalDate.of(2026, 11, 22), laTx.get(0).getDueDate());
        assertEquals(LocalDate.of(2026, 11, 26), laTx.get(1).getDueDate());
        assertEquals(TODAY, laTx.get(2).getDueDate());
        assertEquals(LocalDate.of(2026, 12, 4), laTx.get(3).getDueDate());
        assertNull(items().get(1).getChildren().get(0).getDueDate());
        assertNull(SystemMonitor.dueDate("not a date"));
    }

    @Test
    public void levelsAndLabels() {
        List<MonitorItem> laTx = items().get(0).getChildren();
        assertEquals(MonitorUrgency.Level.PAST_DUE, MonitorUrgency.level(laTx.get(0), TODAY, 5));
        assertEquals("7 days past due", MonitorUrgency.label(laTx.get(0), TODAY));
        assertEquals("7d past due", MonitorUrgency.shortLabel(laTx.get(0), TODAY));
        assertEquals("1 day past due", MonitorUrgency.label(laTx.get(0), LocalDate.of(2026, 11, 23)));
        assertEquals(MonitorUrgency.Level.DUE_SOON, MonitorUrgency.level(laTx.get(2), TODAY, 5));
        assertEquals("Due today", MonitorUrgency.label(laTx.get(2), TODAY));
        assertEquals("Due tomorrow", MonitorUrgency.label(laTx.get(2), TODAY.minusDays(1)));
        assertEquals(MonitorUrgency.Level.DUE_SOON, MonitorUrgency.level(laTx.get(3), TODAY, 5));
        assertEquals("Due in 5 days", MonitorUrgency.label(laTx.get(3), TODAY));
        assertEquals(MonitorUrgency.Level.NONE, MonitorUrgency.level(laTx.get(4), TODAY, 5));
        assertEquals(MonitorUrgency.Level.NONE, MonitorUrgency.level(items().get(1).getChildren().get(0), TODAY, 5));
        assertEquals("", MonitorUrgency.label(items().get(1).getChildren().get(0), TODAY));
    }

    @Test
    public void bandsHoldEachTransactionOnce() {
        MonitorUrgency.View loView = MonitorUrgency.of(items(), TODAY, 5);
        assertEquals(Arrays.asList("DA1", "DA2"), ids(loView.getPastDue()));
        assertEquals(Arrays.asList("DA3", "DA4"), ids(loView.getDueSoon()));
        assertTrue(loView.hasUrgent());
        //what is left stays by monitor: DA5 (later) and the two POs
        assertEquals(2, loView.getOthers().size());
        assertEquals(Arrays.asList("DA5"), ids(loView.getOthers().get(0).getChildren()));
        assertEquals("Unpaid Delivery Acceptance", loView.getOthers().get(0).getTitle());
        assertEquals(1, loView.getOthers().get(0).getTransactionCount());
        assertEquals(3, loView.getOtherCount());
        //the original tree is not changed
        assertEquals(5, items().get(0).getChildren().size());
    }

    @Test
    public void aMonitorWithOnlyUrgentItemsLeavesTheOtherBand() {
        MonitorUrgency.View loView = MonitorUrgency.of(items(), TODAY, 10);
        assertEquals(1, loView.getOthers().size());
        assertEquals("Undelivered Purchase Order", loView.getOthers().get(0).getTitle());
    }

    @Test
    public void nothingUrgentWithoutDueDates() {
        MonitorUrgency.View loView = MonitorUrgency.of(items().subList(1, 2), TODAY, 5);
        assertFalse(loView.hasUrgent());
        assertEquals(2, loView.getOtherCount());
    }

    @Test
    public void cardsCountTheirUrgentItems() {
        List<SystemMonitor.Card> laCards = SystemMonitor.cards(items(), TODAY, 5);
        assertEquals(2, laCards.get(0).getPastDue());
        assertEquals(2, laCards.get(0).getDueSoon());
        assertEquals(0, laCards.get(1).getPastDue());
    }

    @Test
    public void dueSoonDaysComeFromCasProperties() {
        assertEquals(5, MonitorUrgency.soonDays());
        System.setProperty(MonitorUrgency.SOON_DAYS_KEY, "3");
        assertEquals(3, MonitorUrgency.soonDays());
        System.setProperty(MonitorUrgency.SOON_DAYS_KEY, "x");
        assertEquals(5, MonitorUrgency.soonDays());
        System.setProperty(MonitorUrgency.SOON_DAYS_KEY, "-1");
        assertEquals(5, MonitorUrgency.soonDays());
    }

    private static List<String> ids(List<MonitorItem> faItems) {
        java.util.List<String> laIds = new java.util.ArrayList<>();
        for (MonitorItem loItem : faItems) {
            laIds.add(loItem.getId());
        }
        return laIds;
    }
}
