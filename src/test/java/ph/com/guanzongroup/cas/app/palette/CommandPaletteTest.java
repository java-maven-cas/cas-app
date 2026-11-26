package ph.com.guanzongroup.cas.app.palette;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/** What the Ctrl+K search lists for the typed text. */
public class CommandPaletteTest {

    private CommandPalette palette;
    private final List<String> opened = new ArrayList<>();

    @Before
    public void setUp() {
        palette = new CommandPalette();
        palette.addScreen("Quotation Entry", "Purchasing › Quotation", () -> opened.add("QE"));
        palette.addScreen("Quotation Approval", "Purchasing › Quotation", () -> opened.add("QA"));
        palette.addScreen("PO Quotation Request Entry", "Purchasing › Quotation Request", () -> opened.add("QRE"));
        palette.addScreen("PO Entry", "Purchasing › Purchase Order", () -> opened.add("PE"));
        palette.addScreen("Stock Request", "Inventory", () -> opened.add("SR"));
        palette.addTransaction("M00126000098", "M00126000098 · Acme", "Quotations to approve", () -> opened.add("T98"));
        palette.addAction("Switch industry / company", "F12", () -> opened.add("F12"));
        palette.addRecent("PO Entry", "", () -> opened.add("RPE"));
    }

    private static List<String> titles(List<PaletteItem> faItems) {
        List<String> laTitles = new ArrayList<>();
        for (PaletteItem loItem : faItems) {
            laTitles.add(loItem.getTitle());
        }
        return laTitles;
    }

    @Test
    public void bestMatchFirst() {
        List<PaletteItem> laItems = palette.search("quot");
        //name starts with it, then a word starts with it
        assertEquals("[Quotation Entry, Quotation Approval, PO Quotation Request Entry]", titles(laItems).toString());
        assertEquals(0, laItems.get(0).getMatchStart());
        assertEquals(4, laItems.get(0).getMatchLength());
        assertEquals(3, laItems.get(2).getMatchStart());
        assertEquals(PaletteItem.Kind.SCREEN, laItems.get(0).getKind());
        assertEquals("Screens", laItems.get(0).getKind().getSection());
        assertEquals("Purchasing › Quotation", laItems.get(0).getNote());
    }

    @Test
    public void everyWordMustAppear() {
        assertEquals("[PO Entry, PO Quotation Request Entry]", titles(palette.search("po entry")).toString()); //shorter name first
        assertEquals("[Quotation Entry]", titles(palette.search("QUOTATION entry")).subList(0, 1).toString());
        assertTrue(palette.search("payroll").isEmpty());
    }

    @Test
    public void menuPathAndNumbersMatchToo() {
        List<PaletteItem> laItems = palette.search("inventory");
        assertEquals("Stock Request", laItems.get(0).getTitle());
        assertEquals(-1, laItems.get(0).getMatchStart()); //matched by its path: nothing bold

        laItems = palette.search("000098");
        assertEquals(1, laItems.size());
        assertEquals(PaletteItem.Kind.TRANSACTION, laItems.get(0).getKind());
        assertEquals("Quotations to approve", laItems.get(0).getNote());
        laItems.get(0).run();
        assertEquals("[T98]", opened.toString());
    }

    @Test
    public void midWordMatchesComeAfterWordStarts() {
        palette.addScreen("Requisition", "Purchasing", () -> { });
        List<String> laTitles = titles(palette.search("req"));
        assertEquals("Requisition", laTitles.get(0));
        assertEquals("[Requisition, Stock Request, PO Quotation Request Entry]", laTitles.toString());
        //"quest" is inside "Request": still found
        assertEquals("[Stock Request, PO Quotation Request Entry]", titles(palette.search("quest")).toString());
    }

    @Test
    public void actionsAreSearchedAndRun() {
        List<PaletteItem> laItems = palette.search("switch");
        assertEquals(PaletteItem.Kind.ACTION, laItems.get(0).getKind());
        assertEquals("F12", laItems.get(0).getNote());
        laItems.get(0).run();
        assertEquals("[F12]", opened.toString());
    }

    @Test
    public void emptySearchListsRecentAndActions() {
        List<PaletteItem> laItems = palette.search("  ");
        assertEquals("[PO Entry, Switch industry / company]", titles(laItems).toString());
        assertEquals(PaletteItem.Kind.RECENT, laItems.get(0).getKind());
        assertEquals(-1, laItems.get(0).getMatchStart());
        assertEquals(laItems.size(), palette.search(null).size());
    }

    @Test
    public void atMostEightScreens() {
        for (int lnCtr = 0; lnCtr < 12; lnCtr++) {
            palette.addScreen("Report " + lnCtr, "Reports", null);
        }
        assertEquals(CommandPalette.MAX_SCREENS, palette.search("report").size());
        new PaletteItem(PaletteItem.Kind.ACTION, null, null, -1, 0, null).run(); //no action: nothing happens
        palette.clear();
        assertTrue(palette.search("").isEmpty());
    }
}
