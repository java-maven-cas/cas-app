package ph.com.guanzongroup.cas.app.views;

import de.jensd.fx.glyphs.fontawesome.FontAwesomeIcon;
import de.jensd.fx.glyphs.fontawesome.FontAwesomeIconView;
import java.awt.Desktop;
import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URL;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.guanzon.appdriver.agent.ShowMessageFX;
import org.guanzon.appdriver.agent.menu.MenuManager;
import org.guanzon.appdriver.agent.menu.TreeNode;
import org.guanzon.appdriver.agent.screen.ScreenEntry;
import org.guanzon.appdriver.agent.screen.ScreenInterface;
import org.guanzon.appdriver.agent.screen.ScreenRegistry;
import org.guanzon.appdriver.agent.security.AccessRights;
import org.guanzon.appdriver.base.GRiderCAS;
import org.guanzon.appdriver.base.MiscUtil;
import org.guanzon.appdriver.base.SQLUtil;
import org.guanzon.appdriver.constant.UserRight;
import org.json.simple.JSONObject;
import ph.com.guanzongroup.cas.app.home.RecentScreens;
import ph.com.guanzongroup.cas.app.monitor.MonitorItem;
import ph.com.guanzongroup.cas.app.monitor.SystemMonitor;
import ph.com.guanzongroup.cas.app.palette.CommandPalette;
import ph.com.guanzongroup.cas.app.palette.PaletteItem;
import ph.com.guanzongroup.cas.app.selection.IndustryCompanyList;
import ph.com.guanzongroup.cas.app.utility.FxUtil;

/**
 * The cas-app main window.
 *
 * <p>
 * Layout (css/Theme.css): a top bar (Ctrl+K search box, the industry and
 * company chip, the system monitor bell, the user), an icon rail on the left
 * whose Menu button pops the menu out (as integsys: it closes after picking
 * a screen or clicking outside), the tabs with a fixed Home tab, the system
 * monitor drawer on the right and a status bar.</p>
 *
 * <p>
 * Menu: same tables and rules as integsys (MenuManager), shown only as far
 * as the user may open it ({@link AccessRights}); a menu item opens the
 * screen a module registers for it ({@link ScreenRegistry}). Administrators
 * and department heads also get Administration &gt; User Access.</p>
 *
 * <p>
 * Home: one card per system monitor with pending transactions (the user's
 * monitor) and the screens opened last on this computer.</p>
 *
 * <p>
 * Ctrl+K: search the screens the user may open, the pending transactions
 * and a few commands ({@link CommandPalette}).</p>
 *
 * <p>
 * F12 (users of the main office or the general industry): pick another
 * industry and company; the current tab reopens for them and they become
 * the dashboard's industry and company.</p>
 *
 * <p>
 * System monitor (cas-sysmonitor): refreshed every minute; a transaction
 * opens its menu item and, when the screen has
 * {@code retrieveBySystemMonitor(String)} (the integsys convention), loads
 * it.</p>
 */
public class DashboardController implements Initializable {

    private static final Logger LOG = Logger.getLogger(DashboardController.class.getName());
    private static final String MODULE = "Computerized Accounting System";
    private static final String HOME_FXML = "/ph/com/guanzongroup/cas/app/views/Home.fxml";
    private static final double MENU_WIDTH = 280;
    private static final double MONITOR_WIDTH = 340;
    /** Registry key of cas-security's User Access screen. */
    private static final String USER_ACCESS_KEY = "cas-security.UserAccess";
    private static final String ADMIN_GROUP_ID = "CASAPP-ADM";
    private static final String USER_ACCESS_ID = "CASAPP-UAC";
    /** Method a screen may have to load a transaction picked in the monitor (integsys convention). */
    static final String MONITOR_RETRIEVE = "retrieveBySystemMonitor";

    private GRiderCAS oApp;
    private String psIndustryID = "";
    private String psCompanyID = "";
    private String psVersion = "";
    private Runnable poOnLogout;

    private final Map<String, Runnable> javaCommands = new HashMap<>();
    private final Set<String> allowedMenuIds = new HashSet<>();
    /** Menu items of the loaded menu by menu code (the monitor, Ctrl+K and F12 open them). */
    private final Map<String, TreeNode> menuById = new HashMap<>();
    private final List<TreeNode> menuRoots = new ArrayList<>();
    /** The menu item each tab was opened from (F12 opens it again). */
    private final Map<Tab, TreeNode> tabNodes = new HashMap<>();
    private final CommandPalette poPalette = new CommandPalette();
    private RecentScreens poRecent;
    private SystemMonitor.Result poMonitor;
    private Timeline poMonitorTimer;
    private Timeline poClock;
    private Tab poHomeTab;
    private HomeController poHome;

    @FXML
    private AnchorPane MainAnchor, centerPane;
    @FXML
    private StackPane MainStack, workingSpace, badgeNotification, paletteOverlay;
    @FXML
    private HBox searchBox, btnContext, rightBar;
    @FXML
    private VBox userText;
    @FXML
    private javafx.scene.layout.GridPane top_navbar;
    @FXML
    private VBox aprootleft, anchorLeftSideBarMenu, anchorRightSideBarMenu, paletteDialog;
    @FXML
    private Button btnMinimize, btnClose, btnHome, btnCloseMonitor;
    @FXML
    private ToggleButton btnMenu, btnHelp, btnLogout, btnSysMonitor;
    @FXML
    private Label AppUser, lblUserRole, lblInitials, lblIndustry, lblCompany, lblNotifCount, lblMonitorInfo;
    @FXML
    private Label lblConnection, DateAndTime, lblVersion;
    @FXML
    private TabPane tabpane;
    @FXML
    private TextField txtMenuFilter, txtPalette;
    @FXML
    private TreeView<TreeNode> tvLeftSideBar;
    @FXML
    private TreeView<MonitorItem> tvRightSideBar;
    @FXML
    private ListView<PaletteItem> lvPalette;

    // =====================================================================
    // Set by Main before the FXML is loaded
    // =====================================================================
    public void setGRider(GRiderCAS foValue) {
        oApp = foValue;
    }

    /** Industry of the menu; default: the user's industry. */
    public void setUserIndustry(String fsIndustryId) {
        psIndustryID = fsIndustryId;
    }

    /** Company passed to the screens; default: user.selected.company. */
    public void setUserCompany(String fsCompanyId) {
        psCompanyID = fsCompanyId;
    }

    public void setAppVersion(String fsVersion) {
        psVersion = fsVersion;
    }

