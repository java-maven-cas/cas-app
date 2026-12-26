package ph.com.guanzongroup.cas.app;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import ph.com.guanzongroup.appdriver.base.SQLUtil;

/**
 * Same-PC re-login (owner decision 2026-12-24).
 *
 * <p>appdriver-base marks a user as logged in at login (xxxSysUser.cLogStatx = 1) and only a normal logout clears
 * it. After a crash, End task, shutdown or power loss the mark stays and every later login of that user is refused
 * with "Loging to two station simultaneously is not permitted!", even on the same PC.
 *
 * <p>This class lets the user back in when the mark was left by this same PC: the user is still marked as logged
 * in and the user's latest login row (xxxSysUserLog) was written by this computer. The mark is then cleared with
 * {@link GRiderCAS#resetLoginState(String)} so the login can be tried again. A mark left by another PC is never
 * cleared: the "two stations" rule stays for other PCs.
 *
 * <p>Note: the PC is known by its computer name (MiscUtil.getPCName, the same name the login row keeps).
 */
public final class SameStationLogin {

    private static final Logger LOG = Logger.getLogger(SameStationLogin.class.getName());

    /** LOGIN value of xxxSysUser.cLogStatx (UserLogState.LOGIN). */
    private static final String LOGGED_IN = "1";

    private SameStationLogin() {
    }

    /**
     * Clears the user's login mark when it was left by this PC.
     *
     * @param foApp       the application driver of the failed login (connected).
     * @param fsUserID    the user id that could not log in.
     * @param fsThisPC    the name of this computer.
     * @return true when the mark was cleared and the login may be tried again.
     */
    public static boolean reclaim(GRiderCAS foApp, String fsUserID, String fsThisPC) {
        if (foApp == null || isBlank(fsUserID) || isBlank(fsThisPC)) {
            return false;
        }
        try {
            if (!isMarkedLoggedIn(foApp, fsUserID)) {
                return false;
            }
            String lsLastPC = lastLoginPC(foApp, fsUserID);
            if (!isSameStation(lsLastPC, fsThisPC)) {
                return false;
            }
            if (!foApp.resetLoginState(fsUserID)) {
                return false;
            }
            LOG.log(Level.INFO, "Login mark of {0} cleared: left by this PC ({1}).", new Object[]{fsUserID, fsThisPC});
            return true;
        } catch (SQLException ex) {
            LOG.log(Level.WARNING, "Unable to check the login of " + fsUserID + " on this PC.", ex);
            return false;
        }
    }

    /** Whether the last login PC and this PC are the same computer (names compared without case). */
    static boolean isSameStation(String fsLastPC, String fsThisPC) {
        return !isBlank(fsLastPC) && !isBlank(fsThisPC) && fsLastPC.trim().equalsIgnoreCase(fsThisPC.trim());
    }

    private static boolean isMarkedLoggedIn(GRiderCAS foApp, String fsUserID) throws SQLException {
        String lsSQL = "SELECT cLogStatx FROM xxxSysUser WHERE sUserIDxx = " + SQLUtil.toSQL(fsUserID);
        try (ResultSet loRS = foApp.executeQuery(lsSQL)) {
            return loRS != null && loRS.next() && LOGGED_IN.equals(loRS.getString("cLogStatx"));
        }
    }

    /** Computer of the user's latest login row; "" when there is none. */
    private static String lastLoginPC(GRiderCAS foApp, String fsUserID) throws SQLException {
        String lsSQL = "SELECT IFNULL(sComptrNm, '') sComptrNm FROM xxxSysUserLog"
                + " WHERE sUserIDxx = " + SQLUtil.toSQL(fsUserID)
                + " ORDER BY dLogInxxx DESC, sLogNoxxx DESC LIMIT 1";
        try (ResultSet loRS = foApp.executeQuery(lsSQL)) {
            return loRS != null && loRS.next() ? loRS.getString("sComptrNm") : "";
        }
    }

    private static boolean isBlank(String fsValue) {
        return fsValue == null || fsValue.trim().isEmpty();
    }
}
