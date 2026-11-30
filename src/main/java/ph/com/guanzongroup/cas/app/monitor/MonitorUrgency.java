package ph.com.guanzongroup.cas.app.monitor;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Which pending transactions are urgent: past due, or due within the next
 * days (cas.properties {@code cas.monitor.due.soon.days}, default 5). Only
 * transactions whose monitor gives a due date (dDueDatex) can be urgent.
 *
 * <p>
 * {@link #of} splits the monitor into the drawer's three bands: past due,
 * due soon (both across all monitors, earliest first) and the rest, still by
 * monitor. A transaction is in one band only. No JavaFX here.</p>
 */
public final class MonitorUrgency {

    /** cas.properties key: how many days ahead count as "due soon". */
    public static final String SOON_DAYS_KEY = "cas.monitor.due.soon.days";
    public static final int DEFAULT_SOON_DAYS = 5;

    public enum Level {
        /** The due date has passed. */
        PAST_DUE("2"),
        /** Due today up to the "due soon" days ahead. */
        DUE_SOON("1"),
        /** Later, or no due date. */
        NONE("0");

        private final String code;

        Level(String fsCode) {
            code = fsCode;
        }

        /** Code kept in the view record (xxxSysMonitorView.cUrgentxx). */
        public String getCode() {
            return code;
        }
    }

    private MonitorUrgency() {
    }

    /** The "due soon" days from cas.properties (default 5; a bad or negative value gives the default). */
    public static int soonDays() {
        try {
            int lnDays = Integer.parseInt(System.getProperty(SOON_DAYS_KEY, "").trim());
            return lnDays >= 0 ? lnDays : DEFAULT_SOON_DAYS;
        } catch (NumberFormatException ex) {
            return DEFAULT_SOON_DAYS;
        }
    }

    public static Level level(MonitorItem foItem, LocalDate fdToday, int fnSoonDays) {
        if (foItem == null || !foItem.isTransaction() || foItem.getDueDate() == null) {
            return Level.NONE;
        }
        long lnDays = ChronoUnit.DAYS.between(fdToday, foItem.getDueDate());
        if (lnDays < 0) {
            return Level.PAST_DUE;
        }
        return lnDays <= fnSoonDays ? Level.DUE_SOON : Level.NONE;
    }

    /** "7 days past due", "1 day past due", "Due today", "Due tomorrow", "Due in 3 days"; "" without a due date. */
    public static String label(MonitorItem foItem, LocalDate fdToday) {
        if (foItem == null || foItem.getDueDate() == null) {
            return "";
        }
        long lnDays = ChronoUnit.DAYS.between(fdToday, foItem.getDueDate());
        if (lnDays < 0) {
            return -lnDays + (lnDays == -1 ? " day" : " days") + " past due";
        }
        if (lnDays == 0) {
            return "Due today";
        }
        return lnDays == 1 ? "Due tomorrow" : "Due in " + lnDays + " days";
    }

    /** The short form for the drawer: "7d past due", "Due today", "Due tomorrow", "Due in 3 days". */
    public static String shortLabel(MonitorItem foItem, LocalDate fdToday) {
        String lsLabel = label(foItem, fdToday);
        return lsLabel.replaceFirst("^(\\d+) days? past due$", "$1d past due");
    }

    /** The monitor split into the drawer's bands. */
    public static View of(List<MonitorItem> faRoots, LocalDate fdToday, int fnSoonDays) {
        List<MonitorItem> laPastDue = new ArrayList<>();
        List<MonitorItem> laDueSoon = new ArrayList<>();
        for (MonitorItem loRoot : faRoots) {
            collect(loRoot, fdToday, fnSoonDays, laPastDue, laDueSoon);
        }
        Comparator<MonitorItem> loByDue = Comparator.comparing(MonitorItem::getDueDate);
        laPastDue.sort(loByDue);
        laDueSoon.sort(loByDue);

        Set<MonitorItem> laUrgent = new HashSet<>(laPastDue);
        laUrgent.addAll(laDueSoon);
        List<MonitorItem> laOthers = new ArrayList<>();
        for (MonitorItem loRoot : faRoots) {
            MonitorItem loLeft = loRoot.without(laUrgent);
            if (loLeft != null) {
                laOthers.add(loLeft);
            }
        }
        return new View(laPastDue, laDueSoon, laOthers, fnSoonDays);
    }

    private static void collect(MonitorItem foItem, LocalDate fdToday, int fnSoonDays,
            List<MonitorItem> faPastDue, List<MonitorItem> faDueSoon) {
        for (MonitorItem loChild : foItem.getChildren()) {
            if (!loChild.isTransaction()) {
                collect(loChild, fdToday, fnSoonDays, faPastDue, faDueSoon);
                continue;
            }
            switch (level(loChild, fdToday, fnSoonDays)) {
                case PAST_DUE:
                    faPastDue.add(loChild);
                    break;
                case DUE_SOON:
                    faDueSoon.add(loChild);
                    break;
                default:
            }
        }
    }

    /** Past due and due soon among a monitor's own transactions (a home card's tags): {past due, due soon}. */
    public static int[] counts(MonitorItem foMonitor, LocalDate fdToday, int fnSoonDays) {
        int[] laCounts = new int[2];
        for (MonitorItem loChild : foMonitor.getChildren()) {
            Level loLevel = level(loChild, fdToday, fnSoonDays);
            if (loLevel == Level.PAST_DUE) {
                laCounts[0]++;
            } else if (loLevel == Level.DUE_SOON) {
                laCounts[1]++;
            }
        }
        return laCounts;
    }

    /** The drawer's three bands. */
    public static final class View {

        private final List<MonitorItem> pastDue;
        private final List<MonitorItem> dueSoon;
        private final List<MonitorItem> others;
        private final int soonDays;

        View(List<MonitorItem> faPastDue, List<MonitorItem> faDueSoon, List<MonitorItem> faOthers, int fnSoonDays) {
            pastDue = Collections.unmodifiableList(faPastDue);
            dueSoon = Collections.unmodifiableList(faDueSoon);
            others = Collections.unmodifiableList(faOthers);
            soonDays = fnSoonDays;
        }

        /** Past-due transactions of every monitor, oldest due date first. */
        public List<MonitorItem> getPastDue() {
            return pastDue;
        }

        /** Transactions due within the "due soon" days, soonest first. */
        public List<MonitorItem> getDueSoon() {
            return dueSoon;
        }

        /** The monitors with what is left (not urgent), as in the monitor. */
        public List<MonitorItem> getOthers() {
            return others;
        }

        public int getSoonDays() {
            return soonDays;
        }

        public boolean hasUrgent() {
            return !pastDue.isEmpty() || !dueSoon.isEmpty();
        }

        /** Past due first, then due soon. */
        public List<MonitorItem> getUrgent() {
            List<MonitorItem> laAll = new ArrayList<>(pastDue);
            laAll.addAll(dueSoon);
            return laAll;
        }

        /** Transactions left in the other band. */
        public int getOtherCount() {
            int lnCount = 0;
            for (MonitorItem loItem : others) {
                lnCount += loItem.getTransactionCount();
            }
            return lnCount;
        }
    }
}
