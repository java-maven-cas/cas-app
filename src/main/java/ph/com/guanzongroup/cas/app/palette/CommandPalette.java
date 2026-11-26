package ph.com.guanzongroup.cas.app.palette;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * The Ctrl+K search: what to list for the typed text. No JavaFX here.
 *
 * <p>
 * Screens match by name (then by menu path), pending transactions by number
 * or name, actions by name. Every word typed must appear. Results come in
 * that order, best match first (name starts with the text, then a word
 * starts with it, then it appears anywhere). An empty search lists the
 * recent screens and the actions.</p>
 */
public class CommandPalette {

    static final int MAX_SCREENS = 8;
    static final int MAX_TRANSACTIONS = 5;

    private final List<Entry> screens = new ArrayList<>();
    private final List<Entry> transactions = new ArrayList<>();
    private final List<Entry> actions = new ArrayList<>();
    private final List<Entry> recent = new ArrayList<>();

    private static final class Entry {

        final String title;
        final String note;
        final String extra; //also searched, never shown: menu path, transaction number
        final Runnable action;

        Entry(String fsTitle, String fsNote, String fsExtra, Runnable foAction) {
            title = fsTitle == null ? "" : fsTitle;
            note = fsNote == null ? "" : fsNote;
            extra = fsExtra == null ? "" : fsExtra;
            action = foAction;
        }
    }

    private static final class Hit {

        final Entry entry;
        final int score;
        final int start;
        final int length;

        Hit(Entry foEntry, int fnScore, int fnStart, int fnLength) {
            entry = foEntry;
            score = fnScore;
            start = fnStart;
            length = fnLength;
        }
    }

    public void clear() {
        screens.clear();
        transactions.clear();
        actions.clear();
        recent.clear();
    }

    /** A screen the user may open; fsPath is its menu path ("Purchasing › Quotation"). */
    public void addScreen(String fsTitle, String fsPath, Runnable foOpen) {
        screens.add(new Entry(fsTitle, fsPath, fsPath, foOpen));
    }

    /** A pending transaction; found by its number or its name. */
    public void addTransaction(String fsTransNo, String fsTitle, String fsMonitor, Runnable foOpen) {
        transactions.add(new Entry(fsTitle, fsMonitor, fsTransNo, foOpen));
    }

    /** A command; fsKey is its shortcut, shown on the right. */
    public void addAction(String fsTitle, String fsKey, Runnable foRun) {
        actions.add(new Entry(fsTitle, fsKey, "", foRun));
    }

    /** A screen opened recently, listed when nothing is typed. */
    public void addRecent(String fsTitle, String fsNote, Runnable foOpen) {
        recent.add(new Entry(fsTitle, fsNote, "", foOpen));
    }

    public List<PaletteItem> search(String fsText) {
        String lsText = fsText == null ? "" : fsText.trim().toLowerCase(Locale.ROOT);
        List<PaletteItem> laItems = new ArrayList<>();
        if (lsText.isEmpty()) {
            for (Entry loEntry : recent) {
                laItems.add(new PaletteItem(PaletteItem.Kind.RECENT, loEntry.title, loEntry.note, -1, 0, loEntry.action));
            }
            for (Entry loEntry : actions) {
                laItems.add(new PaletteItem(PaletteItem.Kind.ACTION, loEntry.title, loEntry.note, -1, 0, loEntry.action));
            }
            return laItems;
        }
        String[] laWords = lsText.split("\\s+");
        add(laItems, PaletteItem.Kind.SCREEN, screens, laWords, MAX_SCREENS);
        add(laItems, PaletteItem.Kind.TRANSACTION, transactions, laWords, MAX_TRANSACTIONS);
        add(laItems, PaletteItem.Kind.ACTION, actions, laWords, Integer.MAX_VALUE);
        return laItems;
    }

    private static void add(List<PaletteItem> faItems, PaletteItem.Kind foKind, List<Entry> faEntries, String[] faWords, int fnMax) {
        List<Hit> laHits = new ArrayList<>();
        for (Entry loEntry : faEntries) {
            Hit loHit = match(loEntry, faWords);
            if (loHit != null) {
                laHits.add(loHit);
            }
        }
        laHits.sort(Comparator.<Hit>comparingInt(h -> h.score)
                .thenComparingInt(h -> h.entry.title.length())
                .thenComparing(h -> h.entry.title));
        for (int lnCtr = 0; lnCtr < laHits.size() && lnCtr < fnMax; lnCtr++) {
            Hit loHit = laHits.get(lnCtr);
            faItems.add(new PaletteItem(foKind, loHit.entry.title, loHit.entry.note, loHit.start, loHit.length, loHit.entry.action));
        }
    }

    /** Null when a word is missing; else the score of the first word (lower is better). */
    static Hit match(Entry foEntry, String[] faWords) {
        String lsTitle = foEntry.title.toLowerCase(Locale.ROOT);
        String lsAll = lsTitle + " " + foEntry.extra.toLowerCase(Locale.ROOT);
        for (String lsWord : faWords) {
            if (!lsAll.contains(lsWord)) {
                return null;
            }
        }
        String lsFirst = faWords[0];
        int lnStart = lsTitle.indexOf(lsFirst);
        if (lnStart < 0) {
            return new Hit(foEntry, 3, -1, 0); //matched by the path or number only
        }
        int lnScore;
        if (lnStart == 0) {
            lnScore = 0;
        } else if (wordStart(lsTitle, lsFirst) >= 0) {
            lnStart = wordStart(lsTitle, lsFirst);
            lnScore = 1;
        } else {
            lnScore = 2;
        }
        return new Hit(foEntry, lnScore, lnStart, lsFirst.length());
    }

    /** Position where a word of the title starts with fsWord; -1 when none does. */
    private static int wordStart(String fsTitle, String fsWord) {
        int lnFrom = 0;
        while (true) {
            int lnAt = fsTitle.indexOf(fsWord, lnFrom);
            if (lnAt < 0) {
                return -1;
            }
            if (lnAt == 0 || !Character.isLetterOrDigit(fsTitle.charAt(lnAt - 1))) {
                return lnAt;
            }
            lnFrom = lnAt + 1;
        }
    }
}
