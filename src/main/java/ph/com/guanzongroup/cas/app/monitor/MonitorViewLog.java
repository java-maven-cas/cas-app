package ph.com.guanzongroup.cas.app.monitor;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.logging.Level;
import java.util.logging.Logger;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import ph.com.guanzongroup.appdriver.base.SQLUtil;

/**
 * Records who opened a system monitor transaction, and when
 * (xxxSysMonitorView, see {@code cas-app/docs/monitor-view.sql}): one row each
 * time a user opens one from the monitor drawer, the home page or Ctrl+K.
 * Record only: nothing reads it on screen.
 *
 * <p>
 * Never stops the screen from opening: an error (for example the table not
 * created yet) is only logged.</p>
 */
public class MonitorViewLog {

    public static final String TABLE = "xxxSysMonitorView";

    /** Where the user opened it from (cSourcexx). */
    public enum Source {
        DRAWER("D"), HOME("H"), SEARCH("S");

        private final String code;

        Source(String fsCode) {
            code = fsCode;
        }

        public String getCode() {
            return code;
        }
    }

    private static final Logger LOG = Logger.getLogger(MonitorViewLog.class.getName());

    private final GRiderCAS poApp;

    public MonitorViewLog(GRiderCAS foApp) {
        poApp = foApp;
    }

    /**
     * Writes the view of a transaction. Industry and company are the
     * dashboard's; the urgency is what the user saw. True when written.
     */
    public boolean record(MonitorItem foItem, Source foSource, String fsIndustry, String fsCompany,
            LocalDate fdToday, int fnSoonDays) {
        if (foItem == null || !foItem.isTransaction()) {
            return false;
        }
        boolean lbStarted = false;
        try {
            String lsSQL = insertSql(foItem, foSource, poApp.getUserID(), poApp.getServerDate(),
                    poApp.getBranchCode(), fsIndustry, fsCompany,
                    MonitorUrgency.level(foItem, fdToday, fnSoonDays));
            poApp.beginTrans("ADD", "MonitorView", "SMVW", foItem.getMonitorCode());
            lbStarted = true;
            poApp.executeQuery(lsSQL, TABLE, poApp.getBranchCode(), "", "");
            poApp.commitTrans();
            return true;
        } catch (Exception ex) {
            if (lbStarted) {
                try {
                    poApp.rollbackTrans();
                } catch (Exception ex2) {
                    LOG.log(Level.FINE, "rollback", ex2);
                }
            }
            LOG.log(Level.WARNING, "Unable to record the view of " + foItem.getId() + " (" + TABLE + ").", ex);
            return false;
        }
    }

    /** The INSERT for one view (INSERT IGNORE: a second click in the same second is not an error). */
    static String insertSql(MonitorItem foItem, Source foSource, String fsUserId, java.util.Date fdViewed,
            String fsBranch, String fsIndustry, String fsCompany, MonitorUrgency.Level foLevel) {
        return "INSERT IGNORE INTO " + TABLE
                + " (sUserIDxx, dViewedxx, sSysMnuCd, sTransNox, sDisplayx, sBranchCd, sIndstCdx, sCompnyID"
                + ", dDueDatex, cUrgentxx, cSourcexx)"
                + " VALUES (" + SQLUtil.toSQL(fsUserId)
                + ", " + SQLUtil.toSQL(fdViewed == null ? null : new Timestamp(fdViewed.getTime()))
                + ", " + SQLUtil.toSQL(foItem.getMonitorCode())
                + ", " + SQLUtil.toSQL(cut(foItem.getId(), 191))
                + ", " + SQLUtil.toSQL(cut(foItem.getName(), 255))
                + ", " + SQLUtil.toSQL(fsBranch)
                + ", " + SQLUtil.toSQL(nvl(fsIndustry))
                + ", " + SQLUtil.toSQL(nvl(fsCompany))
                + ", " + (foItem.getDueDate() == null ? "NULL" : SQLUtil.toSQL(foItem.getDueDate().toString()))
                + ", " + SQLUtil.toSQL(foLevel.getCode())
                + ", " + SQLUtil.toSQL(foSource.getCode()) + ")";
    }

    private static String cut(String fsValue, int fnMax) {
        String lsValue = nvl(fsValue);
        return lsValue.length() > fnMax ? lsValue.substring(0, fnMax) : lsValue;
    }

    private static String nvl(String fsValue) {
        return fsValue == null ? "" : fsValue;
    }
}
