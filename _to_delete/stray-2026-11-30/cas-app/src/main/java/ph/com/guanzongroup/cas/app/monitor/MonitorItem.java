package ph.com.guanzongroup.cas.app.monitor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One line of the system monitor: a group (a monitor and its count) or a
 * pending transaction under it. A transaction opens the screen of its menu
 * item (menu code) and loads the transaction there.
 */
public final class MonitorItem {

    private final String id;
    private final String name;
    private final String description;
    private final String menuCode;
    private final String industry;
    private final String category;
    private final boolean transaction;
    private String monitorCode = "";
    private String monitorName = "";
    private final List<MonitorItem> children = new ArrayList<>();

    MonitorItem(String fsId, String fsName, String fsDescription, String fsMenuCode,
            String fsIndustry, String fsCategory, boolean fbTransaction) {
        id = nvl(fsId);
        name = nvl(fsName);
        description = nvl(fsDescription);
        menuCode = nvl(fsMenuCode);
        industry = nvl(fsIndustry);
        category = nvl(fsCategory);
        transaction = fbTransaction;
    }

    /** A line that only shows a text (e.g. "Nothing pending."). */
    public static MonitorItem note(String fsText) {
        return new MonitorItem("", fsText, "", "", "", "", false);
    }

    /** Monitor code of a group; transaction number of a transaction. */
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    /** Menu item (xxxSysMenu.sMenuCDxx) whose screen shows the transaction. */
    public String getMenuCode() {
        return menuCode;
    }

    public String getIndustry() {
        return industry;
    }

    public String getCategory() {
        return category;
    }

    /** True for a pending transaction (clickable); false for a group. */
    public boolean isTransaction() {
        return transaction;
    }

    /** True when a click can open it: a transaction of a menu item. */
    /**
     * A transaction that can be opened: by its monitor's menu item, or by a
     * screen that claims the monitor (ScreenEntry.withMonitors).
     */
    public boolean canOpen() {
        return transaction && !id.isEmpty();
    }

    /** The code (sSysMnuCd) of the monitor a transaction belongs to; "" for a monitor itself. */
    public String getMonitorCode() {
        return monitorCode;
    }

    /** The name of the monitor a transaction belongs to, without its count; "" for a monitor itself. */
    public String getMonitorName() {
        return monitorName;
    }

    void setMonitor(String fsCode, String fsName) {
        monitorCode = nvl(fsCode);
        monitorName = nvl(fsName).replaceFirst("\\s*\\(\\d+\\)$", "").trim();
    }

    public List<MonitorItem> getChildren() {
        return Collections.unmodifiableList(children);
    }

    void addChild(MonitorItem foChild) {
        children.add(foChild);
    }

    @Override
    public String toString() {
        return name;
    }

    private static String nvl(String fsValue) {
        return fsValue == null ? "" : fsValue;
    }
}
