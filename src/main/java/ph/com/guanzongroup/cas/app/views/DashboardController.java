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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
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
import javafx.animation.PauseTransition;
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
import ph.com.guanzongroup.appdriver.agent.ShowMessageFX;
import ph.com.guanzongroup.appdriver.agent.menu.MenuManager;
import ph.com.guanzongroup.appdriver.agent.menu.TreeNode;
import ph.com.guanzongroup.appdriver.agent.screen.ScreenEntry;
import ph.com.guanzongroup.appdriver.agent.screen.ScreenInterface;
import ph.com.guanzongroup.appdriver.agent.screen.ScreenNavigator;
import ph.com.guanzongroup.appdriver.agent.screen.ScreenRegistry;
import ph.com.guanzongroup.appdriver.agent.screen.ScreenSignals;
import ph.com.guanzongroup.appdriver.agent.security.AccessRights;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import ph.com.guanzongroup.appdriver.base.MiscUtil;
import ph.com.guanzongroup.appdriver.base.SQLUtil;
import ph.com.guanzongroup.appdriver.constant.UserRight;
import org.json.simple.JSONObject;
import ph.com.guanzongroup.cas.app.home.FavoriteScreens;
import ph.com.guanzongroup.cas.app.home.RecentScreens;
import ph.com.guanzongroup.cas.app.monitor.MonitorItem;
import ph.com.guanzongroup.cas.app.monitor.MonitorSchedule;
import ph.com.guanzongroup.cas.app.monitor.MonitorUrgency;
import ph.com.guanzongroup.cas.app.monitor.MonitorViewLog;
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
 * with the Menu button and one icon per menu group, the tabs with a fixed
 * Home tab, the system monitor drawer on the right and a status bar.</p>
 *
 * <p>
 * Menu drawer ({@link MenuDrawer}, owner 2026-12-08): a card that floats over
 * the screens, which are dimmed. The Menu button opens it at every group with
 * the recent screens on top; a group's icon opens it at that group. As
 * integsys, it closes after picking a screen or clicking outside, unless the
 * user pins it beside the screens. The screen on the selected tab is marked
 * in orange.</p>
 *
 * <p>
 * Menu: same tables and rules as integsys (MenuManager), shown only as far
 * as the user may open it ({@link AccessRights}); a menu item opens the
 * screen a module registers for it ({@link ScreenRegistry}). Administrators
 * and department heads also get Administration &gt; User Manager and Position Access.</p>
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
    /** Space around the floating menu drawer. */
    private static final double MENU_GAP = 8;
    private static final String MENU_HINT = "Esc or click outside to close";
    private static final String MENU_PINNED_HINT = "Pinned beside the screens: X to close";
    private static final double MONITOR_WIDTH = 340;
    /** Space around the floating monitor pane. */
    private static final double MONITOR_GAP = 8;
    /** Bell or a home card: the monitors are read again when older than this. */
    private static final long MONITOR_REOPEN_REFRESH_MS = 30_000L;
    /** Registry key of cas-security's User Access screen. */
    private static final String USER_ACCESS_KEY = "cas-security.UserAccess";
    private static final String ADMIN_GROUP_ID = "CASAPP-ADM";
    private static final String USER_ACCESS_ID = "CASAPP-UAC";
    /** Registry key of cas-security's User Manager (the integsys menu object). */
    private static final String USER_MANAGER_KEY = "ph.com.guanzongroup.integsys.views.UserManagement_Controller";
    private static final String USER_MANAGER_ID = "CASAPP-UMG";
    /** Registry key of cas-security's Position Access (position defaults). */
    private static final String POSITION_ACCESS_KEY = "cas-security.PositionAccess";
    private static final String POSITION_ACCESS_ID = "CASAPP-PAC";
    /** Registry key of cas-security's Menu Maintenance (system administrators only). */
    private static final String MENU_MAINTENANCE_KEY = "cas-security.MenuMaintenance";
    private static final String MENU_MAINTENANCE_ID = "CASAPP-MNU";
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
    /** Screens the user starred in the menu drawer (this computer). */
    private FavoriteScreens poFavorites;
    private SystemMonitor.Result poMonitor;
    private Timeline poMonitorTimer;
    /** The user wants the monitor beside the screens (bell on, X off; kept per user). */
    private boolean pbMonitorPinned = true;
    /** The pane shows beside the screens (the working space is narrowed for it). */
    private boolean pbMonitorDocked;
    /** A timed refresh was skipped while the window was minimized. */
    private boolean pbMonitorStale;
    private boolean pbIconifyHooked;
    private long pnMonitorReadAt;
    /** A screen changed a transaction: the monitors are read once things settle (several changes, one read). */
    private PauseTransition poSignalPause;
    private static final double SIGNAL_SETTLE_SECONDS = 2;
    private Timeline poClock;
    private Tab poHomeTab;
    private HomeController poHome;
    /** The group the menu drawer shows; null: every group. */
    private String psMenuGroup;
    /** The menu drawer stays beside the screens (kept per user). */
    private boolean pbMenuPinned;
    /** The rail's group icons by menu code. */
    private final Map<String, ToggleButton> railButtons = new HashMap<>();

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
    @FXML
    private VBox railGroups, railAdmin, boxRecent;
    @FXML
    private javafx.scene.control.ScrollPane spRailGroups;
    @FXML
    private Region menuScrim;
    @FXML
    private Label lblMenuTitle, lblMenuHint;
    @FXML
    private ToggleButton btnPinMenu;
    @FXML
    private Button btnCloseMenu;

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
        poFavorites = FavoriteScreens.forUser(oApp.getUserID());

        initTabPane();
        initHome();
        initMenu();
        initMonitor();
        initPalette();
        initKeys();
        initButtons();

        loadUserInfo();
        loadMenu();
        restoreMenuPin();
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
        btnCloseMonitor.setOnAction(e -> hideMonitorByUser());
        //screens open other screens through cas-app (e.g. PO History's Receive opens Purchase Receiving)
        ScreenNavigator.setOpener(this::openScreenFor);

        //a click in the working space closes the menu and the monitor opened over it (not the docked one)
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
        ScreenSignals.setListener(null);
        if (poSignalPause != null) {
            poSignalPause.stop();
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
            } else if (anchorLeftSideBarMenu.isVisible() && !pbMenuPinned) {
                e.consume();
                closeMenu();
            } else if (anchorRightSideBarMenu.isVisible() && !pbMonitorDocked) {
                e.consume();
                closeMonitor();
            }
        }
    }

    // =====================================================================
    // Menu drawer (same tables and rules as integsys)
    // =====================================================================
    private void initMenu() {
        anchorLeftSideBarMenu.setVisible(false);
        menuScrim.setVisible(false);
        menuScrim.setOnMousePressed(e -> closeMenu()); //the scrim takes the click: the screen under it is not touched
        btnCloseMenu.setOnAction(e -> {
            setMenuPinned(false);
            closeMenu();
        });
        btnCloseMenu.setTooltip(new Tooltip("Close the menu (Esc)"));
        btnPinMenu.setOnAction(e -> setMenuPinned(btnPinMenu.isSelected()));
        btnPinMenu.setTooltip(new Tooltip("Keep the menu beside the screens"));
        btnPinMenu.setFocusTraversable(false);
        btnCloseMenu.setFocusTraversable(false);
        //the screen on the selected tab is marked in the menu
        tabpane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> tvLeftSideBar.refresh());
        setTreeViewStyle(tvLeftSideBar);
        tvLeftSideBar.setOnKeyPressed(e -> {
            TreeItem<TreeNode> loItem = tvLeftSideBar.getSelectionModel().getSelectedItem();
            if (e.getCode() == KeyCode.ENTER && loItem != null && loItem.getValue() != null) {
                runMenuItem(loItem);
                e.consume();
            }
        });
        txtMenuFilter.textProperty().addListener((obs, oldText, newText) -> {
            showMenuTree(newText);
            showRecent();
        });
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

    /** The Menu button and Ctrl+M: the drawer at every group. */
    private void toggleMenu() {
        openMenuAt(null);
    }

    /**
     * Opens the drawer at one group (null: every group, with the recent
     * screens). The button of the group already shown closes it, pinned or not.
     */
    private void openMenuAt(String fsGroupId) {
        if (anchorLeftSideBarMenu.isVisible() && java.util.Objects.equals(psMenuGroup, fsGroupId)) {
            setMenuPinned(false);
            closeMenu();
            return;
        }
        if (!pbMenuPinned) {
            closeMonitor();
        }
        if (menuRoots.isEmpty()) {
            loadMenu();
        }
        if (menuRoots.isEmpty()) {
            markRail();
            ShowMessageFX.Warning(null, MODULE, "No menus available");
            return;
        }
        TreeNode loGroup = fsGroupId == null ? null : menuById.get(fsGroupId);
        psMenuGroup = loGroup == null ? null : fsGroupId;
        lblMenuTitle.setText(loGroup == null ? "Menu" : nvl(loGroup.getName()));
        boolean lbOpening = !anchorLeftSideBarMenu.isVisible();
        txtMenuFilter.clear();
        showMenuTree("");
        showRecent();
        if (lbOpening) {
            menuScrim.setVisible(!pbMenuPinned);
            slide(anchorLeftSideBarMenu, -(MENU_WIDTH + MENU_GAP), true);
        }
        markRail();
        txtMenuFilter.requestFocus();
    }

    /** Closes the floating drawer; a pinned one stays beside the screens. */
    private void closeMenu() {
        if (pbMenuPinned) {
            return;
        }
        menuScrim.setVisible(false);
        if (anchorLeftSideBarMenu.isVisible()) {
            slide(anchorLeftSideBarMenu, -(MENU_WIDTH + MENU_GAP), false);
        }
        psMenuGroup = null;
        markRail(false);
    }

    /** Pinned: the screens move over for the drawer and it stays after a pick. */
    private void setMenuPinned(boolean fbPinned) {
        if (pbMenuPinned != fbPinned) {
            pbMenuPinned = fbPinned;
            MenuDrawer.setPinned(oApp.getUserID(), fbPinned);
        }
        btnPinMenu.setSelected(fbPinned);
        AnchorPane.setLeftAnchor(workingSpace, fbPinned ? MENU_WIDTH + MENU_GAP * 2 : 0.0);
        anchorLeftSideBarMenu.getStyleClass().remove("menu-pinned");
        if (fbPinned) {
            anchorLeftSideBarMenu.getStyleClass().add("menu-pinned");
        }
        menuScrim.setVisible(!fbPinned && anchorLeftSideBarMenu.isVisible());
        lblMenuHint.setText(fbPinned ? MENU_PINNED_HINT : MENU_HINT);
        updateMonitorDock(); //less room for the monitor beside a pinned menu
    }

    /** At sign-in: the drawer the user pinned last time. */
    private void restoreMenuPin() {
        if (MenuDrawer.isPinned(oApp.getUserID()) && !menuRoots.isEmpty()) {
            openMenuAt(null);
            setMenuPinned(true);
        }
    }

    private void markRail() {
        markRail(anchorLeftSideBarMenu.isVisible());
    }

    /** The Menu button or the group icon of the drawer shown is lit. */
    private void markRail(boolean fbOpen) {
        btnMenu.setSelected(fbOpen && psMenuGroup == null);
        for (Map.Entry<String, ToggleButton> loEntry : railButtons.entrySet()) {
            loEntry.getValue().setSelected(fbOpen && loEntry.getKey().equals(psMenuGroup));
        }
    }

    /** One rail icon per top-level group the user may open something in; Administration at the bottom. */
    private void buildRail() {
        railGroups.getChildren().clear();
        railAdmin.getChildren().clear();
        railButtons.clear();
        for (TreeNode loNode : menuRoots) {
            if (buildTree(loNode, "") == null) {
                continue; //nothing in it for this user
            }
            String lsId = loNode.getId();
            ToggleButton loButton = new ToggleButton();
            loButton.getStyleClass().add("rail-button");
            loButton.setMnemonicParsing(false);
            loButton.setFocusTraversable(false);
            FontAwesomeIconView loIcon = new FontAwesomeIconView(MenuDrawer.groupIcon(loNode.getName()));
            loIcon.setGlyphSize(17);
            loButton.setGraphic(loIcon);
            loButton.setTooltip(new Tooltip(nvl(loNode.getName())));
            if (isEmpty(loNode.getCommandType())) {
                loButton.setOnAction(e -> openMenuAt(lsId));
            } else {
                //a screen at the top of the menu: the icon opens it
                loButton.setOnAction(e -> {
                    loButton.setSelected(false);
                    if (loNode.getAction() != null) {
                        loNode.getAction().run();
                    }
                });
            }
            railButtons.put(lsId, loButton);
            (ADMIN_GROUP_ID.equals(lsId) ? railAdmin : railGroups).getChildren().add(loButton);
        }
        markRail();
    }

    /**
     * The favorites, then the recent screens, still in this menu, on top of
     * the whole menu (not at a group, not while searching).
     */
    private void showRecent() {
        boxRecent.getChildren().clear();
        if (psMenuGroup == null && nvl(txtMenuFilter.getText()).trim().isEmpty()) {
            List<FavoriteScreens.Favorite> laFavorites = MenuDrawer.firstInMenu(poFavorites.list(),
                    FavoriteScreens.Favorite::getMenuId, this::canOpenMenuItem, Integer.MAX_VALUE);
            if (!laFavorites.isEmpty()) {
                addMenuSection("Favorites");
                for (FavoriteScreens.Favorite loFavorite : laFavorites) {
                    Button loLink = addMenuLink(FontAwesomeIcon.STAR, loFavorite.getMenuId(), loFavorite.getTitle());
                    loLink.getStyleClass().add("menu-favorite");
                    MenuItem loRemove = new MenuItem("Remove from Favorites");
                    loRemove.setOnAction(e -> toggleFavorite(loFavorite.getMenuId(), loFavorite.getTitle()));
                    loLink.setContextMenu(new ContextMenu(loRemove));
                }
            }
            List<RecentScreens.Recent> laRecent = MenuDrawer.recentInMenu(poRecent.list(), this::canOpenMenuItem, MenuDrawer.RECENT_SHOWN);
            if (!laRecent.isEmpty()) {
                addMenuSection("Recent");
                for (RecentScreens.Recent loRecent : laRecent) {
                    addMenuLink(FontAwesomeIcon.HISTORY, loRecent.getMenuId(), loRecent.getTitle());
                }
            }
        }
        boolean lbShow = !boxRecent.getChildren().isEmpty();
        boxRecent.setVisible(lbShow);
        boxRecent.setManaged(lbShow);
    }

    private void addMenuSection(String fsTitle) {
        Label loTitle = new Label(fsTitle);
        loTitle.getStyleClass().add("menu-section");
        boxRecent.getChildren().add(loTitle);
    }

    private Button addMenuLink(FontAwesomeIcon foIcon, String fsMenuId, String fsTitle) {
        Button loLink = new Button(fsTitle);
        loLink.getStyleClass().add("menu-link");
        loLink.setMnemonicParsing(false);
        loLink.setFocusTraversable(false);
        loLink.setMaxWidth(Double.MAX_VALUE);
        FontAwesomeIconView loIcon = new FontAwesomeIconView(foIcon);
        loIcon.setGlyphSize(12);
        loLink.setGraphic(loIcon);
        loLink.setOnAction(e -> openMenuItem(fsMenuId, fsTitle));
        boxRecent.getChildren().add(loLink);
        return loLink;
    }

    /** The star of a menu screen: adds it to the favorites or takes it out. */
    private void toggleFavorite(String fsMenuId, String fsTitle) {
        if (!poFavorites.toggle(fsMenuId, fsTitle)) {
            ShowMessageFX.Information(null, MODULE, "You can keep up to " + FavoriteScreens.MAX + " favorites.\n\nUnstar one first.");
            return;
        }
        tvLeftSideBar.refresh();
        showRecent();
    }

    /** True when the user may open this menu item now (as {@link #openMenuItem}). */
    private boolean canOpenMenuItem(String fsMenuId) {
        TreeNode loNode = menuById.get(fsMenuId);
        return loNode != null && allowedMenuIds.contains(fsMenuId) && loNode.getAction() != null;
    }

    /** The menu item of the selected tab, marked in the drawer. */
    private TreeNode currentMenuNode() {
        Tab loTab = tabpane.getSelectionModel().getSelectedItem();
        return loTab == null ? null : tabNodes.get(loTab);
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
        buildRail();
        showMenuTree(txtMenuFilter.getText());
    }

    /**
     * The menu tree: the drawer's group (its subgroups open), or every group.
     * With a filter, the items of every group whose name has it (and their
     * groups, expanded).
     */
    private void showMenuTree(String fsFilter) {
        String lsFilter = nvl(fsFilter).trim().toLowerCase(Locale.ROOT);
        TreeItem<TreeNode> loRoot = new TreeItem<>(new TreeNode("2500000000", null, "Menu", "Root menu",
                null, null, null, null));
        TreeNode loGroup = psMenuGroup == null || !lsFilter.isEmpty() ? null : menuById.get(psMenuGroup);
        for (TreeNode loNode : loGroup == null ? menuRoots : loGroup.getChildren()) {
            TreeItem<TreeNode> loItem = buildTree(loNode, lsFilter);
            if (loItem != null) {
                loItem.setExpanded(loGroup != null || !lsFilter.isEmpty());
                loRoot.getChildren().add(loItem);
            }
        }
        tvLeftSideBar.setRoot(loRoot);
        tvLeftSideBar.setShowRoot(false);
    }

    /**
     * Administration &gt; User Manager and Position Access, for system administrators
     * and department heads. User Manager also stays where its menu rows put it
     * (Parameter), for the users those rows allow. A user's access is set on User
     * Manager's Access tab (User Access merged in, owner 2026-12-08); position
     * defaults in Position Access. Without them (older cas-security) the old User
     * Access item is shown.
     */
    private void addAdministration(List<TreeNode> faRoots) {
        if (!AccessRights.of(oApp).canManageAccess()) {
            return;
        }
        TreeNode loGroup = new TreeNode(ADMIN_GROUP_ID, "", "Administration", "Administration",
                "", "", "", "", psIndustryID, "");
        //owner's request 2026-12-08: create users from Administration too
        addAdministrationItem(loGroup, USER_MANAGER_ID, "User Manager", USER_MANAGER_KEY);
        if (ScreenRegistry.find(POSITION_ACCESS_KEY) != null) {
            addAdministrationItem(loGroup, POSITION_ACCESS_ID, "Position Access", POSITION_ACCESS_KEY);
        } else {
            addAdministrationItem(loGroup, USER_ACCESS_ID, "User Access", USER_ACCESS_KEY);
        }
        //owner's request 2026-12-08: the menu itself; it changes what everyone sees, so administrators only
        if (AccessRights.of(oApp).isSystemAdmin()) {
            addAdministrationItem(loGroup, MENU_MAINTENANCE_ID, "Menu Maintenance", MENU_MAINTENANCE_KEY);
        }
        if (loGroup.getChildren().isEmpty()) {
            return; //cas-security is not on the classpath
        }
        allowedMenuIds.add(ADMIN_GROUP_ID);
        menuById.put(ADMIN_GROUP_ID, loGroup);
        faRoots.add(loGroup);
    }

    /** One Administration item, only when a module registers its screen. */
    private void addAdministrationItem(TreeNode foGroup, String fsId, String fsName, String fsKey) {
        if (ScreenRegistry.find(fsKey) == null) {
            return;
        }
        TreeNode loItem = new TreeNode(fsId, ADMIN_GROUP_ID, fsName, fsName,
                fsKey, "JAVA", "", fsKey, psIndustryID, "");
        loItem.setAction(() -> openForm(loItem));
        foGroup.addChild(loItem);
        allowedMenuIds.add(fsId);
        menuById.put(fsId, loItem);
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
                getStyleClass().removeAll("menu-group", "menu-current");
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
                } else {
                    if (item == currentMenuNode()) {
                        getStyleClass().add("menu-current");
                    }
                    setGraphic(favoriteStar(item));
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

    /** A menu screen's star: lit when it is a favorite, else shown on hover; a click stars or unstars it. */
    private Node favoriteStar(TreeNode foItem) {
        boolean lbFavorite = poFavorites.contains(foItem.getId());
        FontAwesomeIconView loStar = new FontAwesomeIconView(lbFavorite ? FontAwesomeIcon.STAR : FontAwesomeIcon.STAR_ALT);
        loStar.setGlyphSize(12);
        loStar.getStyleClass().add("menu-star");
        if (lbFavorite) {
            loStar.getStyleClass().add("menu-star-on");
        }
        StackPane loBox = new StackPane(loStar); //a wider target than the glyph
        loBox.getStyleClass().add("menu-star-box");
        Tooltip.install(loBox, new Tooltip(lbFavorite ? "Remove from Favorites" : "Add to Favorites"));
        loBox.setOnMouseClicked(e -> {
            e.consume(); //the star does not open the screen
            toggleFavorite(foItem.getId(), foItem.getDescription());
        });
        return loBox;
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
        if (!pbMenuPinned) {
            //as integsys: the menu goes away at once (a pinned one stays beside the screens)
            anchorLeftSideBarMenu.setVisible(false);
            menuScrim.setVisible(false);
            psMenuGroup = null;
            markRail(false);
        }
        poRecent.record(foNode.getId(), foNode.getDescription());
        tvLeftSideBar.refresh(); //mark the screen picked
        showRecent();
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
            poHome.setOnUrgent(m -> openMonitorItem(m, MonitorViewLog.Source.HOME));
            poHome.setOnSeeAll(this::showMonitor);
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
            showMonitor();
        });
        poPalette.addAction("Go to Home", "", () -> tabpane.getSelectionModel().select(poHomeTab));
        poPalette.addAction("Log out", "", () -> switchLogout(null));
    }

    private void addTransactions(List<MonitorItem> faItems, String fsMonitor) {
        for (MonitorItem loItem : faItems) {
            if (loItem.isTransaction()) {
                if (loItem.canOpen()) {
                    poPalette.addTransaction(loItem.getId(), loItem.getName(), fsMonitor, () -> openMonitorItem(loItem, MonitorViewLog.Source.SEARCH));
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
        pbMonitorPinned = MonitorDock.isPinned(oApp.getUserID());
        //beside the screens when there is room; hidden while a screen needs the space
        tabpane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> updateMonitorDock());
        centerPane.widthProperty().addListener((obs, oldWidth, newWidth) -> updateMonitorDock());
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

        //count once the window shows, then every few minutes (cas.monitor.refresh.minutes, default 5;
        //on the screen thread: the monitors share the program's connection with the open screens).
        //Each user's timer starts at a random point of the interval so the users' queries spread out.
        Platform.runLater(() -> {
            refreshMonitor();
            updateMonitorDock();
        });
        int lnMinutes = MonitorSchedule.refreshMinutes();
        poMonitorTimer = new Timeline(new KeyFrame(Duration.minutes(lnMinutes), e -> timedRefresh()));
        poMonitorTimer.setCycleCount(Animation.INDEFINITE);
        poMonitorTimer.setDelay(Duration.seconds(MonitorSchedule.firstDelaySeconds(lnMinutes, new java.util.Random())));
        poMonitorTimer.play();

        //a screen saved / confirmed / approved / posted / voided a transaction: read the monitors
        //shortly after (only this user's own actions trigger it)
        poSignalPause = new PauseTransition(Duration.seconds(SIGNAL_SETTLE_SECONDS));
        poSignalPause.setOnFinished(e -> refreshMonitor());
        ScreenSignals.setListener(r -> {
            if (Platform.isFxApplicationThread()) {
                poSignalPause.playFromStart();
            } else {
                Platform.runLater(poSignalPause::playFromStart);
            }
        });
    }

    /** The timer: skipped while the window is minimized (read once it is restored). */
    private void timedRefresh() {
        Stage loStage = MainAnchor.getScene() == null ? null : (Stage) MainAnchor.getScene().getWindow();
        if (loStage != null && !pbIconifyHooked) {
            pbIconifyHooked = true;
            loStage.iconifiedProperty().addListener((obs, oldValue, newValue) -> {
                if (!newValue && pbMonitorStale) {
                    refreshMonitor();
                }
            });
        }
        if (loStage != null && loStage.isIconified()) {
            pbMonitorStale = true;
            return;
        }
        refreshMonitor();
    }

    /** The bell: shows the monitor (and keeps it beside the screens) or hides it. */
    @FXML
    private void switchSysMonitor(ActionEvent event) {
        if (anchorRightSideBarMenu.isVisible()) {
            hideMonitorByUser();
        } else {
            showMonitor();
        }
    }

    /**
     * Shows the monitor: beside the screens when the current one leaves room,
     * else over it until the user clicks the screen. Either way it comes back
     * beside the screens whenever there is room.
     */
    private void showMonitor() {
        closeMenu();
        setMonitorPinned(true);
        if (System.currentTimeMillis() - pnMonitorReadAt > MONITOR_REOPEN_REFRESH_MS) {
            refreshMonitor();
        }
        updateMonitorDock();
        if (!anchorRightSideBarMenu.isVisible()) {
            slide(anchorRightSideBarMenu, MONITOR_WIDTH + MONITOR_GAP, true);
        }
        btnSysMonitor.setSelected(true);
        tvRightSideBar.requestFocus();
    }

    /** X or the bell: the user does not want the monitor beside the screens. */
    private void hideMonitorByUser() {
        setMonitorPinned(false);
        if (pbMonitorDocked) {
            updateMonitorDock();
        } else {
            closeMonitor();
        }
    }

    /** Closes the monitor shown over a screen; the docked one stays. */
    private void closeMonitor() {
        if (pbMonitorDocked) {
            return;
        }
        btnSysMonitor.setSelected(false);
        if (anchorRightSideBarMenu.isVisible()) {
            slide(anchorRightSideBarMenu, MONITOR_WIDTH + MONITOR_GAP, false);
        }
    }

    private void setMonitorPinned(boolean fbPinned) {
        if (pbMonitorPinned != fbPinned) {
            pbMonitorPinned = fbPinned;
            MonitorDock.setPinned(oApp.getUserID(), fbPinned);
        }
    }

    /**
     * Docks the monitor beside the screens when the user wants it and the
     * selected screen still fits (its drawn width, without scaling) in the
     * rest; else hides it.
     */
    private void updateMonitorDock() {
        Tab loTab = tabpane.getSelectionModel().getSelectedItem();
        double lnDesign = loTab == null || loTab == poHomeTab ? 0 : ScreenFit.designWidth(loTab.getContent());
        double lnMenuSpace = pbMenuPinned ? MENU_WIDTH + MENU_GAP * 2 : 0; //a pinned menu takes its share first
        boolean lbDock = pbMonitorPinned && MonitorDock.fits(centerPane.getWidth() - lnMenuSpace, lnDesign, MONITOR_WIDTH + MONITOR_GAP * 2);
        if (lbDock == pbMonitorDocked) {
            return;
        }
        pbMonitorDocked = lbDock;
        AnchorPane.setRightAnchor(workingSpace, lbDock ? MONITOR_WIDTH + MONITOR_GAP * 2 : 0.0);
        btnSysMonitor.setSelected(lbDock);
        if (lbDock && !anchorRightSideBarMenu.isVisible()) {
            slide(anchorRightSideBarMenu, MONITOR_WIDTH + MONITOR_GAP, true);
        } else if (!lbDock && anchorRightSideBarMenu.isVisible()) {
            slide(anchorRightSideBarMenu, MONITOR_WIDTH + MONITOR_GAP, false);
        }
    }

    /** Opens the drawer at one monitor (a home card). */
    private void openMonitorAt(MonitorItem foItem) {
        showMonitor();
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

    /** Reads the monitors: the badge, the drawer (urgent first) and the home page. */
    private void refreshMonitor() {
        pnMonitorReadAt = System.currentTimeMillis();
        pbMonitorStale = false;
        poMonitor = new SystemMonitor(oApp).load(psIndustryID, oApp.getCategory(), psCompanyID);
        LocalDate ldToday = monitorToday();
        pdMonitorToday = ldToday;
        MonitorUrgency.View loView = MonitorUrgency.of(poMonitor.getItems(), ldToday, MonitorUrgency.soonDays());
        int lnCount = poMonitor.getCount();
        int lnPastDue = loView.getPastDue().size();

        //the bell: red with the past-due count when something is past due, else grey with all pending
        lblNotifCount.setText(badgeText(lnPastDue > 0 ? lnPastDue : lnCount));
        badgeNotification.setVisible(lnCount > 0 || lnPastDue > 0);
        badgeNotification.getStyleClass().remove("badge-calm");
        btnSysMonitor.getStyleClass().remove("bell-urgent");
        if (lnPastDue > 0) {
            btnSysMonitor.getStyleClass().add("bell-urgent");
        } else {
            badgeNotification.getStyleClass().add("badge-calm");
        }
        btnSysMonitor.setTooltip(new Tooltip("System monitor\n" + lnPastDue + " past due · "
                + loView.getDueSoon().size() + " due within " + loView.getSoonDays() + " days · " + lnCount + " pending"));
        lblMonitorInfo.setText(lnCount + " pending · updated " + new SimpleDateFormat("h:mm a").format(new Date()));

        //keep the monitors the user opened open after the refresh (every minute)
        Set<String> laOpen = new HashSet<>();
        expandedMonitors(tvRightSideBar.getRoot(), laOpen);
        TreeItem<MonitorItem> loRoot = monitorBands(loView);
        reopenMonitors(loRoot, laOpen);
        tvRightSideBar.setRoot(loRoot);

        //once after sign-in: tell the user what is past due (the first refresh runs when the window shows)
        if (!pbSignInChecked) {
            pbSignInChecked = true;
            if (!loView.getPastDue().isEmpty()) {
                final MonitorUrgency.View loFirst = loView;
                Platform.runLater(() -> showPastDueMessage(loFirst, ldToday));
            }
        }

        if (poHome != null) {
            poHome.showUrgent(loView, ldToday);
            poHome.showMonitor(SystemMonitor.cards(poMonitor.getItems(), ldToday, MonitorUrgency.soonDays()));
        }
    }

    private static void expandedMonitors(TreeItem<MonitorItem> foItem, Set<String> faOpen) {
        if (foItem == null) {
            return;
        }
        MonitorItem loValue = foItem.getValue();
        if (loValue != null && !loValue.isBand() && !loValue.isTransaction() && foItem.isExpanded()) {
            faOpen.add(loValue.getId());
        }
        for (TreeItem<MonitorItem> loChild : foItem.getChildren()) {
            expandedMonitors(loChild, faOpen);
        }
    }

    static void reopenMonitors(TreeItem<MonitorItem> foItem, Set<String> faOpen) {
        MonitorItem loValue = foItem.getValue();
        if (loValue != null && !loValue.isBand() && !loValue.isTransaction() && faOpen.contains(loValue.getId())) {
            foItem.setExpanded(true);
        }
        for (TreeItem<MonitorItem> loChild : foItem.getChildren()) {
            reopenMonitors(loChild, faOpen);
        }
    }

    /** True once the past-due message after sign-in was decided (shown or nothing past due). */
    private boolean pbSignInChecked;

    private void showPastDueMessage(MonitorUrgency.View foView, LocalDate fdToday) {
        if (ShowMessageFX.YesNo(null, MODULE, pastDueMessage(foView, fdToday))) {
            showMonitor();
        }
    }

    /**
     * The message after sign-in: how many items are past due, the oldest
     * three, how many are due soon, and whether to open the monitor.
     */
    static String pastDueMessage(MonitorUrgency.View foView, LocalDate fdToday) {
        List<MonitorItem> laPastDue = foView.getPastDue();
        StringBuilder loText = new StringBuilder();
        loText.append(laPastDue.size()).append(laPastDue.size() == 1 ? " item in your system monitor is" : " items in your system monitor are")
                .append(" past due:\n");
        for (int lnRow = 0; lnRow < Math.min(3, laPastDue.size()); lnRow++) {
            MonitorItem loItem = laPastDue.get(lnRow);
            loText.append("\n• ").append(loItem.getMonitorName()).append(" · ").append(loItem.getName())
                    .append(" (").append(MonitorUrgency.label(loItem, fdToday)).append(")");
        }
        if (laPastDue.size() > 3) {
            loText.append("\n• and ").append(laPastDue.size() - 3).append(" more");
        }
        if (!foView.getDueSoon().isEmpty()) {
            loText.append("\n\n").append(foView.getDueSoon().size())
                    .append(foView.getDueSoon().size() == 1 ? " more is" : " more are")
                    .append(" due within ").append(foView.getSoonDays()).append(" days.");
        }
        loText.append("\n\nOpen the system monitor now?");
        return loText.toString();
    }

    static String badgeText(int fnCount) {
        return fnCount > 99 ? "99+" : String.valueOf(fnCount);
    }

    /** The day the monitor was last read for (server date); the drawer's labels count from it. */
    private LocalDate pdMonitorToday = LocalDate.now();

    /** Today by the server's clock (the PC's clock may be off); the PC's date when the server can't be read. */
    private LocalDate monitorToday() {
        try {
            return oApp.getServerDate().toLocalDateTime().toLocalDate();
        } catch (Exception ex) {
            return LocalDate.now();
        }
    }

    /**
     * The drawer's tree, one list: "Past due" and "Due within N days" across
     * the monitors (earliest first), then "Other pending" with the monitors
     * (collapsed) and what is left in them. Empty bands are left out.
     */
    static TreeItem<MonitorItem> monitorBands(MonitorUrgency.View foView) {
        TreeItem<MonitorItem> loRoot = new TreeItem<>(MonitorItem.note("System Monitor"));
        if (!foView.getPastDue().isEmpty()) {
            loRoot.getChildren().add(band(BAND_PAST_DUE, "Past due", foView.getPastDue().size(), foView.getPastDue()));
        }
        if (!foView.getDueSoon().isEmpty()) {
            loRoot.getChildren().add(band(BAND_DUE_SOON, "Due within " + foView.getSoonDays() + " days",
                    foView.getDueSoon().size(), foView.getDueSoon()));
        }
        if (!foView.getOthers().isEmpty()) {
            TreeItem<MonitorItem> loOther = band(BAND_OTHER, foView.hasUrgent() ? "Other pending" : "Pending",
                    foView.getOtherCount(), java.util.Collections.<MonitorItem>emptyList());
            for (MonitorItem loItem : foView.getOthers()) {
                TreeItem<MonitorItem> loNode = monitorTree(loItem);
                loNode.setExpanded(false);
                loOther.getChildren().add(loNode);
            }
            loRoot.getChildren().add(loOther);
        }
        if (loRoot.getChildren().isEmpty()) {
            loRoot.getChildren().add(new TreeItem<>(MonitorItem.note("Nothing pending.")));
        }
        return loRoot;
    }

    static final String BAND_PAST_DUE = "band:past-due";
    static final String BAND_DUE_SOON = "band:due-soon";
    static final String BAND_OTHER = "band:other";

    private static TreeItem<MonitorItem> band(String fsKind, String fsTitle, int fnCount, List<MonitorItem> faItems) {
        TreeItem<MonitorItem> loBand = new TreeItem<>(MonitorItem.band(fsKind, fsTitle, fnCount));
        for (MonitorItem loItem : faItems) {
            loBand.getChildren().add(new TreeItem<>(loItem));
        }
        loBand.setExpanded(true);
        return loBand;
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
        if (loItem.isBand()) {
            return; //the bands stay open
        }
        if (!loItem.isTransaction()) {
            if (!foItem.isLeaf()) {
                foItem.setExpanded(!foItem.isExpanded());
            }
            return;
        }
        if (loItem.canOpen()) {
            openMonitorItem(loItem, MonitorViewLog.Source.DRAWER);
        }
    }

    /**
     * Opens the transaction's screen and asks it to load the transaction: the
     * screen that claims the monitor (ScreenEntry.withMonitors, e.g. PO History
     * for "Undelivered Purchase Order"), else the monitor's own menu item.
     */
    private void openMonitorItem(MonitorItem foItem, MonitorViewLog.Source foSource) {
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
        //who opened which monitor item, and when (record only)
        new MonitorViewLog(oApp).record(foItem, foSource, psIndustryID, psCompanyID, pdMonitorToday, MonitorUrgency.soonDays());
        closeMonitor();
        if (!retrieveInScreen(loTab.getUserData(), foItem.getId())) {
            ShowMessageFX.Information(null, loNode.getDescription(),
                    "Look for transaction " + foItem.getId() + " in this screen.");
        }
    }

    /**
     * ScreenNavigator: opens the screen registered under the key from the
     * user's menu and hands its controller over. False when no module
     * registers it; true when opened or the user was told why not.
     */
    private boolean openScreenFor(String fsKey, java.util.function.Consumer<Object> foOnOpened) {
        ScreenEntry loEntry = ScreenRegistry.find(fsKey);
        if (loEntry == null) {
            return false;
        }
        if (menuById.isEmpty()) {
            loadMenu();
        }
        TreeNode loNode = menuNodeOf(loEntry);
        if (loNode == null || !allowedMenuIds.contains(loNode.getId())) {
            ShowMessageFX.Information(null, MODULE, "You have no access to this screen in the "
                    + nvl(lblIndustry.getText()) + " menu.");
            return true;
        }
        Tab loTab = openForm(loNode);
        if (loTab != null && foOnOpened != null && loTab.getUserData() != null) {
            foOnOpened.accept(loTab.getUserData());
        }
        return true;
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
                getStyleClass().removeAll("monitor-group", "monitor-transaction", "monitor-band",
                        "band-past-due", "band-due-soon", "band-other");
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setTooltip(null);
                    setOnMouseClicked(null);
                    return;
                }
                setTooltip(DashboardController.isEmpty(item.getDescription()) ? null : new Tooltip(item.getDescription()));
                if (item.isBand()) {
                    getStyleClass().addAll("monitor-band", item.getId().replace("band:", "band-"));
                    setText(null);
                    setGraphic(bandGraphic(item));
                    setOnMouseClicked(null);
                    return;
                }
                getStyleClass().add(item.isTransaction() ? "monitor-transaction" : "monitor-group");
                if (item.isTransaction()) {
                    setText(null);
                    setGraphic(transactionGraphic(item, getTreeItem()));
                } else {
                    //a monitor under "Other pending": its name and what is left in it
                    setText(null);
                    Label loName = new Label(item.getTitle());
                    loName.getStyleClass().add("monitor-group-name");
                    Region loGap = new Region();
                    HBox.setHgrow(loGap, Priority.ALWAYS);
                    Label loCount = new Label(String.valueOf(item.getTransactionCount()));
                    loCount.getStyleClass().add("monitor-count");
                    HBox loRow = new HBox(8, loName, loGap, loCount);
                    loRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                    loRow.prefWidthProperty().bind(foTree.widthProperty().subtract(70));
                    setGraphic(loRow);
                }
                setOnMouseClicked(event -> {
                    if (event.getClickCount() == 1 && getTreeItem() != null) {
                        runMonitorItem(getTreeItem());
                        event.consume();
                    }
                });
            }

            private Node bandGraphic(MonitorItem foBand) {
                Label loTitle = new Label(foBand.getName().toUpperCase(Locale.ROOT));
                loTitle.getStyleClass().add("band-title");
                Label loCount = new Label(String.valueOf(foBand.getBandCount()));
                loCount.getStyleClass().add("band-count");
                HBox loRow = new HBox(8, loTitle, loCount);
                loRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                return loRow;
            }

            private Node transactionGraphic(MonitorItem foItem, TreeItem<MonitorItem> foNode) {
                boolean lbUrgentBand = foNode != null && foNode.getParent() != null
                        && foNode.getParent().getValue() != null && foNode.getParent().getValue().isBand();
                LocalDate ldToday = pdMonitorToday;
                MonitorUrgency.Level loLevel = MonitorUrgency.level(foItem, ldToday, MonitorUrgency.soonDays());
                Region loDot = new Region();
                loDot.getStyleClass().addAll("urgency-dot", dotClass(loLevel));
                Label loTitle = new Label(foItem.getName());
                loTitle.getStyleClass().add("monitor-tx-title");
                VBox loText = new VBox(1, loTitle);
                if (lbUrgentBand) {
                    //across monitors: say which monitor, and the due date
                    Label loNote = new Label(foItem.getMonitorName() + " · due "
                            + foItem.getDueDate().format(DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)));
                    loNote.getStyleClass().add("monitor-tx-note");
                    loText.getChildren().add(loNote);
                }
                loText.setMinWidth(0);
                HBox.setHgrow(loText, Priority.ALWAYS);
                HBox loRow = new HBox(10, loDot, loText);
                loRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
                String lsWhen = MonitorUrgency.shortLabel(foItem, ldToday);
                if (loLevel != MonitorUrgency.Level.NONE && !lsWhen.isEmpty()) {
                    Label loWhen = new Label(lsWhen);
                    loWhen.getStyleClass().addAll("urgency-chip",
                            loLevel == MonitorUrgency.Level.PAST_DUE ? "chip-past-due" : "chip-due-soon");
                    loRow.getChildren().add(loWhen);
                }
                loRow.prefWidthProperty().bind(foTree.widthProperty().subtract(lbUrgentBand ? 56 : 90));
                return loRow;
            }
        });
    }

    static String dotClass(MonitorUrgency.Level foLevel) {
        switch (foLevel) {
            case PAST_DUE:
                return "dot-past-due";
            case DUE_SOON:
                return "dot-due-soon";
            default:
                return "dot-none";
        }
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
