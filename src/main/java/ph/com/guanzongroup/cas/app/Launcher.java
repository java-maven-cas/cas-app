package ph.com.guanzongroup.cas.app;

/**
 * Starts cas-app on JDK 11+ (JDK 21 + OpenJFX 21).
 *
 * The JDK no longer includes JavaFX. When the main class itself extends javafx.application.Application
 * and JavaFX comes from the classpath (target/lib, NetBeans "Run"), Java stops with "JavaFX runtime
 * components are missing". Starting from a class that does not extend Application avoids that check;
 * Main does the rest exactly as before.
 */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Main.main(args);
    }
}
