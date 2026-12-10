package ph.com.guanzongroup.cas.app.views;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import de.jensd.fx.glyphs.fontawesome.FontAwesomeIcon;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.prefs.Preferences;
import javafx.fxml.FXML;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** The floating menu drawer (owner 2026-12-08): rail icons, recent screens, pin, layout. */
public class MenuDrawerTest {

    private static final String DASHBOARD = "/ph/com/guanzongroup/cas/app/views/Dashboard.fxml";

    @Test
    public void groupIconsComeFromTheGroupName() {
        assertEquals(FontAwesomeIcon.SHOPPING_CART, MenuDrawer.groupIcon("Purchasing"));
        assertEquals(FontAwesomeIcon.CUBES, MenuDrawer.groupIcon("INVENTORY"));
        assertEquals(FontAwesomeIcon.SHIELD, MenuDrawer.groupIcon("Administration"));
        assertEquals(FontAwesomeIcon.COG, MenuDrawer.groupIcon("Parameters"));
        assertEquals(FontAwesomeIcon.FOLDER_OPEN, MenuDrawer.groupIcon("Xyz"));
        assertEquals(FontAwesomeIcon.FOLDER_OPEN, MenuDrawer.groupIcon(null));
    }

    @Test
    public void recentShowsOnlyWhatIsStillInTheMenu() {
        List<String> laRecent = Arrays.asList("A", "B", "C", "D", "E", "F", "G");
        Set<String> laMenu = new HashSet<>(Arrays.asList("B", "C", "D", "E", "F", "G"));
        assertEquals(Arrays.asList("B", "C", "D"), MenuDrawer.firstInMenu(laRecent, s -> s, laMenu::contains, 3));
        assertEquals(Arrays.asList("B", "C", "D", "E", "F"),
                MenuDrawer.firstInMenu(laRecent, s -> s, laMenu::contains, MenuDrawer.RECENT_SHOWN));
        assertTrue(MenuDrawer.firstInMenu(laRecent, s -> s, s -> false, 5).isEmpty());
    }

    @Test
    public void pinIsKeptPerUserAndOffByDefault() throws Exception {
        String lsUser = "menu-drawer-test-" + System.nanoTime();
        try {
            assertFalse(MenuDrawer.isPinned(lsUser));
            MenuDrawer.setPinned(lsUser, true);
            assertTrue(MenuDrawer.isPinned(lsUser));
            assertFalse(MenuDrawer.isPinned(lsUser + "-other"));
            MenuDrawer.setPinned(lsUser, false);
            assertFalse(MenuDrawer.isPinned(lsUser));
        } finally {
            Preferences.userRoot().node("ph/com/guanzongroup/cas-app/menu").remove("pinned." + lsUser);
        }
    }

    /** Every @FXML field of the dashboard has its node (a missing one is null at run time). */
    @Test
    public void dashboardLayoutHasEveryControllerField() throws Exception {
        Set<String> laIds = new HashSet<>();
        Element loDrawer = null;
        try (InputStream loIn = MenuDrawerTest.class.getResourceAsStream(DASHBOARD)) {
            assertNotNull(DASHBOARD, loIn);
            DocumentBuilderFactory loFactory = DocumentBuilderFactory.newInstance();
            loFactory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            NodeList laNodes = loFactory.newDocumentBuilder().parse(loIn).getElementsByTagName("*");
            for (int lnCtr = 0; lnCtr < laNodes.getLength(); lnCtr++) {
                Element loNode = (Element) laNodes.item(lnCtr);
                if (loNode.hasAttribute("fx:id")) {
                    assertTrue("fx:id twice: " + loNode.getAttribute("fx:id"), laIds.add(loNode.getAttribute("fx:id")));
                    if ("anchorLeftSideBarMenu".equals(loNode.getAttribute("fx:id"))) {
                        loDrawer = loNode;
                    }
                }
            }
        }
        for (Field loField : DashboardController.class.getDeclaredFields()) {
            if (loField.isAnnotationPresent(FXML.class)) {
                assertTrue("no node for " + loField.getName(), laIds.contains(loField.getName()));
            }
        }
        //the drawer floats: a gap around it, the scrim under it
        assertNotNull(loDrawer);
        assertEquals("menu-drawer", loDrawer.getAttribute("styleClass"));
        assertEquals("8.0", loDrawer.getAttribute("AnchorPane.leftAnchor"));
        assertTrue(laIds.contains("menuScrim"));
    }
}
