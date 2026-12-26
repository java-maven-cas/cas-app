package ph.com.guanzongroup.cas.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.sql.SQLException;
import org.junit.Before;
import org.junit.Test;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;

/** Same-PC re-login (owner decision 2026-12-24). No database: the driver is mocked. */
public class SameStationLoginTest {

    private static final String USER = "M001260023";
    private GRiderCAS app;

    @Before
    public void setUp() throws Exception {
        app = mock(GRiderCAS.class);
        when(app.resetLoginState(USER)).thenReturn(true);
    }

    private static ResultSet oneRow(String fsColumn, String fsValue) throws SQLException {
        ResultSet loRS = mock(ResultSet.class);
        when(loRS.next()).thenReturn(true, false);
        when(loRS.getString(fsColumn)).thenReturn(fsValue);
        return loRS;
    }

    private static ResultSet noRow() throws SQLException {
        ResultSet loRS = mock(ResultSet.class);
        when(loRS.next()).thenReturn(false);
        return loRS;
    }

    private void given(String fsLogState, String fsLastPC) throws SQLException {
        ResultSet loUser = fsLogState == null ? noRow() : oneRow("cLogStatx", fsLogState);
        ResultSet loLog = fsLastPC == null ? noRow() : oneRow("sComptrNm", fsLastPC);
        when(app.executeQuery(startsWith("SELECT cLogStatx"))).thenReturn(loUser);
        when(app.executeQuery(startsWith("SELECT IFNULL(sComptrNm"))).thenReturn(loLog);
    }

    @Test
    public void aLoginLeftByThisPCIsCleared() throws Exception {
        given("1", "MIS_SEG23");
        assertTrue(SameStationLogin.reclaim(app, USER, "mis_seg23"));
        verify(app).resetLoginState(USER);
    }

    @Test
    public void aLoginLeftByAnotherPCStays() throws Exception {
        given("1", "GK_CLT21");
        assertFalse(SameStationLogin.reclaim(app, USER, "MIS_SEG23"));
        verify(app, never()).resetLoginState(anyString());
    }

    @Test
    public void nothingIsClearedWhenTheUserIsNotMarked() throws Exception {
        given("0", "MIS_SEG23");
        assertFalse(SameStationLogin.reclaim(app, USER, "MIS_SEG23"));
        given(null, "MIS_SEG23");
        assertFalse(SameStationLogin.reclaim(app, USER, "MIS_SEG23"));
        verify(app, never()).resetLoginState(anyString());
    }

    @Test
    public void noLoginRowOrNoPCNameClearsNothing() throws Exception {
        given("1", null);
        assertFalse(SameStationLogin.reclaim(app, USER, "MIS_SEG23"));
        given("1", "");
        assertFalse(SameStationLogin.reclaim(app, USER, "MIS_SEG23"));
        given("1", "MIS_SEG23");
        assertFalse(SameStationLogin.reclaim(app, USER, ""));
        assertFalse(SameStationLogin.reclaim(app, "", "MIS_SEG23"));
        assertFalse(SameStationLogin.reclaim(null, USER, "MIS_SEG23"));
        verify(app, never()).resetLoginState(anyString());
    }

    @Test
    public void aDatabaseErrorClearsNothing() throws Exception {
        when(app.executeQuery(anyString())).thenThrow(new SQLException("Connection lost"));
        assertFalse(SameStationLogin.reclaim(app, USER, "MIS_SEG23"));
        verify(app, never()).resetLoginState(anyString());
    }

    @Test
    public void whenTheMarkWasAlreadyClearedTheLoginIsNotRetried() throws Exception {
        given("1", "MIS_SEG23");
        when(app.resetLoginState(USER)).thenReturn(false);
        assertFalse(SameStationLogin.reclaim(app, USER, "MIS_SEG23"));
    }

    @Test
    public void sameStationComparesNamesWithoutCaseOrSpaces() {
        assertTrue(SameStationLogin.isSameStation("MIS-PC", " mis-pc "));
        assertFalse(SameStationLogin.isSameStation("MIS-PC", "MIS-PC2"));
        assertFalse(SameStationLogin.isSameStation(null, "MIS-PC"));
        assertFalse(SameStationLogin.isSameStation("MIS-PC", null));
    }
}
