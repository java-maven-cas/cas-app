package ph.com.guanzongroup.cas.app.home;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * The screens a user starred in the menu drawer, kept on this computer per
 * user (java.util.prefs: the registry on Windows; owner 2026-12-08). In the
 * order they were starred, at most {@link #MAX}. Only menu codes and titles
 * are kept: the menu still decides what the user may open.
 */
public class FavoriteScreens {

    private static final Logger LOG = Logger.getLogger(FavoriteScreens.class.getName());
    public static final int MAX = 20;
    private static final String KEY = "screens";

    private final Preferences poNode;

    /** One starred screen: its menu item and title. */
    public static final class Favorite {

        private final String menuId;
        private final String title;

        Favorite(String fsMenuId, String fsTitle) {
            menuId = fsMenuId;
            title = fsTitle;
        }

        public String getMenuId() {
            return menuId;
        }

        public String getTitle() {
            return title;
        }
    }

    /** The list of one user on this computer. */
    public static FavoriteScreens forUser(String fsUserId) {
        String lsUser = fsUserId == null || fsUserId.isEmpty() ? "anonymous" : fsUserId.replaceAll("[^A-Za-z0-9_-]", "_");
        return new FavoriteScreens(Preferences.userRoot().node("ph/com/guanzongroup/cas-app/favorites/" + lsUser));
    }

    FavoriteScreens(Preferences foNode) {
        poNode = foNode;
    }

    public List<Favorite> list() {
        List<Favorite> laList = new ArrayList<>();
        String lsValue;
        try {
            lsValue = poNode.get(KEY, "");
        } catch (IllegalStateException ex) {
            return laList;
        }
        for (String lsLine : lsValue.split("\n")) {
            String[] laPart = lsLine.split("\t");
            if (laPart.length == 2 && !laPart[0].isEmpty()) {
                laList.add(new Favorite(laPart[0], laPart[1]));
            }
        }
        return Collections.unmodifiableList(laList);
    }

    public boolean contains(String fsMenuId) {
        return list().stream().anyMatch(f -> f.getMenuId().equals(fsMenuId));
    }

    /**
     * Stars or unstars a screen. Returns false when it could not be starred
     * (blank code, or already {@link #MAX} favorites).
     */
    public boolean toggle(String fsMenuId, String fsTitle) {
        if (fsMenuId == null || fsMenuId.isEmpty()) {
            return false;
        }
        List<Favorite> laList = new ArrayList<>(list());
        if (laList.removeIf(f -> f.getMenuId().equals(fsMenuId))) {
            save(laList);
            return true;
        }
        if (laList.size() >= MAX) {
            return false;
        }
        laList.add(new Favorite(clean(fsMenuId), clean(fsTitle)));
        save(laList);
        return true;
    }

    private void save(List<Favorite> faList) {
        StringBuilder loValue = new StringBuilder();
        for (Favorite loFavorite : faList) {
            if (loValue.length() > 0) {
                loValue.append('\n');
            }
            loValue.append(clean(loFavorite.getMenuId())).append('\t').append(clean(loFavorite.getTitle()));
        }
        try {
            poNode.put(KEY, loValue.toString());
            poNode.flush();
        } catch (BackingStoreException | IllegalStateException ex) {
            LOG.log(Level.WARNING, "Unable to keep the favorite screens.", ex);
        }
    }

    private static String clean(String fsValue) {
        return fsValue == null ? "" : fsValue.replace('\t', ' ').replace('\n', ' ');
    }
}
