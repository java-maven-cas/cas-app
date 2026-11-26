package ph.com.guanzongroup.cas.app.views;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** How the top bar shows the user, and the home greeting. */
public class DashboardNamesTest {

    @Test
    public void logNamesReadNaturally() {
        assertEquals("Teejei F. De Celis", DashboardController.displayName("DE CELIS, TEEJEI F."));
        assertEquals("Teejei", DashboardController.firstName("DE CELIS, TEEJEI F."));
        assertEquals("TD", DashboardController.initials("DE CELIS, TEEJEI F."));
        assertEquals("Juan Dela Cruz", DashboardController.displayName("juan dela cruz"));
        assertEquals("JC", DashboardController.initials("Juan Dela Cruz"));
        assertEquals("A", DashboardController.initials("admin"));
        assertEquals("?", DashboardController.initials(null));
        assertEquals("", DashboardController.firstName(""));
    }

    @Test
    public void levelNames() {
        assertEquals("Encoder", DashboardController.levelName(1));
        assertEquals("Supervisor", DashboardController.levelName(2));
        assertEquals("Department manager", DashboardController.levelName(16));
        assertEquals("System administrator", DashboardController.levelName(64));
        assertEquals("System master", DashboardController.levelName(128));
        assertEquals("", DashboardController.levelName(0));
    }

    @Test
    public void greetingByHour() {
        assertEquals("Good morning", HomeController.greeting(8));
        assertEquals("Good afternoon", HomeController.greeting(13));
        assertEquals("Good evening", HomeController.greeting(19));
    }
}
