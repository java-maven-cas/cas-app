package ph.com.guanzongroup.cas.app.monitor;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import ph.com.guanzongroup.cas.sysmonitor.SystemMonitorMenu;

/**
 * Reads the system monitor (cas-sysmonitor, the xxxSysMenuMonitor table) for
 * the dashboard's industry, category and company: what integsys showed in its
 * right side bar.
 *
 * <p>
 * No JavaFX here; the dashboard turns the items into its tree.</p>
 */
public class SystemMonitor {

    private static final Logger LOG = Logger.getLogger(SystemMonitor.class.getName());
    /** Product of the CAS monitors, as integsys. */
    static final String PRODUCT_ID = "CAS";

    private final GRiderCAS poApp;

    public SystemMonitor(GRiderCAS foApp) {
        poApp = foApp;
    }

    /** The monitor tree and the number of pending transactions. */
    public static final class Result {

        private final List<MonitorItem> items;
        private final int count;
        private final String message;

        Result(List<MonitorItem> faItems, int fnCount, String fsMessage) {
            items = Collections.unmodifiableList(faItems);
            count = fnCount;
            message = fsMessage;
        }

        /** Top-level groups. Empty when nothing is pending. */
        public List<MonitorItem> getItems() {
            return items;
        }

        /** Pending transactions in all groups (the badge on the button). */
        public int getCount() {
            return count;
        }

        /** Why the list is empty ("No record found!", a database error); null when loaded. */
        public String getMessage() {
            return message;
        }
    }

