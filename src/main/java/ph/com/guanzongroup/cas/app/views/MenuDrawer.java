package ph.com.guanzongroup.cas.app.views;

import de.jensd.fx.glyphs.fontawesome.FontAwesomeIcon;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.prefs.Preferences;
import ph.com.guanzongroup.cas.app.home.RecentScreens;

/**
 * The menu drawer that floats over the screens (owner 2026-12-08).
 *
 * <p>
 * The rail shows one icon per menu group; a group's icon opens the drawer at
 * that group, the Menu button at every group with the recent screens on top.
 * The drawer closes after a screen is picked, unless the user pinned it beside
 * the screens; that choice is kept per user on this computer.</p>
 */
final class MenuDrawer {

    /** Recent screens shown on top of the full menu. */
    static final int RECENT_SHOWN = 5;

    /** Words of a group name and the icon they give, first match wins. */
    private static final Object[][] ICONS = {
        {new String[]{"admin", "security", "user"}, FontAwesomeIcon.SHIELD},
        {new String[]{"purchas", "procure", "quotation"}, FontAwesomeIcon.SHOPPING_CART},
        {new String[]{"receiv", "deliver", "logistic"}, FontAwesomeIcon.TRUCK},
        {new String[]{"inventor", "stock", "warehouse", "item"}, FontAwesomeIcon.CUBES},
        {new String[]{"sales", "selling", "point of sale"}, FontAwesomeIcon.SHOPPING_BAG},
        {new String[]{"cash", "fund", "disburs", "payment", "check", "treasury"}, FontAwesomeIcon.MONEY},
        {new String[]{"account", "ledger", "journal", "general"}, FontAwesomeIcon.BOOK},
        {new String[]{"report", "inquir", "analysis"}, FontAwesomeIcon.BAR_CHART},
        {new String[]{"client", "customer", "supplier", "employee"}, FontAwesomeIcon.USERS},
        {new String[]{"param", "setting", "setup", "maint", "file"}, FontAwesomeIcon.COG},
        {new String[]{"utilit", "system", "tool"}, FontAwesomeIcon.WRENCH}};

    private MenuDrawer() {
    }

    /** The rail icon of a menu group, from words of its name; a folder when none match. */
    static FontAwesomeIcon groupIcon(String fsGroupName) {
        String lsName = fsGroupName == null ? "" : fsGroupName.toLowerCase(Locale.ROOT);
        for (Object[] laRow : ICONS) {
            for (String lsWord : (String[]) laRow[0]) {
                if (lsName.contains(lsWord)) {
                    return (FontAwesomeIcon) laRow[1];
                }
            }
        }
        return FontAwesomeIcon.FOLDER_OPEN;
    }

    /** The recent screens the user may still open from this menu, newest first, at most fnMax. */
    static List<RecentScreens.Recent> recentInMenu(List<RecentScreens.Recent> faRecent, Predicate<String> foInMenu, int fnMax) {
        return firstInMenu(faRecent, RecentScreens.Recent::getMenuId, foInMenu, fnMax);
    }

    /** The first fnMax items whose menu code is still in the user's menu, in order. */
    static <T> List<T> firstInMenu(List<T> faItems, Function<T, String> foMenuId, Predicate<String> foInMenu, int fnMax) {
        List<T> laShown = new ArrayList<>();
        for (T loItem : faItems) {
            if (laShown.size() >= fnMax) {
                break;
            }
            if (foInMenu.test(foMenuId.apply(loItem))) {
                laShown.add(loItem);
            }
        }
        return laShown;
    }

    /** Pinned beside the screens; not pinned by default (the drawer floats). */
    static boolean isPinned(String fsUserID) {
        try {
            return node().getBoolean(key(fsUserID), false);
        } catch (RuntimeException ex) {
            return false;
        }
    }

    static void setPinned(String fsUserID, boolean fbPinned) {
        try {
            node().putBoolean(key(fsUserID), fbPinned);
        } catch (RuntimeException ex) {
            //not kept: the drawer floats again at the next sign-in
        }
    }

    private static Preferences node() {
        return Preferences.userRoot().node("ph/com/guanzongroup/cas-app/menu");
    }

    private static String key(String fsUserID) {
        return "pinned." + (fsUserID == null || fsUserID.trim().isEmpty() ? "default" : fsUserID.trim());
    }
}
