package org.guanzon.appdriver.agent.screen;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.guanzon.appdriver.agent.menu.TreeNode;

/**
 * All screens the modules on the classpath register (see
 * {@link ScreenProvider}), looked up by menu key.
 *
 * <pre>
 * ScreenEntry loScreen = ScreenRegistry.find(node); //null: no module has it
 * </pre>
 *
 * <p>
 * The providers are read once, on first use. When two modules register the
 * same key, the first one found keeps it and a warning is logged.</p>
 */
public final class ScreenRegistry {

    private static final Logger LOG = Logger.getLogger(ScreenRegistry.class.getName());

    private static Map<String, ScreenEntry> poByKey;
    private static Map<String, String> poModuleOf;

    private ScreenRegistry() {
    }

    /**
     * The screen of a menu item: by its object name (sObjectNm) first, then by
     * its menu code (sMenuCDxx). Null when no module registers it.
     */
    public static ScreenEntry find(TreeNode foNode) {
        if (foNode == null) {
            return null;
        }
        ScreenEntry loEntry = find(foNode.getControllerClass());
        return loEntry != null ? loEntry : find(foNode.getId());
    }

    /** The screen registered under a key; null when none. */
    public static synchronized ScreenEntry find(String fsKey) {
        if (fsKey == null || fsKey.trim().isEmpty()) {
            return null;
        }
        return byKey().get(fsKey.trim());
    }

    /**
     * The screen that declared it opens a system monitor (by its code or its
     * name; see {@link ScreenEntry#withMonitors(String...)}). Null when none.
     */
    public static synchronized ScreenEntry findByMonitor(String... faMonitorKeys) {
        for (ScreenEntry loEntry : getScreens()) {
            if (loEntry.opensMonitor(faMonitorKeys)) {
                return loEntry;
            }
        }
        return null;
    }

    /** Module that registered a screen (e.g. "cas-po"); empty when unknown. */
    public static synchronized String getModule(ScreenEntry foEntry) {
        byKey();
        String lsModule = foEntry == null ? null : poModuleOf.get(foEntry.getControllerClass().getName());
        return lsModule == null ? "" : lsModule;
    }

    /** Every registered screen, each once. */
    public static synchronized List<ScreenEntry> getScreens() {
        List<ScreenEntry> laScreens = new ArrayList<>();
        for (ScreenEntry loEntry : byKey().values()) {
            if (!laScreens.contains(loEntry)) {
                laScreens.add(loEntry);
            }
        }
        return Collections.unmodifiableList(laScreens);
    }

    /** Reads the providers again (e.g. in tests). */
    public static synchronized void reload() {
        poByKey = null;
        poModuleOf = null;
    }

    /** Adds one screen by hand (tests, or a screen of the application itself). */
    public static synchronized void register(String fsModule, ScreenEntry foEntry) {
        byKey();
        add(fsModule, foEntry);
    }

    private static Map<String, ScreenEntry> byKey() {
        if (poByKey == null) {
            poByKey = new LinkedHashMap<>();
            poModuleOf = new LinkedHashMap<>();
            ClassLoader loLoader = Thread.currentThread().getContextClassLoader();
            if (loLoader == null) {
                loLoader = ScreenRegistry.class.getClassLoader();
            }
            try {
                for (ScreenProvider loProvider : ServiceLoader.load(ScreenProvider.class, loLoader)) {
                    try {
                        List<ScreenEntry> laScreens = loProvider.getScreens();
                        if (laScreens == null) {
                            continue;
                        }
                        for (ScreenEntry loEntry : laScreens) {
                            add(loProvider.getModule(), loEntry);
                        }
                    } catch (RuntimeException ex) {
                        LOG.log(Level.WARNING, "Screens of " + loProvider.getClass().getName() + " not loaded.", ex);
                    }
                }
            } catch (ServiceConfigurationError ex) {
                LOG.log(Level.WARNING, "A screen provider could not be loaded.", ex);
            }
        }
        return poByKey;
    }

    private static void add(String fsModule, ScreenEntry foEntry) {
        if (foEntry == null) {
            return;
        }
        poModuleOf.put(foEntry.getControllerClass().getName(), fsModule == null ? "" : fsModule);
        for (String lsKey : foEntry.getKeys()) {
            ScreenEntry loOld = poByKey.get(lsKey);
            if (loOld != null && loOld != foEntry) {
                LOG.log(Level.WARNING, "Menu key {0} is registered twice; keeping {1}, ignoring {2}.",
                        new Object[]{lsKey, loOld.getControllerClass().getName(), foEntry.getControllerClass().getName()});
                continue;
            }
            poByKey.put(lsKey, foEntry);
        }
    }
}