    /**
     * Runs every monitor of the industry. A failure gives an empty result
     * with the message; it never throws (the dashboard refreshes this every
     * minute).
     */
    public Result load(String fsIndustry, String fsCategory, String fsCompany) {
        try {
            SystemMonitorMenu loMenu = newMenu();
            loMenu.setIndustryCode(nvl(fsIndustry));
            loMenu.setCategoryCode(nvl(fsCategory)); //processMonitoring fails on a null category
            if (!nvl(fsCompany).isEmpty()) {
                loMenu.setCompanyFilter(new String[]{fsCompany});
            }
            JSONObject loJSON = loMenu.processMonitoring();
            if (!"success".equals(loJSON.get("result"))) {
                return new Result(new ArrayList<>(), 0, (String) loJSON.get("message"));
            }
            return new Result(toItems((JSONArray) loJSON.get("data")), loMenu.getMonitoringCount(), null);
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "System monitor failed.", ex);
            return new Result(new ArrayList<>(), 0, ex.getMessage());
        }
    }

    /** The cas-sysmonitor reader (tests replace it). */
    protected SystemMonitorMenu newMenu() {
        return new SystemMonitorMenu(poApp, PRODUCT_ID);
    }

    /**
     * Turns processMonitoring's data into items: each monitor with its
     * sub-monitors ("subModule") and pending transactions ("transaction").
     */
    public static List<MonitorItem> toItems(JSONArray faData) {
        List<MonitorItem> laItems = new ArrayList<>();
        if (faData == null) {
            return laItems;
        }
        for (Object loObject : faData) {
            JSONObject loNode = (JSONObject) loObject;
            String lsMenuCode = (String) loNode.get("sMenuCDxx");
            MonitorItem loGroup = new MonitorItem(
                    (String) loNode.get("sSysMnuCd"),
                    (String) loNode.get("sMenuName"),
                    (String) loNode.get("sDescript"),
                    lsMenuCode,
                    (String) loNode.get("sIndstCdx"),
                    (String) loNode.get("sCategrCd"),
                    false);

            for (MonitorItem loChild : toItems((JSONArray) loNode.get("subModule"))) {
                loGroup.addChild(loChild);
            }

            JSONArray laTransactions = (JSONArray) loNode.get("transaction");
            if (laTransactions != null) {
                for (Object loObj : laTransactions) {
                    JSONObject loRow = (JSONObject) loObj;
                    String lsTransNo = (String) loRow.get("sTransNox");
                    String lsName = (String) loRow.get("sDisplayNme");
                    String lsTip = (String) loRow.get("sToolTipx");
                    MonitorItem loTx = new MonitorItem(
                            lsTransNo,
                            lsName != null ? lsName : lsTransNo,
                            lsTip != null ? lsTip : "Transaction",
                            lsMenuCode,
                            (String) loRow.get("sIndstCdx"),
                            (String) loRow.get("sCategrCd"),
                            true);
                    loTx.setMonitor(loGroup.getId(), loGroup.getName());
                    loTx.setDueDate(dueDate(loRow.get("dDueDatex")));
                    loGroup.addChild(loTx);
                }
            }
            laItems.add(loGroup);
        }
        return laItems;
    }

    /**
     * A transaction's due date from the monitor row: a date, or text
     * starting with yyyy-MM-dd (as MiscUtil.RS2JSON gives it); null otherwise.
     */
    static LocalDate dueDate(Object foValue) {
        if (foValue instanceof java.sql.Date) {
            return ((java.sql.Date) foValue).toLocalDate();
        }
        if (foValue instanceof java.util.Date) {
            return new java.sql.Date(((java.util.Date) foValue).getTime()).toLocalDate();
        }
        if (foValue instanceof LocalDate) {
            return (LocalDate) foValue;
        }
        String lsValue = foValue == null ? "" : foValue.toString().trim();
        if (lsValue.length() < 10) {
            return null;
        }
        try {
            return LocalDate.parse(lsValue.substring(0, 10));
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    /** A monitor with pending transactions: a card on the home page. */
    public static final class Card {

        private final MonitorItem item;
        private final String title;
        private final int count;
        private int pastDue;
        private int dueSoon;

        Card(MonitorItem foItem, String fsTitle, int fnCount) {
            item = foItem;
            title = fsTitle;
            count = fnCount;
        }

        /** Its past-due transactions (a red tag on the card). */
        public int getPastDue() {
            return pastDue;
        }

        /** Its transactions due soon (an amber tag on the card). */
        public int getDueSoon() {
            return dueSoon;
        }

        /** The monitor (group) in the tree. */
        public MonitorItem getItem() {
            return item;
        }

        /** Its name without the count processMonitoring adds ("Unapproved PO (2)" gives "Unapproved PO"). */
        public String getTitle() {
            return title;
        }

        /** Its pending transactions. */
        public int getCount() {
            return count;
        }
    }

    /** Every monitor that has pending transactions of its own, in tree order. */
    public static List<Card> cards(List<MonitorItem> faItems) {
        return cards(faItems, LocalDate.now(), MonitorUrgency.soonDays());
    }

    /** The cards, with each one's past-due and due-soon counts. */
    public static List<Card> cards(List<MonitorItem> faItems, LocalDate fdToday, int fnSoonDays) {
        List<Card> laCards = new ArrayList<>();
        for (MonitorItem loItem : faItems) {
            addCards(loItem, laCards);
        }
        for (Card loCard : laCards) {
            int[] laCounts = MonitorUrgency.counts(loCard.item, fdToday, fnSoonDays);
            loCard.pastDue = laCounts[0];
            loCard.dueSoon = laCounts[1];
        }
        return laCards;
    }

    private static void addCards(MonitorItem foItem, List<Card> faCards) {
        int lnCount = 0;
        for (MonitorItem loChild : foItem.getChildren()) {
            if (loChild.isTransaction()) {
                lnCount++;
            }
        }
        if (lnCount > 0) {
            faCards.add(new Card(foItem, foItem.getName().replaceFirst("\\s*\\(\\d+\\)$", ""), lnCount));
        }
        for (MonitorItem loChild : foItem.getChildren()) {
            if (!loChild.isTransaction()) {
                addCards(loChild, faCards);
            }
        }
    }

    private static String nvl(String fsValue) {
        return fsValue == null ? "" : fsValue;
    }
}
