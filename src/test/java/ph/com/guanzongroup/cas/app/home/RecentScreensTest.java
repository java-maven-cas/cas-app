package ph.com.guanzongroup.cas.app.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.prefs.Preferences;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** The recent screens kept per user on this computer. */
public class RecentScreensTest {

    private Preferences node;
    private RecentScreens recent;

    @Before
    public void setUp() {
        node = Preferences.userRoot().node("ph/com/guanzongroup/cas-app-test/" + System.nanoTime());
        recent = new RecentScreens(node);
    }

    @After
    public void tearDown() throws Exception {
        node.removeNode();
    }

    @Test
    public void newestFirstOnceEach() {
        assertTrue(recent.list().isEmpty());
        recent.record("M1", "PO Entry", 1000L);
        recent.record("M2", "Quotation Entry", 2000L);
        recent.record("M1", "PO Entry", 3000L);
        List<RecentScreens.Recent> laList = recent.list();
        assertEquals(2, laList.size());
        assertEquals("M1", laList.get(0).getMenuId());
        assertEquals("PO Entry", laList.get(0).getTitle());
        assertEquals(3000L, laList.get(0).getOpenedAt());
        assertEquals("Quotation Entry", laList.get(1).getTitle());
    }

    @Test
    public void keepsAtMostTen() {
        for (int lnCtr = 0; lnCtr < 14; lnCtr++) {
            recent.record("M" + lnCtr, "Screen\t" + lnCtr, lnCtr);
        }
        List<RecentScreens.Recent> laList = recent.list();
        assertEquals(RecentScreens.MAX, laList.size());
        assertEquals(10, RecentScreens.MAX);
        assertEquals("M13", laList.get(0).getMenuId());
        assertEquals("Screen 13", laList.get(0).getTitle()); //a tab in the title can't break the list
    }

    @Test
    public void ignoresBlanksAndDamage() {
        recent.record("", "Nothing");
        recent.record(null, "Nothing");
        assertTrue(recent.list().isEmpty());
        node.put("screens", "M1\tPO Entry\tnot-a-time\nbroken line\nM2\tQuotation\t5");
        assertEquals(1, recent.list().size());
        assertEquals("M2", recent.list().get(0).getMenuId());
        RecentScreens.forUser("U001/x").list(); //odd characters in the user id are made safe
    }
}
