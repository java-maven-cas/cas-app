package ph.com.guanzongroup.cas.app.selection;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import ph.com.guanzongroup.appdriver.base.MiscUtil;
import ph.com.guanzongroup.appdriver.base.SQLUtil;

/**
 * The lists of the F12 window (select industry and company), as integsys'
 * SelectIndustryCompany: active industries, and the active companies of an
 * industry (Industry.sCompnyID, codes separated by ';'; empty: all).
 */
public class IndustryCompanyList {

    private final GRiderCAS poApp;

    public IndustryCompanyList(GRiderCAS foApp) {
        poApp = foApp;
    }

    /**
     * Only users of the main office or the general industry may switch (the
     * integsys rule: sys.main.industry, sys.general.industry).
     */
    public static boolean canSwitch(String fsUserIndustry) {
        if (fsUserIndustry == null || fsUserIndustry.isEmpty()) {
            return false;
        }
        return fsUserIndustry.equals(System.getProperty("sys.main.industry"))
                || fsUserIndustry.equals(System.getProperty("sys.general.industry"));
    }

    public List<Choice> industries() throws SQLException {
        List<Choice> laList = new ArrayList<>();
        ResultSet loRS = poApp.executeQuery("SELECT sIndstCdx, sDescript, sCompnyID FROM Industry"
                + " WHERE cRecdStat = '1'"
                + " ORDER BY sDescript");
        try {
            while (loRS.next()) {
                laList.add(new Choice(loRS.getString("sIndstCdx"), loRS.getString("sDescript"), loRS.getString("sCompnyID")));
            }
        } finally {
            MiscUtil.close(loRS);
        }
        return laList;
    }

    public List<Choice> companies(Choice foIndustry) throws SQLException {
        String lsSQL = "SELECT sCompnyID, sCompnyNm FROM Company WHERE cRecdStat = '1'";
        String lsCodes = "";
        if (foIndustry != null) {
            for (String lsCode : foIndustry.getCompanies().split(";")) {
                if (!lsCode.trim().isEmpty()) {
                    lsCodes += ", " + SQLUtil.toSQL(lsCode.trim());
                }
            }
        }
        if (!lsCodes.isEmpty()) {
            lsSQL += " AND sCompnyID IN (" + lsCodes.substring(2) + ")";
        }
        lsSQL += " ORDER BY sCompnyNm";

        List<Choice> laList = new ArrayList<>();
        ResultSet loRS = poApp.executeQuery(lsSQL);
        try {
            while (loRS.next()) {
                laList.add(new Choice(loRS.getString("sCompnyID"), loRS.getString("sCompnyNm"), ""));
            }
        } finally {
            MiscUtil.close(loRS);
        }
        return laList;
    }

    /** Position of the code in the list; -1 when it isn't there. */
    public static int indexOf(List<Choice> faList, String fsId) {
        for (int lnCtr = 0; lnCtr < faList.size(); lnCtr++) {
            if (faList.get(lnCtr).getId().equals(fsId)) {
                return lnCtr;
            }
        }
        return -1;
    }
}
