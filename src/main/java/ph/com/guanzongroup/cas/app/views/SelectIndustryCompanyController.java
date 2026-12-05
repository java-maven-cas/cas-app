package ph.com.guanzongroup.cas.app.views;

import java.io.IOException;
import java.net.URL;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;
import java.util.ResourceBundle;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.geometry.Bounds;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import ph.com.guanzongroup.appdriver.agent.ShowMessageFX;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import ph.com.guanzongroup.appdriver.base.MiscUtil;
import ph.com.guanzongroup.cas.app.selection.Choice;
import ph.com.guanzongroup.cas.app.selection.IndustryCompanyList;

/**
 * The F12 window: pick the industry and company to work in (integsys'
 * SelectIndustryCompany).
 *
 * <p>
 * Industries and companies are choice buttons (arrow keys and Tab work);
 * every active industry is listed (integsys listed only the user's own), the
 * company list follows the industry picked, and the current industry and
 * company are pre-selected.</p>
 *
 * <p>
 * The window is never taller than 85% of the screen: the industries and
 * companies scroll (companies in two columns), the title and the Cancel /
 * Switch buttons always stay in view. Double-click a company to switch.</p>
 */
public class SelectIndustryCompanyController implements Initializable {

    private static final Logger LOG = Logger.getLogger(SelectIndustryCompanyController.class.getName());
    private static final String FXML = "/ph/com/guanzongroup/cas/app/views/SelectIndustryCompany.fxml";
    private static final String TITLE = "Switch industry / company";

    private final IndustryCompanyList poLists;
    private final String psCurrentIndustry;
    private final String psCurrentCompany;
    private final String psTabTitle;
    private final ToggleGroup poIndustryGroup = new ToggleGroup();
    private final ToggleGroup poCompanyGroup = new ToggleGroup();
    private List<Choice> paIndustries = Collections.emptyList();
    private Choice poIndustry;
    private Choice poCompany;
    private boolean pbConfirmed;

    @FXML
    private StackPane root;
    @FXML
    private Label lblNote, lblNoCompany;
    @FXML
    private FlowPane industryPane;
    @FXML
    private FlowPane companyPane;
    @FXML
    private VBox dialog;
    @FXML
    private ScrollPane spChoices;
    @FXML
    private Button btnOkay, btnClose;

    public SelectIndustryCompanyController(GRiderCAS foApp, String fsIndustry, String fsCompany, String fsTabTitle) {
        poLists = new IndustryCompanyList(foApp);
        psCurrentIndustry = fsIndustry == null ? "" : fsIndustry;
        psCurrentCompany = fsCompany == null ? "" : fsCompany;
        psTabTitle = fsTabTitle;
    }

    /**
     * Shows the window and waits. Returns the controller; check
     * {@link #isConfirmed()}. Null when the window couldn't be loaded.
     * fsTabTitle: the tab that reopens (null: none).
     */
    public static SelectIndustryCompanyController show(Window foOwner, GRiderCAS foApp, String fsIndustry, String fsCompany,
            String fsTabTitle) {
        SelectIndustryCompanyController loControl = new SelectIndustryCompanyController(foApp, fsIndustry, fsCompany, fsTabTitle);
        try {
            FXMLLoader loLoader = new FXMLLoader(SelectIndustryCompanyController.class.getResource(FXML));
            loLoader.setController(loControl);
            Parent loRoot = loLoader.load();

            //never taller than the screen: the choices scroll, the buttons stay in view
            Rectangle2D loScreen = screenOf(foOwner);
            loControl.fitTo(loScreen.getHeight() * 0.85);

            Stage loStage = new Stage();
            Scene loScene = new Scene(loRoot);
            loScene.setFill(Color.TRANSPARENT);
            loScene.setOnKeyPressed(e -> {
                if (e.getCode() == KeyCode.ESCAPE) {
                    loStage.close();
                }
            });
            loStage.setScene(loScene);
            loStage.initStyle(StageStyle.TRANSPARENT);
            loStage.initModality(Modality.APPLICATION_MODAL);
            if (foOwner != null) {
                loStage.initOwner(foOwner);
            }
            //drag the window by its title (the list scrolls, so not by any spot)
            final double[] laOffset = new double[2];
            Node loTitle = loControl.dialog.getChildren().get(0);
            loTitle.setOnMousePressed(e -> {
                laOffset[0] = e.getSceneX();
                laOffset[1] = e.getSceneY();
            });
            loTitle.setOnMouseDragged(e -> {
                loStage.setX(e.getScreenX() - laOffset[0]);
                loStage.setY(e.getScreenY() - laOffset[1]);
            });
            loStage.setOnShown(e -> {
                loStage.setX(loScreen.getMinX() + (loScreen.getWidth() - loStage.getWidth()) / 2);
                loStage.setY(loScreen.getMinY() + (loScreen.getHeight() - loStage.getHeight()) / 2);
                loControl.revealPicked();
            });
            loStage.showAndWait();
            return loControl;
        } catch (IOException ex) {
            LOG.log(Level.SEVERE, "Unable to load the industry and company window.", ex);
            ShowMessageFX.Warning(null, TITLE, "Unable to load the selection window.");
            return null;
        }
    }

