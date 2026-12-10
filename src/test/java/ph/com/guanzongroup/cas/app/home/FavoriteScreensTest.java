package ph.com.guanzongroup.cas.app.home;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.prefs.Preferences;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** The favorite screens kept per user on this computer (owner 2026-12-08). */
public class FavoriteScreensTest {

    private Preferences node;
    private FavoriteScreens favorites;

    @Before
    public void setUp() {
        node = Preferences.userRoot().node("ph/com/guanzongroup/cas-app-test/fav" + System.nanoTime());
        favorites = new FavoriteScreens(node);
    }

    @After
    public void tearDown() throws Exception {
        node.removeNode();
    }

    @Test
    public void starAndUnstarInOrder() {
        assertTrue(favorites.list().isEmpty());
        assertTrue(favorites.toggle("M1", "PO Entry"));
        assertTrue(favorites.toggle("M2", "Quotation\tEntry"));
        assertTrue(favorites.contains("M1"));
        List<FavoriteScreens.Favorite> laList = favorites.list();
        assertEquals("M1", laList.get(0).getMenuId());
        assertEquals("Quotation Entry", laList.get(1).getTitle()); //a tab in the title can't break the list
        assertTrue(favorites.toggle("M1", "PO Entry"));
        assertFalse(favorites.contains("M1"));
        assertEquals(1, favorites.list().size());
        //kept: a new object on the same node reads it back
        assertTrue(new FavoriteScreens(node).contains("M2"));
    }

    @Test
    public void keepsAtMostTwenty() {
        for (int lnCtr = 0; lnCtr < FavoriteScreens.MAX; lnCtr++) {
            assertTrue(favorites.toggle("M" + lnCtr, "Screen " + lnCtr));
        }
        assertEquals(20, FavoriteScreens.MAX);
        assertFalse(favorites.toggle("M99", "One too many"));
        assertEquals(FavoriteScreens.MAX, favorites.list().size());
        assertTrue(favorites.toggle("M0", "Screen 0")); //unstarring still works when full
    }

    @Test
    public void ignoresBlanksAndDamage() {
        assertFalse(favorites.toggle("", "Nothing"));
        assertFalse(favorites.toggle(null, "Nothing"));
        node.put("screens", "M1\tPO Entry\nbroken line\n\tno code");
        assertEquals(1, favorites.list().size());
        FavoriteScreens.forUser("U001/x").list(); //odd characters in the user id are made safe
    }
}
