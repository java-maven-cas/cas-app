package ph.com.guanzongroup.cas.app.monitor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

/** Who opened a monitor transaction, and when. */
public class MonitorViewLogTest {

    private GRiderCAS app;
    private MonitorItem item;

    @Before
    public void app() throws Exception {
        app = mock(GRiderCAS.class);
        when(app.getUserID()).thenReturn("M001U0001");
        when(app.getBranchCode()).thenReturn("M001");
        when(app.getServerDate()).thenReturn(Timestamp.valueOf("2026-11-29 22:40:05"));
        item = new MonitorItem("M00126000118", "M00126000118 - 2026-11-07", "Main Office - #DR-5512", "MENU1", "", "", true);
        item.setMonitor("UDA", "Unpaid Delivery Acceptance (9)");
        item.setDueDate(LocalDate.of(2026, 11, 22));
    }

    @Test
    public void oneRowPerOpenedTransaction() throws Exception {
        ArgumentCaptor<String> loSQL = ArgumentCaptor.forClass(String.class);
        when(app.executeQuery(loSQL.capture(), eq(MonitorViewLog.TABLE), eq("M001"), eq(""), eq(""))).thenReturn(1L);

        assertTrue(new MonitorViewLog(app).record(item, MonitorViewLog.Source.HOME, "05", "C001", LocalDate.of(2026, 11, 29), 5));
        verify(app).beginTrans(anyString(), anyString(), anyString(), eq("UDA"));
        verify(app).commitTrans();
        String lsSQL = loSQL.getValue();
        assertTrue(lsSQL, lsSQL.startsWith("INSERT IGNORE INTO xxxSysMonitorView"));
        assertTrue(lsSQL, lsSQL.contains("'M001U0001'"));
        assertTrue(lsSQL, lsSQL.contains("2026-11-29 22:40:05"));
        assertTrue(lsSQL, lsSQL.contains("'UDA', 'M00126000118', 'M00126000118 - 2026-11-07', 'M001', '05', 'C001'"));
        assertTrue(lsSQL, lsSQL.contains("'2026-11-22', '2', 'H')"));
    }

    @Test
    public void notUrgentAndNoDueDate() throws Exception {
        MonitorItem loPO = new MonitorItem("PO1", "PO1", "", "MENU2", "", "", true);
        loPO.setMonitor("UPO", "Undelivered Purchase Order");
        String lsSQL = MonitorViewLog.insertSql(loPO, MonitorViewLog.Source.DRAWER, "U1", null, "M001", "", "",
                MonitorUrgency.Level.NONE);
        assertTrue(lsSQL, lsSQL.contains(", NULL, '0', 'D')"));
    }

    @Test
    public void aFailureNeverStopsTheScreen() throws Exception {
        when(app.executeQuery(anyString(), eq(MonitorViewLog.TABLE), anyString(), anyString(), anyString()))
                .thenThrow(new SQLException("Table 'xxxSysMonitorView' doesn't exist"));
        assertFalse(new MonitorViewLog(app).record(item, MonitorViewLog.Source.DRAWER, "05", "C001", LocalDate.of(2026, 11, 29), 5));
        verify(app).rollbackTrans();
        verify(app, never()).commitTrans();
    }

    @Test
    public void monitorsAndBandsAreNotRecorded() throws Exception {
        assertFalse(new MonitorViewLog(app).record(MonitorItem.band("band:past-due", "Past due", 2),
                MonitorViewLog.Source.DRAWER, "", "", LocalDate.of(2026, 11, 29), 5));
        verify(app, never()).beginTrans(anyString(), anyString(), anyString(), anyString());
    }
}