    /** The screen of the owner window (else the main screen), its work area. */
    private static Rectangle2D screenOf(Window foOwner) {
        if (foOwner != null) {
            List<Screen> laScreens = Screen.getScreensForRectangle(foOwner.getX(), foOwner.getY(),
                    Math.max(1, foOwner.getWidth()), Math.max(1, foOwner.getHeight()));
            if (!laScreens.isEmpty()) {
                return laScreens.get(0).getVisualBounds();
            }
        }
        return Screen.getPrimary().getVisualBounds();
    }

    /** Caps the window's height: the title and the buttons keep their room, the choices scroll in the rest. */
    void fitTo(double fnMaxHeight) {
        //48: the transparent margin around the dialog; 170: title, note and buttons
        double lnChoices = Math.max(200, fnMaxHeight - 48 - 170);
        spChoices.setMaxHeight(lnChoices);
        dialog.setMaxHeight(fnMaxHeight - 48);
    }

    /** Scrolls the picked company into view. */
    void revealPicked() {
        Node loPicked = poCompanyGroup.getSelectedToggle() instanceof Node ? (Node) poCompanyGroup.getSelectedToggle() : null;
        if (loPicked == null || spChoices.getContent() == null) {
            return;
        }
        double lnContent = spChoices.getContent().getBoundsInLocal().getHeight();
        double lnView = spChoices.getViewportBounds().getHeight();
        if (lnContent <= lnView) {
            return;
        }
        Bounds loBounds = spChoices.getContent().sceneToLocal(loPicked.localToScene(loPicked.getBoundsInLocal()));
        double lnTarget = loBounds.getMinY() - lnView / 2 + loBounds.getHeight() / 2;
        spChoices.setVvalue(Math.max(0, Math.min(1, lnTarget / (lnContent - lnView))));
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        lblNote.setText(psTabTitle == null || psTabTitle.isEmpty()
                ? "The menu, the system monitor and the screens you open next use your choice."
                : "The current tab, " + psTabTitle + ", reopens for your choice. Other tabs stay as they are.");
        lblNoCompany.managedProperty().bind(lblNoCompany.visibleProperty());
        lblNoCompany.setVisible(false);
        btnOkay.setOnAction(e -> confirm());
        btnClose.setOnAction(e -> close());

        try {
            paIndustries = poLists.industries();
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Unable to read the industries.", ex);
            ShowMessageFX.Error(MiscUtil.getException(ex), TITLE, "Unable to read the industries.");
        }
        for (Choice loIndustry : paIndustries) {
            ToggleButton loButton = choice(loIndustry, loIndustry.getId().equals(psCurrentIndustry) ? "Current" : null);
            loButton.setMinSize(170, 56);
            loButton.setPrefSize(170, 56);
            loButton.setMaxSize(170, 56);
            loButton.setToggleGroup(poIndustryGroup);
            loButton.setOnAction(e -> {
                loButton.setSelected(true); //a second click keeps it picked
                industryPicked(loIndustry, poCompany == null ? psCurrentCompany : poCompany.getId());
            });
            industryPane.getChildren().add(loButton);
            if (loIndustry.getId().equals(psCurrentIndustry)) {
                loButton.setSelected(true);
                industryPicked(loIndustry, psCurrentCompany);
            }
        }
    }

