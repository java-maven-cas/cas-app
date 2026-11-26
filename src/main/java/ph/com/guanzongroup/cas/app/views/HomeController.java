package ph.com.guanzongroup.cas.app.views;

import java.net.URL;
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
import ph.com.guanzongroup.cas.app.home.RecentScreens;
import ph.com.guanzongroup.cas.app.monitor.MonitorItem;
import ph.com.guanzongroup.cas.app.monitor.SystemMonitor;

/**
 * The home page: greeting and context, "Waiting on you" (one card per
 * system monitor with pending transactions) and the recent screens.
 */
public class HomeController implements Initializable {

    @FXML
    private Label lblGreeting, lblContext, lblMonitorUpdated, lblNoPending, lblNoRecent;
    @FXML
    private FlowPane cardsPane;
    @FXML
    private VBox recentList;

    private Consumer<MonitorItem> poOnCard = m -> { };
    private Consumer<RecentScreens.Recent> poOnRecent = r -> { };

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblNoPending.managedProperty().bind(lblNoPending.visibleProperty());
        lblNoRecent.managedProperty().bind(lblNoRecent.visibleProperty());
    }

    public void setOnCard(Consumer<MonitorItem> foOnCard) {
        poOnCard = foOnCard;
    }

    public void setOnRecent(Consumer<RecentScreens.Recent> foOnRecent) {
        poOnRecent = foOnRecent;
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

            Button loButton = new Button();
            loButton.setGraphic(loBox);
            loButton.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            loButton.getStyleClass().setAll("card");
            //every card the same size (wrapped text made them grow very tall); the full text is in the tooltip
            loButton.setMinSize(230, 112);
            loButton.setPrefSize(230, 112);
            loButton.setMaxSize(230, 112);
            loButton.setTooltip(new javafx.scene.control.Tooltip(loCard.getTitle()
                    + (loCard.getItem().getDescription() == null ? "" : "\n" + loCard.getItem().getDescription())));
            loButton.setAccessibleText(loCard.getCount() + " " + loCard.getTitle());
            loButton.setOnAction(e -> poOnCard.accept(loCard.getItem()));
            cardsPane.getChildren().add(loButton);
        }
        lblNoPending.setVisible(faCards.isEmpty());
        lblMonitorUpdated.setText("Monitor updated " + new SimpleDateFormat("h:mm a").format(new Date()));
    }

    public void showRecent(List<RecentScreens.Recent> faRecent) {
        recentList.getChildren().clear();
        SimpleDateFormat loFormat = new SimpleDateFormat("MMM d, h:mm a");
        for (RecentScreens.Recent loRecent : faRecent) {
            Label loTitle = new Label(loRecent.getTitle());
            loTitle.getStyleClass().add("row-title");
            Region loGap = new Region();
            HBox.setHgrow(loGap, Priority.ALWAYS);
            Label loWhen = new Label(loFormat.format(new Date(loRecent.getOpenedAt())));
            loWhen.getStyleClass().add("row-note");
            HBox loRow = new HBox(12, loTitle, loGap, loWhen);

            Button loButton = new Button();
            loButton.setGraphic(loRow);
            loButton.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            loButton.getStyleClass().setAll("list-row");
            loButton.setMaxWidth(Double.MAX_VALUE);
            loRow.prefWidthProperty().bind(loButton.widthProperty().subtract(10));
            loButton.setAccessibleText(loRecent.getTitle());
            loButton.setOnAction(e -> poOnRecent.accept(loRecent));
            recentList.getChildren().add(loButton);
        }
        lblNoRecent.setVisible(faRecent.isEmpty());
    }
}
