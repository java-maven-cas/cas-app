package ph.com.guanzongroup.cas.app;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import ph.com.guanzongroup.appdriver.agent.ShowMessageFX;
import ph.com.guanzongroup.appdriver.agent.screen.ScreenEntry;
import ph.com.guanzongroup.appdriver.agent.screen.ScreenRegistry;
import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import ph.com.guanzongroup.appdriver.base.MiscUtil;
import ph.com.guanzongroup.cas.app.views.DashboardController;
import ph.com.guanzongroup.login.LoginDialog;
import ph.com.guanzongroup.login.LoginResult;

/**
 * cas-app: the main program. Signs the user in with the login project's
 * dialog, then opens the dashboard, whose menu opens the screens the modules
 * (cas-po, ...) register.
 *
 * <p>
 * Startup settings are the same as integsys' Login: the config folder is
 * D:/GGC_Maven_Systems (Windows) or /srv/GGC_Maven_Systems, and
 * config/cas.properties gives the industries, departments, selected
 * industry / category / company, attachments folder and allowed
 * departments. Override the config folder with -Dsys.default.path.config=...</p>
 */
public class Main extends Application {

    public static final String TITLE = "Computerized Accounting System";
    public static final String VERSION = "v1.00.01";
    public static final String PRODUCT_ID = "gRider";

    private static final Logger LOG = Logger.getLogger(Main.class.getName());
    private static final String DASHBOARD = "/ph/com/guanzongroup/cas/app/views/Dashboard.fxml";
    /** The Guanzon logo as the window icon, in the sizes Windows picks from. */
    private static final String[] ICONS = {"16", "24", "32", "48", "64", "128", "256"};

    private GRiderCAS poApp;
    private boolean pbStyled;

    public static void main(String[] args) {
        boolean lbWindows = System.getProperty("os.name").toLowerCase().contains("win");
        String lsConfig = System.getProperty("sys.default.path.config");
        if (lsConfig == null || lsConfig.trim().isEmpty()) {
            lsConfig = lbWindows ? "D:/GGC_Maven_Systems" : "/srv/GGC_Maven_Systems";
        }
        System.setProperty("sys.default.path.config", lsConfig);
        System.setProperty("sys.default.path.metadata", lsConfig + "/config/metadata/new/");
        if (System.getProperty("sys.default.path.temp") == null) {
            System.setProperty("sys.default.path.temp", lbWindows ? "D:/temp" : "/srv/temp");
        }

        if (!loadProperties(lsConfig)) {
            System.err.println("Unable to load " + lsConfig + "/config/cas.properties.");
            System.exit(1);
        }

        for (ScreenEntry loScreen : ScreenRegistry.getScreens()) {
            LOG.log(Level.INFO, "Screen {0}: {1}", new Object[]{ScreenRegistry.getModule(loScreen), loScreen});
        }

        launch(args);
    }

    @Override
    public void start(Stage foStage) {
        foStage.setTitle(TITLE);
        for (String lsSize : ICONS) {
            try (InputStream loIcon = getClass().getResourceAsStream("/ph/com/guanzongroup/cas/app/images/guanzon-logo-" + lsSize + ".png")) {
                if (loIcon != null) {
                    foStage.getIcons().add(new Image(loIcon));
                }
            } catch (IOException ex) {
                LOG.log(Level.FINE, "No icon.", ex);
            }
        }
        signIn(foStage);
    }

    @Override
    public void stop() {
        closeConnection();
    }

