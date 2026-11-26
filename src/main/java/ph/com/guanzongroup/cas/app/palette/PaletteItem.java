package ph.com.guanzongroup.cas.app.palette;

/** One result of the Ctrl+K search. */
public final class PaletteItem {

    /** What a result opens. */
    public enum Kind {
        /** A screen (menu item) the user may open. */
        SCREEN("Screens"),
        /** A pending transaction from the system monitor. */
        TRANSACTION("Waiting on you"),
        /** A command, like switching the industry. */
        ACTION("Actions"),
        /** A screen opened recently (empty search). */
        RECENT("Recent");

        private final String section;

        Kind(String fsSection) {
            section = fsSection;
        }

        /** Heading the results of this kind are listed under. */
        public String getSection() {
            return section;
        }
    }

    private final Kind kind;
    private final String title;
    private final String note;
    private final int matchStart;
    private final int matchLength;
    private final Runnable action;

    PaletteItem(Kind foKind, String fsTitle, String fsNote, int fnMatchStart, int fnMatchLength, Runnable foAction) {
        kind = foKind;
        title = fsTitle == null ? "" : fsTitle;
        note = fsNote == null ? "" : fsNote;
        matchStart = fnMatchStart;
        matchLength = fnMatchLength;
        action = foAction;
    }

    public Kind getKind() {
        return kind;
    }

    public String getTitle() {
        return title;
    }

    /** Where it is (menu path), what it is, or its shortcut; shown on the right. */
    public String getNote() {
        return note;
    }

    /** Start of the typed text in the title (bold); -1 when the title doesn't contain it. */
    public int getMatchStart() {
        return matchStart;
    }

    public int getMatchLength() {
        return matchLength;
    }

    /** Opens it. */
    public void run() {
        if (action != null) {
            action.run();
        }
    }

    @Override
    public String toString() {
        return title;
    }
}
