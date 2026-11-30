package org.guanzon.appdriver.agent.screen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One screen a module offers: its controller class, its FXML and the menu
 * keys that open it.
 *
 * <p>
 * The keys are compared with the menu item's {@code xxxSysMenuOthers.sObjectNm}
 * (the integsys controller class name, e.g.
 * {@code ph.com.guanzongroup.integsys.views.PurchaseOrder_EntryController})
 * and then with its menu code ({@code sMenuCDxx}). The controller's own class
 * name is always a key too, so a menu row can later point straight at the new
 * class. The menu tables do not change.</p>
 *
 * <p>
 * {@link #withActions} lists the screen's buttons that user access controls
 * (see {@link ScreenAccess}).</p>
 *
 * <pre>
 * ScreenEntry.of(PurchaseOrderGeneral_EntryController.class,
 *         "/ph/com/guanzongroup/cas/po/ui/PurchaseOrderGeneral_Entry.fxml",
 *         "ph.com.guanzongroup.integsys.views.PurchaseOrder_EntryController");
 * </pre>
 */
public final class ScreenEntry {

    private final Class<? extends ScreenInterface> poController;
    private final String psFxml;
    private final List<String> paKeys;
    private final List<ScreenAction> paActions;
    private final List<String> paMonitors;

    private ScreenEntry(Class<? extends ScreenInterface> foController, String fsFxml, List<String> faKeys,
            List<ScreenAction> faActions, List<String> faMonitors) {
        poController = foController;
        psFxml = fsFxml;
        paKeys = Collections.unmodifiableList(faKeys);
        paActions = Collections.unmodifiableList(faActions);
        paMonitors = Collections.unmodifiableList(faMonitors);
    }

    /**
     * @param foController the screen's controller (needs a public no-argument
     * constructor)
     * @param fsFxml absolute resource path of the FXML, e.g.
     * "/ph/com/guanzongroup/cas/po/ui/PurchaseOrderGeneral_Entry.fxml"
     * @param fsMenuKeys old menu object names (sObjectNm) or menu codes that
     * open this screen
     */
    public static ScreenEntry of(Class<? extends ScreenInterface> foController, String fsFxml, String... fsMenuKeys) {
        if (foController == null) {
            throw new IllegalArgumentException("Screen controller is required.");
        }
        if (fsFxml == null || !fsFxml.startsWith("/")) {
            throw new IllegalArgumentException("FXML of " + foController.getName()
                    + " must be an absolute resource path (starting with /): " + fsFxml);
        }
        List<String> laKeys = new ArrayList<>();
        laKeys.add(foController.getName());
        if (fsMenuKeys != null) {
            for (String lsKey : fsMenuKeys) {
                if (lsKey != null && !lsKey.trim().isEmpty() && !laKeys.contains(lsKey.trim())) {
                    laKeys.add(lsKey.trim());
                }
            }
        }
        return new ScreenEntry(foController, fsFxml, laKeys, new ArrayList<ScreenAction>(), new ArrayList<String>());
    }

    /**
     * The same screen with the actions user access can allow or deny
     * (shown under the menu item in cas-security's User Access screen).
     *
     * <pre>
     * ScreenEntry.of(...).withActions(ScreenAction.of("NEW", "New"), ScreenAction.of("PRINT", "Print"))
     * </pre>
     */
    public ScreenEntry withActions(ScreenAction... faActions) {
        List<ScreenAction> laActions = new ArrayList<>(paActions);
        if (faActions != null) {
            for (ScreenAction loAction : faActions) {
                if (loAction != null) {
                    laActions.add(loAction);
                }
            }
        }
        return new ScreenEntry(poController, psFxml, new ArrayList<>(paKeys), laActions, new ArrayList<>(paMonitors));
    }

    /**
     * The same screen as the one that opens the transactions of these system
     * monitors (their code, sSysMnuCd, or name, as cas-app shows it, without
     * the count). cas-app opens this screen and calls its
     * {@code retrieveBySystemMonitor(String transactionNo)} instead of the
     * monitor's own menu item.
     *
     * <pre>
     * ScreenEntry.of(...).withMonitors("Undelivered Purchase Order")
     * </pre>
     */
    public ScreenEntry withMonitors(String... faMonitors) {
        List<String> laMonitors = new ArrayList<>(paMonitors);
        if (faMonitors != null) {
            for (String lsMonitor : faMonitors) {
                if (lsMonitor != null && !lsMonitor.trim().isEmpty()) {
                    laMonitors.add(lsMonitor.trim());
                }
            }
        }
        return new ScreenEntry(poController, psFxml, new ArrayList<>(paKeys), new ArrayList<>(paActions), laMonitors);
    }

    /** System monitors (codes or names) whose transactions this screen opens; empty when none. */
    public List<String> getMonitors() {
        return paMonitors;
    }

    /** True when this screen opens one of these monitors (code or name, case ignored). */
    public boolean opensMonitor(String... faKeys) {
        if (faKeys == null) {
            return false;
        }
        for (String lsKey : faKeys) {
            if (lsKey == null || lsKey.trim().isEmpty()) {
                continue;
            }
            for (String lsMonitor : paMonitors) {
                if (lsMonitor.equalsIgnoreCase(lsKey.trim())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Actions user access can allow or deny; empty when none. */
    public List<ScreenAction> getActions() {
        return paActions;
    }

    public Class<? extends ScreenInterface> getControllerClass() {
        return poController;
    }

    public String getFxml() {
        return psFxml;
    }

    /** The controller class name first, then the menu keys. */
    public List<String> getKeys() {
        return paKeys;
    }

    /** A new controller instance (one per opened tab). */
    public ScreenInterface newController() throws ReflectiveOperationException {
        return poController.getDeclaredConstructor().newInstance();
    }

    @Override
    public String toString() {
        return poController.getName() + " (" + psFxml + ") " + paKeys;
    }
}