    /** Shows the login dialog; on success opens the dashboard, on cancel ends the program. */
    private void signIn(Stage foStage) {
        while (true) {
            LoginResult loResult;
            try {
                loResult = LoginDialog.show(PRODUCT_ID, foStage);
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, "Unable to show the login.", ex);
                ShowMessageFX.Error(MiscUtil.getException(ex), TITLE, "Unable to show the login.");
                Platform.exit();
                return;
            }
            if (loResult == null) {
                Platform.exit();
                return;
            }

            try {
                GRiderCAS loApp = new GRiderCAS(loResult.getProductId());
                boolean lbLogged = loApp.logUser(loResult.getProductId(), loResult.getUserId());
                //still marked as logged in by this same PC (crash, End task, shutdown): let the user back in
                //(owner 2026-12-24); a login left by another PC is still refused
                if (!lbLogged && SameStationLogin.reclaim(loApp, loResult.getUserId(), MiscUtil.getPCName())) {
                    lbLogged = loApp.logUser(loResult.getProductId(), loResult.getUserId());
                }
                if (!lbLogged) {
                    ShowMessageFX.Warning(loApp.getMessage(), TITLE, "Unable to sign in.");
                    continue;
                }
                poApp = loApp;
                showDashboard(foStage);
                return;
            } catch (Exception ex) {
                LOG.log(Level.SEVERE, "Unable to sign in.", ex);
                ShowMessageFX.Error(MiscUtil.getException(ex), TITLE, "Unable to sign in.");
            }
        }
    }

    private void showDashboard(Stage foStage) throws IOException {
        FXMLLoader loLoader = new FXMLLoader(getClass().getResource(DASHBOARD));
        DashboardController loDashboard = new DashboardController();
        loDashboard.setGRider(poApp);
        loDashboard.setAppVersion(VERSION);
        loDashboard.setOnLogout(() -> {
            foStage.hide();
            closeConnection();
            signIn(foStage);
        });
        loLoader.setController(loDashboard);
        Parent loRoot = loLoader.load();

        if (!pbStyled) {
            foStage.initStyle(StageStyle.UNDECORATED);
            pbStyled = true;
        }
        //maximized, not full screen (as integsys)
        Rectangle2D loBounds = Screen.getPrimary().getVisualBounds();
        foStage.setScene(new Scene(loRoot));
        foStage.setX(loBounds.getMinX());
        foStage.setY(loBounds.getMinY());
        foStage.setWidth(loBounds.getWidth());
        foStage.setHeight(loBounds.getHeight());
        //Alt+F4: same as the Close button (each screen may keep its tab open)
        foStage.setOnCloseRequest(e -> {
            e.consume();
            loDashboard.exitApplication();
        });
        foStage.show();
    }

    /** Signs the user out (log-out time and the login flag), then closes the connection. */
    private void closeConnection() {
        if (poApp != null) {
            //appdriver-base marks the user as signed in at logUser (2026-11-30); without logoutUser the
            //next sign-in of this user is refused ("two stations")
            try {
                poApp.logoutUser();
            } catch (Exception ex) {
                LOG.log(Level.WARNING, "Logout failed.", ex);
            }
            try {
                if (poApp.getGConnection() != null) {
                    poApp.getGConnection().close();
                }
            } catch (Exception ex) {
                LOG.log(Level.FINE, "Closing the connection failed.", ex);
            }
            poApp = null;
        }
    }

    /** Same settings integsys' Login reads from cas.properties. */
    private static boolean loadProperties(String fsConfig) {
        Properties loProps = new Properties();
        try (FileInputStream loIn = new FileInputStream(fsConfig + "/config/cas.properties")) {
            loProps.load(loIn);
        } catch (IOException ex) {
            LOG.log(Level.SEVERE, "Unable to read cas.properties.", ex);
            return false;
        }

        String[] laKeys = {
            "sys.main.industry", "sys.general.industry",
            "sys.dept.finance", "sys.dept.procurement",
            "user.selected.industry", "user.selected.category", "user.selected.company",
            "sys.default.path.temp.attachments", "allowed.department"};
        for (String lsKey : laKeys) {
            String lsValue = loProps.getProperty(lsKey);
            if (lsValue == null) {
                LOG.log(Level.WARNING, "cas.properties has no {0}.", lsKey);
                lsValue = "";
            }
            System.setProperty(lsKey, lsValue);
        }
        //cas-app's own settings (cas.monitor.due.soon.days, cas.security.*): every "cas." key, unless
        //already given on the command line (-D)
        for (String lsKey : loProps.stringPropertyNames()) {
            if (lsKey.startsWith("cas.") && System.getProperty(lsKey) == null) {
                System.setProperty(lsKey, loProps.getProperty(lsKey).trim());
            }
        }
        System.setProperty("sys.default.client.token", fsConfig + "/client.token");
        System.setProperty("sys.default.access.token", fsConfig + "/access.token");
        return true;
    }
}
