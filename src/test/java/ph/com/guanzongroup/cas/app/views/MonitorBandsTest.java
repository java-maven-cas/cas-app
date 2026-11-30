package ph.com.guanzongroup.cas.app.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.control.TreeItem;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.junit.Test;
import ph.com.guanzongroup.cas.app.monitor.MonitorItem;
import ph.com.guanzongroup.cas.app.monitor.MonitorUrgency;
import ph.com.guanzongroup.cas.app.monitor.SystemMonitor;

/** The drawer as one list: past due, due soon, then the other monitors (collapsed). */
public class MonitorBandsTest {

    @SuppressWarnings("unchecked")
    private static List<MonitorItem> items(String... faDue) {
        JSONObject loMon = new JSONObject();
        loMon.put("sSysMnuCd", "DA");
        loMon.put("sMenuName", "Unpaid Delivery Acceptance (" + faDue.length + ")");
        JSONArray laTx = new JSONArray();
        int lnNo = 0;
        for (String lsDue : faDue) {
            JSONObject loTx = new JSONObject();
            loTx.put("sTransNox", "DA" + (++lnNo));
            loTx.put("dDueDatex", lsDue);
            laTx.add(loTx);
        }
        loMon.put("transaction", laTx);
        loMon.put("subModule", new JSONArray());
        JSONArray laData = new JSONArray();
        laData.add(loMon);
        return SystemMonitor.toItems(laData);
    }

    private static List<String> names(TreeItem<MonitorItem> foRoot) {
        List<String> laNames = new ArrayList<>();
        for (TreeItem<MonitorItem> loBand : foRoot.getChildren()) {
            laNames.add(loBand.getValue().getName() + ":" + loBand.getValue().getBandCount());
        }
        return laNames;
    }

    @Test
    public void urgentBandsComeFirst() {
        TreeItem<MonitorItem> loRoot = DashboardController.monitorBands(
                MonitorUrgency.of(items("2026-11-20", "2026-11-30", "2027-01-15"), LocalDate.of(2026, 11, 29), 5));
        assertEquals("[Past due:1, Due within 5 days:1, Other pending:1]", names(loRoot).toString());
        assertTrue(loRoot.getChildren().get(0).getValue().isBand());
        assertEquals("DA1", loRoot.getChildren().get(0).getChildren().get(0).getValue().getId());
        TreeItem<MonitorItem> loMonitor = loRoot.getChildren().get(2).getChildren().get(0);
        assertFalse(loMonitor.isExpanded());
        assertEquals("DA3", loMonitor.getChildren().get(0).getValue().getId());
    }

    @Test
    public void withoutUrgentItemsItIsThePendingList() {
        TreeItem<MonitorItem> loRoot = DashboardController.monitorBands(
                MonitorUrgency.of(items("2027-01-15"), LocalDate.of(2026, 11, 29), 5));
        assertEquals("[Pending:1]", names(loRoot).toString());
    }

    @Test
    public void nothingPending() {
        TreeItem<MonitorItem> loRoot = DashboardController.monitorBands(
                MonitorUrgency.of(new ArrayList<>(), LocalDate.of(2026, 11, 29), 5));
        assertEquals("Nothing pending.", loRoot.getChildren().get(0).getValue().getName());
    }

    @Test
    public void bellTextStopsAt99() {
        assertEquals("99+", DashboardController.badgeText(150));
        assertEquals("3", DashboardController.badgeText(3));
    }

    @Test
    public void pastDueMessageAfterSignIn() {
        MonitorUrgency.View loView = MonitorUrgency.of(
                items("2026-11-20", "2026-11-25", "2026-11-26", "2026-11-28", "2026-12-01"), LocalDate.of(2026, 11, 29), 5);
        String lsText = DashboardController.pastDueMessage(loView, LocalDate.of(2026, 11, 29));
        assertTrue(lsText, lsText.startsWith("4 items in your system monitor are past due:"));
        assertTrue(lsText, lsText.contains("• Unpaid Delivery Acceptance · DA1 (9 days past due)"));
        assertTrue(lsText, lsText.contains("• and 1 more"));
        assertTrue(lsText, lsText.contains("1 more is due within 5 days."));
        assertTrue(lsText, lsText.endsWith("Open the system monitor now?"));
    }

    @Test
    public void onePastDueItem() {
        String lsText = DashboardController.pastDueMessage(
                MonitorUrgency.of(items("2026-11-28"), LocalDate.of(2026, 11, 29), 5), LocalDate.of(2026, 11, 29));
        assertTrue(lsText, lsText.startsWith("1 item in your system monitor is past due:"));
        assertFalse(lsText, lsText.contains("more"));
    }
}
