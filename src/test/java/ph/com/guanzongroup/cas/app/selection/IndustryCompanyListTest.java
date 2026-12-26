package ph.com.guanzongroup.cas.app.selection;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.ResultSet;
import java.util.Arrays;
import java.util.List;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** The lists and the switching rule of the F12 window. */
public class IndustryCompanyListTest {

    private GRiderCAS gr;
    private String psMain;
    private String psGeneral;

    @Before
    public void setUp() {
        gr = mock(GRiderCAS.class);
        psMain = System.getProperty("sys.main.industry");
        psGeneral = System.getProperty("sys.general.industry");
        System.setProperty("sys.main.industry", "00");
        System.setProperty("sys.general.industry", "09");
    }

    @After
    public void restore() {
        restore("sys.main.industry", psMain);
        restore("sys.general.industry", psGeneral);
    }

    private static void restore(String fsKey, String fsValue) {
        if (fsValue == null) {
            System.clearProperty(fsKey);
        } else {
            System.setProperty(fsKey, fsValue);
        }
    }

    /** A result set of rows {column, value, column, value, ...}. */
    private static ResultSet rows(String[]... faRows) throws Exception {
        ResultSet loRS = mock(ResultSet.class);
        final int[] lnRow = {-1};
        when(loRS.next()).thenAnswer(i -> ++lnRow[0] < faRows.length);
        when(loRS.getString(anyString())).thenAnswer(i -> {
            String[] laRow = faRows[lnRow[0]];
            for (int lnCtr = 0; lnCtr < laRow.length; lnCtr += 2) {
                if (laRow[lnCtr].equals(i.getArgument(0))) {
                    return laRow[lnCtr + 1];
                }
            }
            return null;
        });
        return loRS;
    }

    @Test
    public void onlyMainOfficeAndGeneralSwitch() {
        assertTrue(IndustryCompanyList.canSwitch("00"));
        assertTrue(IndustryCompanyList.canSwitch("09"));
        assertFalse(IndustryCompanyList.canSwitch("02"));
        assertFalse(IndustryCompanyList.canSwitch(""));
        assertFalse(IndustryCompanyList.canSwitch(null));
    }

    @Test
    public void industriesAndTheirCompanies() throws Exception {
        ResultSet loIndustries = rows(
                new String[]{"sIndstCdx", "09", "sDescript", "General", "sCompnyID", "C001; C002"},
                new String[]{"sIndstCdx", "02", "sDescript", "Motorcycle", "sCompnyID", null});
        when(gr.executeQuery(anyString())).thenReturn(loIndustries);
        IndustryCompanyList loLists = new IndustryCompanyList(gr);
        List<Choice> laIndustries = loLists.industries();
        assertEquals(2, laIndustries.size());
        assertEquals("General", laIndustries.get(0).toString());
        assertEquals(1, IndustryCompanyList.indexOf(laIndustries, "02"));
        assertEquals(-1, IndustryCompanyList.indexOf(laIndustries, "07"));
        verify(gr).executeQuery("SELECT sIndstCdx, sDescript, sCompnyID FROM Industry WHERE cRecdStat = '1' ORDER BY sDescript");

        ResultSet loCompanies = rows(new String[]{"sCompnyID", "C001", "sCompnyNm", "Guanzon"});
        when(gr.executeQuery(anyString())).thenReturn(loCompanies);
        List<Choice> laCompanies = loLists.companies(laIndustries.get(0));
        assertEquals("C001", laCompanies.get(0).getId());
        assertEquals("Guanzon", laCompanies.get(0).getName());
        verify(gr).executeQuery("SELECT sCompnyID, sCompnyNm FROM Company WHERE cRecdStat = '1'"
                + " AND sCompnyID IN ('C001', 'C002') ORDER BY sCompnyNm");

        //an industry without a company list: every active company
        ResultSet loNone = rows();
        when(gr.executeQuery(anyString())).thenReturn(loNone);
        loLists.companies(laIndustries.get(1));
        loLists.companies(null);
        verify(gr, org.mockito.Mockito.times(2)).executeQuery("SELECT sCompnyID, sCompnyNm FROM Company WHERE cRecdStat = '1' ORDER BY sCompnyNm");
        assertEquals(Arrays.asList(), loLists.companies(laIndustries.get(1)));
    }
}
