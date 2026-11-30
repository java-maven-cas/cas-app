package ph.com.guanzongroup.cas.app.views;

import java.net.URL;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import ph.com.guanzongroup.cas.app.monitor.MonitorItem;
import ph.com.guanzongroup.cas.app.monitor.MonitorUrgency;
import ph.com.guanzongroup.cas.app.monitor.SystemMonitor;

/**
 * The home page: greeting and context, "Needs attention now" (past-due and
 * due-soon transactions, when there are any), "Waiting on you" (one card per
 * system monitor with pending transactions). The right side is left to the
 * system monitor, which floats there.
 */
public class HomeController implements Initializable {

    @FXML
    private Label lblGreeting, lblContext, lblMonitorUpdated, lblNoPending;
    @FXML
    private FlowPane cardsPane;
    @FXML
    private VBox attentionBox, attentionRows;
    @FXML
    private HBox attentionSummary;
    @FXML
    private Label lblAttentionNote;
    @FXML
    private Button btnSeeAll;

    /** At most this many urgent rows on the home page; the rest are in the monitor. */
    static final int ATTENTION_ROWS = 5;
    private Consumer<MonitorItem> poOnUrgent = m -> { };
    private Runnable poOnSeeAll = () -> { };

    private Consumer<MonitorItem> poOnCard = m -> { };

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblNoPending.managedProperty().bind(lblNoPending.visibleProperty());
        attentionBox.managedProperty().bind(attentionBox.visibleProperty());
        attentionBox.setVisible(false);
        btnSeeAll.setOnAction(e -> poOnSeeAll.run());
    }

    /** A click on an urgent row (opens the transaction). */
    public void setOnUrgent(Consumer<MonitorItem> foOnUrgent) {
        poOnUrgent = foOnUrgent;
    }

    /** "See all in the system monitor" (opens the drawer). */
    public void setOnSeeAll(Runnable foOnSeeAll) {
        poOnSeeAll = foOnSeeAll;
    }

    /**
     * "Needs attention now": the totals and the most urgent transactions
     * (past due first, oldest first). Hidden when nothing is urgent.
     */
    public void showUrgent(MonitorUrgency.View foView, LocalDate fdToday) {
        attentionBox.setVisible(foView.hasUrgent());
        attentionSummary.getChildren().clear();
        attentionRows.getChildren().clear();
        if (!foView.hasUrgent()) {
            return;
        }
        lblAttentionNote.setText("past due or due within " + foView.getSoonDays() + " days");
        if (!foView.getPastDue().isEmpty()) {
            attentionSummary.getChildren().add(pill(foView.getPastDue().size() + " past due", "chip-past-due"));
        }
        if (!foView.getDueSoon().isEmpty()) {
            attentionSummary.getChildren().add(pill(foView.getDueSoon().size() + " due within "
                    + foView.getSoonDays() + " days", "chip-due-soon"));
        }
        List<MonitorItem> laUrgent = foView.getUrgent();
        DateTimeFormatter loDay = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);
        for (int lnRow = 0; lnRow < Math.min(ATTENTION_ROWS, laUrgent.size()); lnRow++) {
            MonitorItem loItem = laUrgent.get(lnRow);
            boolean lbPastDue = MonitorUrgency.level(loItem, fdToday, foView.getSoonDays()) == MonitorUrgency.Level.PAST_DUE;
            Region loBar = new Region();
            loBar.getStyleClass().addAll("urgency-bar", lbPastDue ? "bar-past-due" : "bar-due-soon");
            Label loTitle = new Label(loItem.getMonitorName() + " · " + loItem.getName());
            loTitle.getStyleClass().add("row-title");
            loTitle.setMinWidth(0);
            Label loNote = new Label((loItem.getDescription().isEmpty() ? "" : loItem.getDescription() + " · ")
                    + "due " + loItem.getDueDate().format(loDay));
            loNote.getStyleClass().add("row-note");
            loNote.setMinWidth(0);
            VBox loText = new VBox(2, loTitle, loNote);
            loText.setMinWidth(0);
            HBox.setHgrow(loText, Priority.ALWAYS);
            Label loWhen = pill(MonitorUrgency.label(loItem, fdToday), lbPastDue ? "chip-past-due" : "chip-due-soon");
            HBox loRow = new HBox(12, loBar, loText, loWhen);
            loRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

            Button loButton = new Button();
            loButton.setGraphic(loRow);
            loButton.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            loButton.getStyleClass().setAll("list-row");
            loButton.setMaxWidth(Double.MAX_VALUE);
            loRow.prefWidthProperty().bind(loButton.widthProperty().subtract(10));
            loButton.setAccessibleText(loTitle.getText() + ", " + loWhen.getText());
            loButton.setOnAction(e -> poOnUrgent.accept(loItem));
            attentionRows.getChildren().add(loButton);
        }
        int lnAll = laUrgent.size();
        btnSeeAll.setText(lnAll > ATTENTION_ROWS ? "See all " + lnAll + " in the system monitor →" : "Open the system monitor →");
    }

    private static Label pill(String fsText, String fsStyle) {
        Label loPill = new Label(fsText);
        loPill.getStyleClass().addAll("urgency-chip", fsStyle);
        return loPill;
    }

    public void setOnCard(Consumer<MonitorItem> foOnCard) {
        poOnCard = foOnCard;
    }

    /** "Good afternoon, Juan" and "General · Guanzon Merchandising · Main Office". */
    public void setHeader(String fsFirstName, String fsContext) {
        lblGreeting.setText(greeting(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
                + (fsFirstName == null || fsFirstName.isEmpty() ? "" : ", " + fsFirstName));
        lblContext.setText(fsContext == null ? "" : fsContext);
    }

    static String greeting(int fnHour) {
        if (fnHour < 12) {
            return "Good morning";
        }
        return fnHour < 18 ? "Good afternoon" : "Good evening";
    }

    public void showMonitor(List<SystemMonitor.Card> faCards) {
        cardsPane.getChildren().clear();
        for (SystemMonitor.Card loCard : faCards) {
            Label loCount = new Label(String.valueOf(loCard.getCount()));
            loCount.getStyleClass().add("card-count");
            Label loTitle = new Label(loCard.getTitle());
            loTitle.getStyleClass().add("card-title");
            loTitle.setMaxWidth(198);
            Label loNote = new Label(loCard.getItem().getDescription());
            loNote.getStyleClass().add("card-note");
            loNote.setMaxWidth(198);
            VBox loBox = new VBox(4, loCount, loTitle, loNote);
            if (loCard.getPastDue() > 0 || loCard.getDueSoon() > 0) {
                //urgent tags under the note
                HBox loTags = new HBox(6);
                if (loCard.getPastDue() > 0) {
                    loTags.getChildren().add(pill(loCard.getPastDue() + " past due", "chip-past-due"));
                }
                if (loCard.getDueSoon() > 0) {
                    loTags.getChildren().add(pill(loCard.getDueSoon() + " due soon", "chip-due-soon"));
                }
                loBox.getChildren().add(loTags);
            }

            Button loButton = new Button();
            loButton.setGraphic(loBox);
            loButton.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            loButton.getStyleClass().setAll("card");
            if (loCard.getPastDue() > 0) {
                loButton.getStyleClass().add("card-urgent");
            }
            //every card the same size (wrapped text made them grow very tall); the full text is in the tooltip
            int lnHeight = loCard.getPastDue() > 0 || loCard.getDueSoon() > 0 ? 140 : 112;
            loButton.setMinSize(230, lnHeight);
            loButton.setPrefSize(230, lnHeight);
            loButton.setMaxSize(230, lnHeight);
            loButton.setTooltip(new javafx.scene.control.Tooltip(loCard.getTitle()
                    + (loCard.getItem().getDescription() == null ? "" : "\n" + loCard.getItem().getDescription())));
            loButton.setAccessibleText(loCard.getCount() + " " + loCard.getTitle());
            loButton.setOnAction(e -> poOnCard.accept(loCard.getItem()));
            cardsPane.getChildren().add(loButton);
        }
        lblNoPending.setVisible(faCards.isEmpty());
        lblMonitorUpdated.setText("Monitor updated " + new SimpleDateFormat("h:mm a").format(new Date()));
    }
}