    /** What Logout does after every tab has closed (Main shows the login again). */
    public void setOnLogout(Runnable foOnLogout) {
        poOnLogout = foOnLogout;
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        if (isEmpty(psIndustryID)) {
            psIndustryID = isEmpty(oApp.getIndustry()) ? nvl(System.getProperty("user.selected.industry")) : oApp.getIndustry();
        }
        if (isEmpty(psCompanyID)) {
            psCompanyID = nvl(System.getProperty("user.selected.company"));
        }
        poRecent = RecentScreens.forUser(oApp.getUserID());

        initTabPane();
        initHome();
        initMenu();
        initMonitor();
        initPalette();
        initKeys();
        initButtons();

        loadUserInfo();
        loadMenu();
        startClock();
        lblVersion.setText("CAS " + psVersion);
        FxUtil.checkIfFolderExists(new JSONObject(), System.getProperty("sys.default.path.temp") + "/Attachments//");
    }

    private void initButtons() {
        btnClose.setOnAction(e -> exitApplication());
        btnClose.setTooltip(new Tooltip("Exit"));
        btnMinimize.setOnAction(e -> ((Stage) btnMinimize.getScene().getWindow()).setIconified(true));
        btnMinimize.setTooltip(new Tooltip("Minimize"));
        btnMenu.setTooltip(new Tooltip("Menu (Ctrl M)"));
        btnHome.setTooltip(new Tooltip("Home"));
        btnHelp.setTooltip(new Tooltip("Help and shortcuts"));
        btnLogout.setTooltip(new Tooltip("Log out"));
        btnSysMonitor.setTooltip(new Tooltip("System monitor"));
        Tooltip.install(searchBox, new Tooltip("Find a screen or a transaction (Ctrl K)"));
        Tooltip.install(btnContext, new Tooltip("Industry"));
        searchBox.setOnMouseClicked(e -> openPalette());

        //narrow windows: the user's name gives way so the search box stays centered
        //(the chip shows the industry only; the company is in each screen's footer)
        userText.managedProperty().bind(userText.visibleProperty());
        top_navbar.widthProperty().addListener((obs, oldWidth, newWidth) -> {
            userText.setVisible(newWidth.doubleValue() >= 1500);
        });
        //switching industry / company stays on F12 only (a hidden feature): the chip does not open it
        btnCloseMonitor.setOnAction(e -> closeMonitor());

        //a click in the working space closes the menu and the monitor
        workingSpace.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            closeMenu();
            closeMonitor();
        });
    }

    @FXML
    private void showHome(ActionEvent event) {
        closeMenu();
        tabpane.getSelectionModel().select(poHomeTab);
    }

    @FXML
    private void switchHelp(ActionEvent event) {
        btnHelp.setSelected(false);
        ShowMessageFX.Information(null, "Help",
                "Ctrl K\tfind a screen or a transaction\n"
                + "Ctrl M\topen the menu\n"
                + "Ctrl Tab\tnext tab (Ctrl Shift Tab: previous)\n"
                + "Ctrl W\tclose the tab\n"
                + "Esc\tclose the menu, the monitor or the search");
    }

    @FXML
    private void switchLogout(ActionEvent event) {
        btnLogout.setSelected(false);
        if (!ShowMessageFX.YesNo(null, MODULE, "Log out of " + MODULE + "?")) {
            return;
        }
        if (!closeTabs(screenTabs())) {
            return;
        }
        stopTimers();
        if (poOnLogout != null) {
            poOnLogout.run();
        } else {
            Platform.exit();
        }
    }

    /** Closes every tab (each screen may refuse) and ends the program. */
    public boolean exitApplication() {
        if (!closeTabs(screenTabs())) {
            return false;
        }
        stopTimers();
        Platform.exit();
        return true;
    }

    private void stopTimers() {
        if (poMonitorTimer != null) {
            poMonitorTimer.stop();
        }
        if (poClock != null) {
            poClock.stop();
        }
    }

    // =====================================================================
    // Keys
    // =====================================================================
    private void initKeys() {
        MainAnchor.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                //a filter: the screens can't swallow these
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
            }
        });
    }

    private void onKey(KeyEvent e) {
        if (e.getCode() == KeyCode.F12) {
            e.consume();
            switchIndustryCompany();
        } else if (e.isShortcutDown() && e.getCode() == KeyCode.K) {
            e.consume();
            openPalette();
        } else if (e.isShortcutDown() && e.getCode() == KeyCode.M) {
            e.consume();
            toggleMenu();
        } else if (e.isShortcutDown() && e.getCode() == KeyCode.W) {
            e.consume();
            Tab loTab = tabpane.getSelectionModel().getSelectedItem();
            if (loTab != null && loTab != poHomeTab) {
                closeTab(loTab, false);
            }
        } else if (e.isShortcutDown() && e.getCode() == KeyCode.TAB) {
            e.consume();
            int lnCount = tabpane.getTabs().size();
            int lnIndex = tabpane.getSelectionModel().getSelectedIndex();
            tabpane.getSelectionModel().select((lnIndex + (e.isShiftDown() ? lnCount - 1 : 1)) % lnCount);
        } else if (e.getCode() == KeyCode.ESCAPE) {
            //only when something of the shell is open; else the screen gets Esc (Cancel)
            if (paletteOverlay.isVisible()) {
                e.consume();
                closePalette();
            } else if (anchorLeftSideBarMenu.isVisible()) {
                e.consume();
                closeMenu();
            } else if (anchorRightSideBarMenu.isVisible()) {
                e.consume();
                closeMonitor();
            }
        }
    }

    // =====================================================================
    // Pop-out menu (same tables and rules as integsys)
    // =====================================================================
    private void initMenu() {
        anchorLeftSideBarMenu.setVisible(false);
        setTreeViewStyle(tvLeftSideBar);
        tvLeftSideBar.setOnKeyPressed(e -> {
            TreeItem<TreeNode> loItem = tvLeftSideBar.getSelectionModel().getSelectedItem();
            if (e.getCode() == KeyCode.ENTER && loItem != null && loItem.getValue() != null) {
                runMenuItem(loItem);
                e.consume();
            }
        });
        txtMenuFilter.textProperty().addListener((obs, oldText, newText) -> showMenuTree(newText));
        txtMenuFilter.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DOWN || e.getCode() == KeyCode.ENTER) {
                tvLeftSideBar.requestFocus();
                if (tvLeftSideBar.getSelectionModel().isEmpty()) {
                    tvLeftSideBar.getSelectionModel().selectFirst();
                }
                e.consume();
            }
        });
    }

    @FXML
    private void showMenu(ActionEvent event) {
        toggleMenu();
    }

    private void toggleMenu() {
        if (anchorLeftSideBarMenu.isVisible()) {
            closeMenu();
            return;
        }
        closeMonitor();
        if (menuRoots.isEmpty()) {
            loadMenu();
        }
        if (menuRoots.isEmpty()) {
            btnMenu.setSelected(false);
            ShowMessageFX.Warning(null, MODULE, "No menus available");
            return;
        }
        btnMenu.setSelected(true);
        txtMenuFilter.clear();
        slide(anchorLeftSideBarMenu, -MENU_WIDTH, true);
        txtMenuFilter.requestFocus();
    }

    private void closeMenu() {
        btnMenu.setSelected(false);
        if (anchorLeftSideBarMenu.isVisible()) {
            slide(anchorLeftSideBarMenu, -MENU_WIDTH, false);
        }
    }

    /** Slides a side panel in (fbOpen) or out; fnFrom: its hidden offset (negative: left). */
    private static void slide(Node foPanel, double fnFrom, boolean fbOpen) {
        if (fbOpen) {
            foPanel.setTranslateX(fnFrom);
            foPanel.setVisible(true);
        }
        Timeline loSlide = new Timeline(new KeyFrame(Duration.millis(160),
                new KeyValue(foPanel.translateXProperty(), fbOpen ? 0 : fnFrom, Interpolator.EASE_BOTH)));
        if (!fbOpen) {
            loSlide.setOnFinished(e -> foPanel.setVisible(false));
        }
        loSlide.play();
    }

    private void loadMenu() {
        MenuManager loMenu = new MenuManager(oApp, "CAS");
        loMenu.setIndustryCode(psIndustryID);
        loMenu.setCategoryCode(oApp.getCategory());

        menuRoots.clear();
        menuById.clear();
        allowedMenuIds.clear();
        try {
            JSONObject loJSON = loMenu.getMenu();
            if ("success".equals((String) loJSON.get("result"))) {
                menuRoots.addAll(loadMenuFromDatabase(loMenu.getMenuResult()));
            }
            addAdministration(menuRoots);
        } catch (SQLException ex) {
            LOG.log(Level.SEVERE, "Unable to load the menu.", ex);
            ShowMessageFX.Error(MiscUtil.getException(ex), MODULE, "Unable to load the menu.");
        }
        showMenuTree(txtMenuFilter.getText());
    }

    /** The menu tree; with a filter, only the items whose name has it (and their groups, expanded). */
    private void showMenuTree(String fsFilter) {
        String lsFilter = nvl(fsFilter).trim().toLowerCase(Locale.ROOT);
        TreeItem<TreeNode> loRoot = new TreeItem<>(new TreeNode("2500000000", null, "Menu", "Root menu",
                null, null, null, null));
        for (TreeNode loNode : menuRoots) {
            TreeItem<TreeNode> loItem = buildTree(loNode, lsFilter);
            if (loItem != null) {
                loRoot.getChildren().add(loItem);
            }
        }
        tvLeftSideBar.setRoot(loRoot);
        tvLeftSideBar.setShowRoot(false);
    }

    /** Administration &gt; User Access, for system administrators and department heads. */
    private void addAdministration(List<TreeNode> faRoots) {
        if (!AccessRights.of(oApp).canManageAccess() || ScreenRegistry.find(USER_ACCESS_KEY) == null) {
            return;
        }
        TreeNode loGroup = new TreeNode(ADMIN_GROUP_ID, "", "Administration", "Administration",
                "", "", "", "", psIndustryID, "");
        TreeNode loAccess = new TreeNode(USER_ACCESS_ID, ADMIN_GROUP_ID, "User Access", "User Access",
                USER_ACCESS_KEY, "JAVA", "", USER_ACCESS_KEY, psIndustryID, "");
        loAccess.setAction(() -> openForm(loAccess));
        loGroup.addChild(loAccess);
        allowedMenuIds.add(ADMIN_GROUP_ID);
        allowedMenuIds.add(USER_ACCESS_ID);
        menuById.put(ADMIN_GROUP_ID, loGroup);
        menuById.put(USER_ACCESS_ID, loAccess);
        faRoots.add(loGroup);
    }

    /** A command shows when the user may run it (and matches the filter); a group when it has a visible child. */
    private TreeItem<TreeNode> buildTree(TreeNode foNode, String fsFilter) {
        boolean lbCommand = !isEmpty(foNode.getCommandType());

        TreeItem<TreeNode> loItem = new TreeItem<>(foNode);
        boolean lbHasChild = false;
        for (TreeNode loChild : foNode.getChildren()) {
            TreeItem<TreeNode> loChildItem = buildTree(loChild, fsFilter);
            if (loChildItem != null) {
                loItem.getChildren().add(loChildItem);
                lbHasChild = true;
            }
        }
        if (!fsFilter.isEmpty()) {
            loItem.setExpanded(true);
        }

        if (lbCommand && allowedMenuIds.contains(foNode.getId())
                && (fsFilter.isEmpty() || nvl(foNode.getName()).toLowerCase(Locale.ROOT).contains(fsFilter))) {
            return loItem;
        }
        if (!lbCommand && lbHasChild) {
            return loItem;
        }
        return null;
    }

    private List<TreeNode> loadMenuFromDatabase(ResultSet foMenu) throws SQLException {
        Map<String, TreeNode> loById = new HashMap<>();
        List<TreeNode> laRoots = new ArrayList<>();
        AccessRights loRights = AccessRights.of(oApp);

        while (foMenu.next()) {
            String lsId = foMenu.getString("sMenuCDxx");
            String lsParent = nvl(foMenu.getString("sMenuGrpx"));
            String lsCommand = nvl(foMenu.getString("sCommandx"));
            String lsCommandType = nvl(foMenu.getString("sCmdTypex"));

            TreeNode loNode = new TreeNode(lsId, lsParent,
                    foMenu.getString("sMenuName"), foMenu.getString("sMenuDesc"),
                    lsCommand, lsCommandType,
                    foMenu.getString("sFormName"), foMenu.getString("sObjectNm"),
                    foMenu.getString("sIndstCdx"), foMenu.getString("sCategrCd"));

            if (!lsCommand.isEmpty() && !lsCommandType.isEmpty()) {
                loNode.setAction(createAction(loNode));
            }

            loById.put(lsId, loNode);
            menuById.put(lsId, loNode);
            int lnUserRight = foMenu.getInt("nUserRght");
            Integer loUserRight = foMenu.wasNull() ? null : lnUserRight;
            //groups show when they have a visible item; items need the user's access
            if (lsCommandType.isEmpty() || loRights.canOpenMenu(lsId, loUserRight)) {
                allowedMenuIds.add(lsId);
            }

            if (lsParent.isEmpty()) {
                laRoots.add(loNode);
            } else {
                TreeNode loParent = loById.get(lsParent);
                if (loParent != null) {
                    loParent.addChild(loNode);
                }
            }
        }
        return laRoots;
    }

    /** "Purchasing › Quotation" for an item: the names of its groups. */
    private String menuPath(TreeNode foNode) {
        List<String> laNames = new ArrayList<>();
        TreeNode loParent = menuById.get(nvl(foNode.getParentId()));
        int lnGuard = 0;
        while (loParent != null && lnGuard++ < 10) {
            laNames.add(0, nvl(loParent.getName()));
            loParent = menuById.get(nvl(loParent.getParentId()));
        }
        return String.join(" › ", laNames);
    }

    private Runnable createAction(TreeNode foNode) {
        switch (foNode.getCommandType()) {
            case "JAVA":
                return () -> {
                    if (foNode.getFxmlPath() != null || ScreenRegistry.find(foNode) != null) {
                        openForm(foNode);
                    } else {
                        runJavaCommand(foNode.getCommand());
                    }
                };
            case "SQL":
                return () -> LOG.log(Level.INFO, "SQL menu commands are not run: {0}", foNode.getCommand());
            case "EXEC":
                return () -> runExternalCommand(foNode.getCommand());
            case "URL":
                return () -> openUrl(foNode.getCommand());
            default:
                return () -> LOG.log(Level.WARNING, "Unknown menu command type: {0}", foNode.getCommandType());
        }
    }

    private void runMenuItem(TreeItem<TreeNode> foItem) {
        TreeNode loNode = foItem.getValue();
        if (isEmpty(loNode.getCommandType())) {
            if (!foItem.isLeaf()) {
                foItem.setExpanded(!foItem.isExpanded());
            }
        } else if (loNode.getAction() != null) {
            loNode.getAction().run();
        }
    }

    /** Runs a command registered with registerJavaCommand, or a no-argument method of this class. */
    private void runJavaCommand(String fsCommand) {
        Runnable loAction = javaCommands.get(fsCommand);
        if (loAction != null) {
            loAction.run();
            return;
        }
        try {
            Method loMethod = getClass().getDeclaredMethod(fsCommand);
            loMethod.setAccessible(true);
            loMethod.invoke(this);
        } catch (NoSuchMethodException | NullPointerException ex) {
            ShowMessageFX.Warning(null, MODULE, "Unknown command: " + fsCommand);
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Command failed: " + fsCommand, ex);
        }
    }

    public void registerJavaCommand(String fsName, Runnable foAction) {
        javaCommands.put(fsName, foAction);
    }

    private void runExternalCommand(String fsCommand) {
        try {
            Runtime.getRuntime().exec(fsCommand);
        } catch (IOException ex) {
            LOG.log(Level.SEVERE, "Unable to run " + fsCommand, ex);
            ShowMessageFX.Error(ex.getMessage(), MODULE, "Unable to run the command.");
        }
    }

    private void openUrl(String fsUrl) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().browse(URI.create(fsUrl));
            }
        } catch (IOException | IllegalArgumentException ex) {
            LOG.log(Level.SEVERE, "Unable to open " + fsUrl, ex);
        }
    }

    private void setTreeViewStyle(TreeView<TreeNode> foTree) {
        foTree.setCellFactory(tv -> new TreeCell<TreeNode>() {
            @Override
            protected void updateItem(TreeNode item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().remove("menu-group");
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setTooltip(null);
                    setOnMouseClicked(null);
                    return;
                }
                setText(item.getName());
                setGraphic(null);
                if (DashboardController.isEmpty(item.getCommandType())) {
                    getStyleClass().add("menu-group");
                }
                setTooltip(DashboardController.isEmpty(item.getDescription()) ? null : new Tooltip(item.getDescription()));
                setOnMouseClicked(event -> {
                    if (event.getClickCount() == 1 && getTreeItem() != null) {
                        runMenuItem(getTreeItem());
                        event.consume();
                    }
                });
            }
        });
    }

    // =====================================================================
    // Opening a screen
    // =====================================================================
    /**
     * Selects the item's tab, or opens the module screen registered for it in
     * a new tab. Returns the tab; null when nothing opened.
     */
    private Tab openForm(TreeNode foNode) {
        Tab loTab = findTab(foNode.getDescription());
        if (loTab == null) {
            ScreenEntry loEntry = ScreenRegistry.find(foNode);
            if (loEntry == null) {
                ShowMessageFX.Information(null, MODULE, "\"" + foNode.getDescription()
                        + "\" is not available in cas-app yet.\n\nNo module registers "
                        + nvl(foNode.getControllerClass()) + " (menu " + foNode.getId() + ").");
                return null;
            }
            loTab = openScreen(foNode, loEntry);
            if (loTab == null) {
                return null;
            }
        }
        tabpane.getSelectionModel().select(loTab);
        anchorLeftSideBarMenu.setVisible(false); //as integsys: the menu goes away at once
        btnMenu.setSelected(false);
        poRecent.record(foNode.getId(), foNode.getDescription());
        return loTab;
    }

    private Tab openScreen(TreeNode foNode, ScreenEntry foEntry) {
        try {
            ScreenInterface loScreen = foEntry.newController();
            loScreen.setGRider(oApp);
            loScreen.setIndustryID(foNode.getIndustry());
            loScreen.setCompanyID(psCompanyID);
            loScreen.setCategoryID(foNode.getCategory());

            Tab loTab = new Tab(foNode.getDescription());
            loTab.setUserData(loScreen);
            tabNodes.put(loTab, foNode);
            loScreen.setOnClose(() -> closeTab(loTab, false));

            FXMLLoader loLoader = new FXMLLoader(foEntry.getControllerClass().getResource(foEntry.getFxml()));
            loLoader.setController(loScreen);
            Parent loContent = loLoader.load();

            loTab.setContent(ScreenFit.wrap(loContent)); //scaled / scrolled to fit any resolution
            loTab.setContextMenu(createContextMenu(loTab));
            loTab.setOnCloseRequest(e -> {
                e.consume(); //closeTab removes it when allowed
                closeTab(loTab, true);
            });

            tabpane.getTabs().add(loTab);
            return loTab;
        } catch (Exception ex) {
            LOG.log(Level.SEVERE, "Unable to open " + foEntry, ex);
            ShowMessageFX.Error(MiscUtil.getException(ex), MODULE,
                    "Unable to open " + foNode.getDescription() + " (" + ScreenRegistry.getModule(foEntry) + ").");
            return null;
        }
    }

    private Tab findTab(String fsTitle) {
        for (Tab loTab : tabpane.getTabs()) {
            if (loTab != poHomeTab && loTab.getText().equals(fsTitle)) {
                return loTab;
            }
        }
        return null;
    }

    // =====================================================================
    // Tabs and the Home tab
    // =====================================================================
    private void initTabPane() {
        tabpane.setTabClosingPolicy(TabPane.TabClosingPolicy.SELECTED_TAB);

        //drag a tab header to move it
        tabpane.setOnDragDetected(e -> {
            Tab loTab = tabpane.getSelectionModel().getSelectedItem();
            if (loTab == null || loTab == poHomeTab) {
                return;
            }
            Dragboard loBoard = tabpane.startDragAndDrop(TransferMode.MOVE);
            ClipboardContent loContent = new ClipboardContent();
            loContent.putString(loTab.getText());
            loBoard.setContent(loContent);
            e.consume();
        });
        tabpane.setOnDragOver(e -> {
            if (e.getDragboard().hasString()) {
                e.acceptTransferModes(TransferMode.MOVE);
                e.consume();
            }
        });
        tabpane.setOnDragDropped(e -> {
            boolean lbMoved = false;
            Dragboard loBoard = e.getDragboard();
            Node loHeader = tabpane.lookup(".tab-header-area");
            if (loBoard.hasString() && loHeader != null && e.getY() < loHeader.getBoundsInParent().getHeight()) {
                Tab loTab = findTab(loBoard.getString());
                int lnFrom = tabpane.getTabs().indexOf(loTab);
                int lnTo = Math.max(1, Math.min((int) (e.getX() / 180), tabpane.getTabs().size() - 1));
                if (loTab != null && lnFrom != lnTo) {
                    tabpane.getTabs().remove(lnFrom);
                    tabpane.getTabs().add(lnTo, loTab);
                    tabpane.getSelectionModel().select(loTab);
                    lbMoved = true;
                }
            }
            e.setDropCompleted(lbMoved);
            e.consume();
        });
    }

    private void initHome() {
        try {
            FXMLLoader loLoader = new FXMLLoader(getClass().getResource(HOME_FXML));
            poHome = new HomeController();
            loLoader.setController(poHome);
            Parent loContent = loLoader.load();
            poHome.setOnCard(this::openMonitorAt);
            poHome.setOnRecent(r -> openMenuItem(r.getMenuId(), r.getTitle()));
            poHomeTab = new Tab("Home", loContent);
        } catch (IOException ex) {
            LOG.log(Level.WARNING, "Unable to load the home page.", ex);
            poHomeTab = new Tab("Home", new Label("Home"));
        }
        poHomeTab.setClosable(false);
        FontAwesomeIconView loIcon = new FontAwesomeIconView(FontAwesomeIcon.HOME);
        loIcon.setGlyphSize(13);
        loIcon.setFill(javafx.scene.paint.Color.web("#5B6370"));
        poHomeTab.setGraphic(loIcon);
        tabpane.getTabs().add(0, poHomeTab);
        poHomeTab.setOnSelectionChanged(e -> {
            if (poHomeTab.isSelected() && poHome != null) {
                poHome.showRecent(poRecent.list());
            }
        });
        tabpane.getSelectionModel().select(poHomeTab);
    }

    /** Opens a menu item by its code (recent screens, Ctrl+K). */
    private void openMenuItem(String fsMenuId, String fsTitle) {
        if (menuById.isEmpty()) {
            loadMenu();
        }
        TreeNode loNode = menuById.get(fsMenuId);
        if (loNode == null || !allowedMenuIds.contains(fsMenuId) || loNode.getAction() == null) {
            ShowMessageFX.Information(null, MODULE, "\"" + fsTitle + "\" is not in your menu for "
                    + getIndustryName(psIndustryID) + ".");
            return;
        }
        loNode.getAction().run();
    }

    private ContextMenu createContextMenu(Tab foTab) {
        MenuItem loClose = new MenuItem("Close Tab");
        MenuItem loCloseOthers = new MenuItem("Close Other Tabs");
        MenuItem loCloseAll = new MenuItem("Close All Tabs");

        loClose.setOnAction(e -> closeTab(foTab, true));
        loCloseOthers.setOnAction(e -> {
            if (ShowMessageFX.YesNo(null, "Close Other Tabs", "Are you sure, do you want to close the other tabs?")) {
                List<Tab> laOthers = screenTabs();
                laOthers.remove(foTab);
                closeTabs(laOthers);
                tabpane.getSelectionModel().select(foTab);
            }
        });
        loCloseAll.setOnAction(e -> {
            if (ShowMessageFX.YesNo(null, "Close All Tabs", "Are you sure, do you want to close all tabs?")) {
                closeTabs(screenTabs());
            }
        });
        loCloseOthers.visibleProperty().bind(Bindings.size(tabpane.getTabs()).greaterThan(2));

        return new ContextMenu(loClose, loCloseOthers, loCloseAll);
    }

    /** Every tab but Home. */
    private List<Tab> screenTabs() {
        List<Tab> laTabs = new ArrayList<>(tabpane.getTabs());
        laTabs.remove(poHomeTab);
        return laTabs;
    }

    /**
     * Closes one tab. A screen with unsaved changes
     * ({@link ScreenInterface#hasUnsavedChanges()}) always asks first; any
     * other asks only when fbAsk (the tab's X or "Close Tab"). Returns false
     * when it stays open.
     */
    private boolean closeTab(Tab foTab, boolean fbAsk) {
        if (foTab == poHomeTab || !tabpane.getTabs().contains(foTab)) {
            return true;
        }
        if (hasUnsavedChanges(foTab)) {
            tabpane.getSelectionModel().select(foTab); //show the screen being asked about
            if (!ShowMessageFX.YesNo(null, "Close Tab", foTab.getText()
                    + " has unsaved changes.\nClose it anyway? The changes will be lost.")) {
                return false;
            }
        } else if (fbAsk && !ShowMessageFX.YesNo(null, "Close Tab", "Close " + foTab.getText() + "?")) {
            return false;
        }
        tabpane.getTabs().remove(foTab);
        tabNodes.remove(foTab);
        return true;
    }

    /** Closes the tabs one by one; stops at the first screen that refuses. */
    private boolean closeTabs(List<Tab> faTabs) {
        for (Tab loTab : faTabs) {
            if (!closeTab(loTab, false)) {
                return false;
            }
        }
        return true;
    }

    private boolean hasUnsavedChanges(Tab foTab) {
        Object loScreen = foTab.getUserData();
        if (!(loScreen instanceof ScreenInterface)) {
            return false;
        }
        try {
            return ((ScreenInterface) loScreen).hasUnsavedChanges();
        } catch (RuntimeException ex) {
            LOG.log(Level.WARNING, "hasUnsavedChanges failed for " + foTab.getText(), ex);
            return false;
        }
    }

    // =====================================================================
    // Ctrl+K
    // =====================================================================
    private void initPalette() {
        paletteOverlay.setVisible(false);
        //a click on the dimmed area closes it
        paletteOverlay.setOnMousePressed(e -> {
            if (e.getTarget() == paletteOverlay) {
                closePalette();
            }
        });
        txtPalette.textProperty().addListener((obs, oldText, newText) -> showPaletteResults(newText));
        txtPalette.setOnKeyPressed(e -> {
            int lnIndex = lvPalette.getSelectionModel().getSelectedIndex();
            int lnCount = lvPalette.getItems().size();
            if (e.getCode() == KeyCode.DOWN && lnCount > 0) {
                lvPalette.getSelectionModel().select(Math.min(lnIndex + 1, lnCount - 1));
                lvPalette.scrollTo(lvPalette.getSelectionModel().getSelectedIndex());
                e.consume();
            } else if (e.getCode() == KeyCode.UP && lnCount > 0) {
                lvPalette.getSelectionModel().select(Math.max(lnIndex - 1, 0));
                lvPalette.scrollTo(lvPalette.getSelectionModel().getSelectedIndex());
                e.consume();
            } else if (e.getCode() == KeyCode.ENTER) {
                runPaletteItem(lvPalette.getSelectionModel().getSelectedItem());
                e.consume();
            }
        });
        lvPalette.setOnMouseClicked(e -> {
            if (e.getClickCount() == 1) {
                runPaletteItem(lvPalette.getSelectionModel().getSelectedItem());
            }
        });
        lvPalette.setCellFactory(lv -> new ListCell<PaletteItem>() {
            @Override
            protected void updateItem(PaletteItem item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                setGraphic(paletteRow(item, getIndex()));
            }
        });
    }

    /** One result: a section heading before the first of its kind, the title (typed text bold), the note. */
    private Node paletteRow(PaletteItem foItem, int fnIndex) {
        TextFlow loTitle = new TextFlow();
        String lsTitle = foItem.getTitle();
        if (foItem.getMatchStart() >= 0 && foItem.getMatchStart() + foItem.getMatchLength() <= lsTitle.length()) {
            int lnStart = foItem.getMatchStart();
            int lnEnd = lnStart + foItem.getMatchLength();
            loTitle.getChildren().addAll(text(lsTitle.substring(0, lnStart), "palette-text"),
                    text(lsTitle.substring(lnStart, lnEnd), "palette-match"),
                    text(lsTitle.substring(lnEnd), "palette-text"));
        } else {
            loTitle.getChildren().add(text(lsTitle, "palette-text"));
        }
        Region loGap = new Region();
        HBox.setHgrow(loGap, Priority.ALWAYS);
        Label loNote = new Label(foItem.getNote());
        loNote.getStyleClass().add("palette-note");
        HBox loRow = new HBox(12, loTitle, loGap, loNote);
        loRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        boolean lbFirstOfKind = fnIndex == 0
                || lvPalette.getItems().get(fnIndex - 1).getKind() != foItem.getKind();
        if (!lbFirstOfKind) {
            return loRow;
        }
        Label loSection = new Label(foItem.getKind().getSection().toUpperCase(Locale.ROOT));
        loSection.getStyleClass().add("palette-section");
        return new VBox(4, loSection, loRow);
    }

    private static Text text(String fsText, String fsStyle) {
        Text loText = new Text(fsText);
        loText.getStyleClass().add(fsStyle);
        return loText;
    }

    private void openPalette() {
        closeMenu();
        closeMonitor();
        fillPalette();
        txtPalette.clear();
        showPaletteResults("");
        paletteOverlay.setVisible(true);
        txtPalette.requestFocus();
    }

    private void closePalette() {
        paletteOverlay.setVisible(false);
        Tab loTab = tabpane.getSelectionModel().getSelectedItem();
        if (loTab != null && loTab.getContent() != null) {
            loTab.getContent().requestFocus();
        }
    }

    private void showPaletteResults(String fsText) {
        lvPalette.getItems().setAll(poPalette.search(fsText));
        if (!lvPalette.getItems().isEmpty()) {
            lvPalette.getSelectionModel().select(0);
            lvPalette.scrollTo(0);
        }
    }

    private void runPaletteItem(PaletteItem foItem) {
        if (foItem == null) {
            return;
        }
        closePalette();
        foItem.run();
    }

    /** What Ctrl+K searches: the screens the user may open, the pending transactions, the commands. */
    private void fillPalette() {
        if (menuById.isEmpty()) {
            loadMenu();
        }
        poPalette.clear();
        for (TreeNode loNode : menuById.values()) {
            if (!isEmpty(loNode.getCommandType()) && allowedMenuIds.contains(loNode.getId()) && loNode.getAction() != null) {
                poPalette.addScreen(nvl(loNode.getName()), menuPath(loNode), loNode.getAction());
            }
        }
        if (poMonitor != null) {
            addTransactions(poMonitor.getItems(), "");
        }
        for (RecentScreens.Recent loRecent : poRecent.list()) {
            poPalette.addRecent(loRecent.getTitle(), "", () -> openMenuItem(loRecent.getMenuId(), loRecent.getTitle()));
        }
        poPalette.addAction("Open the menu", "Ctrl M", this::toggleMenu);
        poPalette.addAction("Show the system monitor", "", () -> {
            if (!anchorRightSideBarMenu.isVisible()) {
                switchSysMonitor(null);
            }
        });
        poPalette.addAction("Go to Home", "", () -> tabpane.getSelectionModel().select(poHomeTab));
        poPalette.addAction("Log out", "", () -> switchLogout(null));
    }

    private void addTransactions(List<MonitorItem> faItems, String fsMonitor) {
        for (MonitorItem loItem : faItems) {
            if (loItem.isTransaction()) {
                if (loItem.canOpen()) {
                    poPalette.addTransaction(loItem.getId(), loItem.getName(), fsMonitor, () -> openMonitorItem(loItem));
                }
            } else {
                addTransactions(loItem.getChildren(), loItem.getName().replaceFirst("\\s*\\(\\d+\\)$", ""));
            }
        }
    }

    // =====================================================================
    // F12: another industry and company (integsys' SelectIndustryCompany)
    // =====================================================================
    /**
     * Asks for the industry and company; the current tab is closed (a screen
     * with unsaved changes asks first) and opened again for them.
     */
    private void switchIndustryCompany() {
        closeMenu();
        if (!IndustryCompanyList.canSwitch(oApp.getIndustry())) {
            //a hidden feature: F12 does nothing for users who may not switch (no message that it exists)
            return;
        }
        Tab loTab = tabpane.getSelectionModel().getSelectedItem();
        TreeNode loNode = loTab == null || loTab == poHomeTab ? null : tabNodes.get(loTab);

        SelectIndustryCompanyController loPick = SelectIndustryCompanyController.show(
                MainAnchor.getScene() == null ? null : MainAnchor.getScene().getWindow(), oApp, psIndustryID, psCompanyID,
                loNode == null ? null : loNode.getDescription());
        if (loPick == null || !loPick.isConfirmed()) {
            return;
        }
        if (loNode != null && !closeTab(loTab, false)) {
            return; //kept: unsaved changes
        }

        psIndustryID = loPick.getSelectedIndustryID();
        psCompanyID = loPick.getSelectedCompanyID();
        System.setProperty("user.selected.industry", psIndustryID);
        System.setProperty("user.selected.company", psCompanyID);
        loadUserInfo();
        loadMenu(); //the new industry's menu items
        refreshMonitor();

        if (loNode != null) {
            TreeNode loNew = menuById.get(loNode.getId());
            if (loNew == null || !allowedMenuIds.contains(loNew.getId())) {
                ShowMessageFX.Information(null, MODULE, "\"" + loNode.getDescription() + "\" is not available for "
                        + getIndustryName(psIndustryID) + ".");
                return;
            }
            openForm(loNew);
        }
    }

    // =====================================================================
    // System monitor (bell, drawer, home cards)
    // =====================================================================
    private void initMonitor() {
        anchorRightSideBarMenu.setVisible(false);
        badgeNotification.setVisible(false);
        setMonitorTreeStyle(tvRightSideBar);
        tvRightSideBar.setShowRoot(false);
        tvRightSideBar.setOnKeyPressed(e -> {
            TreeItem<MonitorItem> loItem = tvRightSideBar.getSelectionModel().getSelectedItem();
            if (e.getCode() == KeyCode.ENTER && loItem != null) {
                runMonitorItem(loItem);
                e.consume();
            }
        });

        //count once the window shows, then every minute (on the screen thread:
        //the monitors share the program's connection with the open screens)
        Platform.runLater(this::refreshMonitor);
        poMonitorTimer = new Timeline(new KeyFrame(Duration.minutes(1), e -> refreshMonitor()));
        poMonitorTimer.setCycleCount(Animation.INDEFINITE);
        poMonitorTimer.play();
    }

    @FXML
    private void switchSysMonitor(ActionEvent event) {
        if (anchorRightSideBarMenu.isVisible()) {
            closeMonitor();
            return;
        }
        closeMenu();
        refreshMonitor();
        btnSysMonitor.setSelected(true);
        slide(anchorRightSideBarMenu, MONITOR_WIDTH, true);
        tvRightSideBar.requestFocus();
    }

    private void closeMonitor() {
        btnSysMonitor.setSelected(false);
        if (anchorRightSideBarMenu.isVisible()) {
            slide(anchorRightSideBarMenu, MONITOR_WIDTH, false);
        }
    }

    /** Opens the drawer at one monitor (a home card). */
    private void openMonitorAt(MonitorItem foItem) {
        if (!anchorRightSideBarMenu.isVisible()) {
            switchSysMonitor(null);
        }
        TreeItem<MonitorItem> loFound = findMonitorItem(tvRightSideBar.getRoot(), foItem.getId());
        if (loFound != null) {
            TreeItem<MonitorItem> loParent = loFound;
            while (loParent != null) {
                loParent.setExpanded(true);
                loParent = loParent.getParent();
            }
            tvRightSideBar.getSelectionModel().select(loFound);
            tvRightSideBar.scrollTo(tvRightSideBar.getRow(loFound));
        }
    }

    private static TreeItem<MonitorItem> findMonitorItem(TreeItem<MonitorItem> foItem, String fsId) {
        if (foItem == null) {
            return null;
        }
        if (foItem.getValue() != null && !foItem.getValue().isTransaction() && foItem.getValue().getId().equals(fsId)
                && !fsId.isEmpty()) {
            return foItem;
        }
        for (TreeItem<MonitorItem> loChild : foItem.getChildren()) {
            TreeItem<MonitorItem> loFound = findMonitorItem(loChild, fsId);
            if (loFound != null) {
                return loFound;
            }
        }
        return null;
    }

    /** Reads the monitors: the badge, the drawer and the home cards. */
    private void refreshMonitor() {
        poMonitor = new SystemMonitor(oApp).load(psIndustryID, oApp.getCategory(), psCompanyID);
        int lnCount = poMonitor.getCount();
        lblNotifCount.setText(lnCount > 99 ? "99+" : String.valueOf(lnCount));
        badgeNotification.setVisible(lnCount > 0);
        lblMonitorInfo.setText(lnCount + " pending · updated " + new SimpleDateFormat("h:mm a").format(new Date()));

        TreeItem<MonitorItem> loRoot = new TreeItem<>(MonitorItem.note("System Monitor"));
        for (MonitorItem loItem : poMonitor.getItems()) {
            loRoot.getChildren().add(monitorTree(loItem));
        }
        if (loRoot.getChildren().isEmpty()) {
            loRoot.getChildren().add(new TreeItem<>(MonitorItem.note("Nothing pending.")));
        }
        tvRightSideBar.setRoot(loRoot);

        if (poHome != null) {
            poHome.showMonitor(SystemMonitor.cards(poMonitor.getItems()));
        }
    }

    private static TreeItem<MonitorItem> monitorTree(MonitorItem foItem) {
        TreeItem<MonitorItem> loNode = new TreeItem<>(foItem);
        for (MonitorItem loChild : foItem.getChildren()) {
            loNode.getChildren().add(monitorTree(loChild));
        }
        return loNode;
    }

    private void runMonitorItem(TreeItem<MonitorItem> foItem) {
        MonitorItem loItem = foItem.getValue();
        if (loItem == null) {
            return;
        }
        if (!loItem.isTransaction()) {
            if (!foItem.isLeaf()) {
                foItem.setExpanded(!foItem.isExpanded());
            }
            return;
        }
        if (loItem.canOpen()) {
            openMonitorItem(loItem);
        }
    }

    /**
     * Opens the transaction's screen and asks it to load the transaction: the
     * screen that claims the monitor (ScreenEntry.withMonitors, e.g. PO History
     * for "Undelivered Purchase Order"), else the monitor's own menu item.
     */
    private void openMonitorItem(MonitorItem foItem) {
        if (menuById.isEmpty()) {
            loadMenu();
        }
        TreeNode loNode = null;
        ScreenEntry loClaimed = ScreenRegistry.findByMonitor(foItem.getMonitorCode(), foItem.getMonitorName());
        if (loClaimed != null) {
            loNode = menuNodeOf(loClaimed);
        }
        if (loNode == null) {
            loNode = menuById.get(foItem.getMenuCode());
        }
        if (loNode == null || !allowedMenuIds.contains(loNode.getId())) {
            ShowMessageFX.Information(null, MODULE, "You have no access to the screen of " + foItem.getName() + ".");
            return;
        }
        Tab loTab = openForm(loNode);
        if (loTab == null) {
            return;
        }
        closeMonitor();
        if (!retrieveInScreen(loTab.getUserData(), foItem.getId())) {
            ShowMessageFX.Information(null, loNode.getDescription(),
                    "Look for transaction " + foItem.getId() + " in this screen.");
        }
    }

    /** The menu item (one the user may open, if any) whose screen is this one; null when not in the menu. */
    private TreeNode menuNodeOf(ScreenEntry foEntry) {
        TreeNode loFound = null;
        for (TreeNode loNode : menuById.values()) {
            if (ScreenRegistry.find(loNode) == foEntry) {
                if (allowedMenuIds.contains(loNode.getId())) {
                    return loNode;
                }
                if (loFound == null) {
                    loFound = loNode;
                }
            }
        }
        return loFound;
    }

    /**
     * Calls the screen's retrieveBySystemMonitor(transactionNo), when it has
     * one. Returns false when it hasn't (or it failed).
     */
    static boolean retrieveInScreen(Object foScreen, String fsTransNo) {
        if (foScreen == null) {
            return false;
        }
        try {
            Method loMethod = foScreen.getClass().getMethod(MONITOR_RETRIEVE, String.class);
            loMethod.invoke(foScreen, fsTransNo);
            return true;
        } catch (NoSuchMethodException ex) {
            return false;
        } catch (Exception ex) {
            LOG.log(Level.WARNING, "Unable to load " + fsTransNo + " from the system monitor.", ex);
            return false;
        }
    }

    private void setMonitorTreeStyle(TreeView<MonitorItem> foTree) {
        foTree.setCellFactory(tv -> new TreeCell<MonitorItem>() {
            @Override
            protected void updateItem(MonitorItem item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("monitor-group", "monitor-transaction");
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setTooltip(null);
                    setOnMouseClicked(null);
                    return;
                }
                setText(item.getName());
                setGraphic(null);
                setTooltip(DashboardController.isEmpty(item.getDescription()) ? null : new Tooltip(item.getDescription()));
                getStyleClass().add(item.isTransaction() ? "monitor-transaction" : "monitor-group");
                setOnMouseClicked(event -> {
                    if (event.getClickCount() == 1 && getTreeItem() != null) {
                        runMonitorItem(getTreeItem());
                        event.consume();
                    }
                });
            }
        });
    }

    // =====================================================================
    // Top bar, status bar
    // =====================================================================
    private void loadUserInfo() {
        String lsName = nvl(oApp.getLogName());
        AppUser.setText(displayName(lsName));
        lblInitials.setText(initials(lsName));
        lblUserRole.setText(levelName(oApp.getUserLevel()));
        lblInitials.setTooltip(new Tooltip(displayName(lsName) + "\n" + levelName(oApp.getUserLevel())));

        String lsIndustry = getIndustryName(psIndustryID);
        String lsCompany = getCompanyName(psCompanyID);
        lblIndustry.setText(lsIndustry.isEmpty() ? psIndustryID : lsIndustry);
        lblCompany.setText(lsCompany.isEmpty() ? "" : "· " + lsCompany);

        String lsBranch = nvl(oApp.getBranchName());
        lblConnection.setText("Connected · " + (lsBranch.isEmpty() ? "" : lsBranch + " ") + "(" + nvl(oApp.getBranchCode()) + ")");

        if (poHome != null) {
            List<String> laContext = new ArrayList<>();
            for (String lsPart : new String[]{lblIndustry.getText(), lsCompany, lsBranch}) {
                if (!isEmpty(lsPart)) {
                    laContext.add(lsPart);
                }
            }
            poHome.setHeader(firstName(lsName), String.join(" · ", laContext));
            poHome.showRecent(poRecent.list());
        }
    }

    /** "DE CELIS, TEEJEI F." gives "Teejei De Celis"; other names are only re-cased. */
    static String displayName(String fsLogName) {
        String lsName = nvl(fsLogName).trim();
        int lnComma = lsName.indexOf(',');
        if (lnComma > 0) {
            lsName = lsName.substring(lnComma + 1).trim() + " " + lsName.substring(0, lnComma).trim();
        }
        return titleCase(lsName);
    }

    static String firstName(String fsLogName) {
        String lsName = displayName(fsLogName);
        int lnSpace = lsName.indexOf(' ');
        return lnSpace > 0 ? lsName.substring(0, lnSpace) : lsName;
    }

    /** First and last name initials ("Teejei F. De Celis": "TD"). */
    static String initials(String fsLogName) {
        String[] laWords = displayName(fsLogName).split("\\s+");
        if (laWords.length == 0 || laWords[0].isEmpty()) {
            return "?";
        }
        String lsFirst = laWords[0].substring(0, 1);
        String lsLast = "";
        String lsRaw = nvl(fsLogName);
        if (lsRaw.indexOf(',') > 0) {
            lsLast = lsRaw.trim().substring(0, 1);
        } else if (laWords.length > 1) {
            lsLast = laWords[laWords.length - 1].substring(0, 1);
        }
        return (lsFirst + lsLast).toUpperCase(Locale.ROOT);
    }

    private static String titleCase(String fsText) {
        StringBuilder loOut = new StringBuilder();
        boolean lbStart = true;
        for (char lcChar : fsText.toCharArray()) {
            loOut.append(lbStart ? Character.toUpperCase(lcChar) : Character.toLowerCase(lcChar));
            lbStart = Character.isWhitespace(lcChar) || lcChar == '-';
        }
        return loOut.toString();
    }

    static String levelName(int fnLevel) {
        if (fnLevel >= UserRight.SYSMASTER) {
            return "System master";
        }
        if (fnLevel >= UserRight.SYSADMIN) {
            return "System administrator";
        }
        if (fnLevel >= UserRight.AUDIT) {
            return "Audit";
        }
        if (fnLevel >= UserRight.DEPARTMENT_MANAGER) {
            return "Department manager";
        }
        if (fnLevel >= UserRight.AREA_MANAGER) {
            return "Area manager";
        }
        if (fnLevel >= UserRight.BRANCH_MANAGER) {
            return "Branch manager";
        }
        if (fnLevel >= UserRight.SUPERVISOR) {
            return "Supervisor";
        }
        return fnLevel >= UserRight.ENCODER ? "Encoder" : "";
    }

    private String getIndustryName(String fsIndustryId) {
        return lookupName("SELECT sDescript FROM Industry WHERE sIndstCdx = " + SQLUtil.toSQL(fsIndustryId), "sDescript");
    }

    private String getCompanyName(String fsCompanyId) {
        if (isEmpty(fsCompanyId)) {
            return "";
        }
        return lookupName("SELECT sCompnyNm FROM Company WHERE sCompnyID = " + SQLUtil.toSQL(fsCompanyId), "sCompnyNm");
    }

    private String lookupName(String fsSQL, String fsColumn) {
        ResultSet loRS = null;
        try {
            loRS = oApp.executeQuery(fsSQL);
            return loRS != null && loRS.next() ? nvl(loRS.getString(fsColumn)) : "";
        } catch (SQLException ex) {
            LOG.log(Level.WARNING, "Unable to read a name.", ex);
            return "";
        } finally {
            MiscUtil.close(loRS);
        }
    }

    private void startClock() {
        SimpleDateFormat loFormat = new SimpleDateFormat("MMMM d, yyyy  h:mm a");
        poClock = new Timeline(
                new KeyFrame(Duration.ZERO, e -> DateAndTime.setText(loFormat.format(new Date()))),
                new KeyFrame(Duration.seconds(15)));
        poClock.setCycleCount(Animation.INDEFINITE);
        poClock.play();
    }

    // =====================================================================
    // Helpers
    // =====================================================================
    private static boolean isEmpty(String fsValue) {
        return fsValue == null || fsValue.trim().isEmpty();
    }

    private static String nvl(String fsValue) {
        return fsValue == null ? "" : fsValue;
    }
}