    /** A choice button: the name, and a small second line when given ("Current"). */
    private static ToggleButton choice(Choice foChoice, String fsSmall) {
        Label loName = new Label(foChoice.getName());
        loName.getStyleClass().add("choice-name");
        loName.setWrapText(true);
        loName.setMaxWidth(144);
        VBox loText = new VBox(2, loName);
        loText.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        if (fsSmall != null) {
            Label loSmall = new Label(fsSmall);
            loSmall.getStyleClass().add("choice-note");
            loText.getChildren().add(loSmall);
        }
        ToggleButton loButton = new ToggleButton();
        loButton.setGraphic(loText);
        loButton.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        loButton.getStyleClass().setAll("choice");
        loButton.setAccessibleText(foChoice.getName());
        return loButton;
    }

    /** Lists the industry's companies; keeps fsCompany picked when it is one of them (one company: picked). */
    private void industryPicked(Choice foIndustry, String fsCompany) {
        poIndustry = foIndustry;
        poCompany = null;
        companyPane.getChildren().clear();
        List<Choice> laCompanies;
        try {
            laCompanies = poLists.companies(foIndustry);
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Unable to read the companies.", ex);
            laCompanies = Collections.emptyList();
        }
        int lnPick = IndustryCompanyList.indexOf(laCompanies, fsCompany);
        if (lnPick < 0 && laCompanies.size() == 1) {
            lnPick = 0;
        }
        for (int lnCtr = 0; lnCtr < laCompanies.size(); lnCtr++) {
            Choice loCompany = laCompanies.get(lnCtr);
            Label loName = new Label(loCompany.getName());
            loName.getStyleClass().add("choice-name");
            loName.setMaxWidth(316); //long names end with "..." (full name in the tooltip)
            HBox loRow = new HBox(loName);
            loRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            ToggleButton loButton = new ToggleButton();
            loButton.setGraphic(loRow);
            loButton.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            loButton.getStyleClass().setAll("choice");
            //two tiles a row
            loButton.setMinSize(348, 46);
            loButton.setPrefSize(348, 46);
            loButton.setMaxSize(348, 46);
            loButton.setTooltip(new javafx.scene.control.Tooltip(loCompany.getName() + " (" + loCompany.getId() + ")"));
            loRow.prefWidthProperty().bind(loButton.widthProperty().subtract(28));
            loButton.setToggleGroup(poCompanyGroup);
            loButton.setAccessibleText(loCompany.getName());
            loButton.setOnAction(e -> {
                loButton.setSelected(true);
                poCompany = loCompany;
            });
            //double-click: switch at once
            loButton.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2) {
                    loButton.setSelected(true);
                    poCompany = loCompany;
                    confirm();
                }
            });
            companyPane.getChildren().add(loButton);
            if (lnCtr == lnPick) {
                loButton.setSelected(true);
                poCompany = loCompany;
            }
        }
        lblNoCompany.setVisible(laCompanies.isEmpty());
    }

    private void confirm() {
        if (poIndustry == null) {
            ShowMessageFX.Warning(null, TITLE, "Please pick an industry.");
            return;
        }
        if (poCompany == null) {
            ShowMessageFX.Warning(null, TITLE, "Please pick a company.");
            return;
        }
        if (isChanged()) {
            pbConfirmed = true;
        }
        close();
    }

    private void close() {
        ((Stage) root.getScene().getWindow()).close();
    }

    /** True when the user confirmed another industry or company. */
    public boolean isConfirmed() {
        return pbConfirmed;
    }

    public boolean isChanged() {
        return poIndustry != null && poCompany != null
                && (!poIndustry.getId().equals(psCurrentIndustry) || !poCompany.getId().equals(psCurrentCompany));
    }

    public String getSelectedIndustryID() {
        return poIndustry == null ? psCurrentIndustry : poIndustry.getId();
    }

    public String getSelectedCompanyID() {
        return poCompany == null ? psCurrentCompany : poCompany.getId();
    }
}
