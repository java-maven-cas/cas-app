package ph.com.guanzongroup.cas.app.home;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/**
 * The screens a user opened last ("Continue where you left off" and the
 * empty Ctrl+K list), kept on this computer per user (java.util.prefs: the
 * registry on Windows). Newest first, at most {@link #MAX}.
 */
public class RecentScreens {

    private static final Logger LOG = Logger.getLogger(RecentScreens.class.getName());
    static final int MAX = 10;
    private static final String KEY = "screens";

    private final Preferences poNode;

    /** One opened screen: its menu item, title and when it was opened. */
    public static final class Recent {

        private final String menuId;
        private final String title;
        private final long openedAt;

        Recent(String fsMenuId, String fsTitle, long fnOpenedAt) {
            menuId = fsMenuId;
            title = fsTitle;
            openedAt = fnOpenedAt;
        }

        public String getMenuId() {
            return menuId;
        }

        public String getTitle() {
            return title;
        }

        /** Milliseconds since 1970 (System.currentTimeMillis). */
        public long getOpenedAt() {
            return openedAt;
        }
    }

    /** The list of one user on this computer. */
    public static RecentScreens forUser(String fsUserId) {
        String lsUser = fsUserId == null || fsUserId.isEmpty() ? "anonymous" : fsUserId.replaceAll("[^A-Za-z0-9_-]", "_");
        return new RecentScreens(Preferences.userRoot().node("ph/com/guanzongroup/cas-app/recent/" + lsUser));
    }

    RecentScreens(Preferences foNode) {
        poNode = foNode;
    }

    public List<Recent> list() {
        List<Recent> laList = new ArrayList<>();
        String lsValue;
        try {
            lsValue = poNode.get(KEY, "");
        } catch (IllegalStateException ex) {
            return laList;
        }
        for (String lsLine : lsValue.split("\n")) {
            String[] laPart = lsLine.split("\t");
            if (laPart.length == 3) {
                try {
                    laList.add(new Recent(laPart[0], laPart[1], Long.parseLong(laPart[2])));
                } catch (NumberFormatException ex) {
                    //skip a damaged line
                }
            }
        }
        return Collections.unmodifiableList(laList);
    }

    /** Puts the screen first (once), keeping at most MAX. */
    public void record(String fsMenuId, String fsTitle) {
        record(fsMenuId, fsTitle, System.currentTimeMillis());
    }

    void record(String fsMenuId, String fsTitle, long fnNow) {
        if (fsMenuId == null || fsMenuId.isEmpty()) {
            return;
        }
        List<Recent> laList = new ArrayList<>(list());
        laList.removeIf(r -> r.getMenuId().equals(fsMenuId));
        laList.add(0, new Recent(fsMenuId, clean(fsTitle), fnNow));
        StringBuilder loValue = new StringBuilder();
        for (int lnCtr = 0; lnCtr < laList.size() && lnCtr < MAX; lnCtr++) {
            Recent loRecent = laList.get(lnCtr);
            if (loValue.length() > 0) {
                loValue.append('\n');
            }
            loValue.append(clean(loRecent.getMenuId())).append('\t').append(loRecent.getTitle()).append('\t').append(loRecent.getOpenedAt());
        }
        try {
            poNode.put(KEY, loValue.toString());
            poNode.flush();
        } catch (BackingStoreException | IllegalStateException ex) {
            LOG.log(Level.FINE, "Unable to keep the recent screens.", ex);
        }
    }

    private static String clean(String fsValue) {
        return fsValue == null ? "" : fsValue.replace('\t', ' ').replace('\n', ' ');
    }
}
