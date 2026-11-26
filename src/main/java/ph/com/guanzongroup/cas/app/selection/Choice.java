package ph.com.guanzongroup.cas.app.selection;

/** An industry or company in the F12 lists: code and name. */
public final class Choice {

    private final String id;
    private final String name;
    private final String companies;

    Choice(String fsId, String fsName, String fsCompanies) {
        id = fsId == null ? "" : fsId;
        name = fsName == null ? "" : fsName;
        companies = fsCompanies == null ? "" : fsCompanies;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    /** Industry only: its companies (Industry.sCompnyID, separated by ';'); empty for all. */
    String getCompanies() {
        return companies;
    }

    @Override
    public String toString() {
        return name;
    }
}
