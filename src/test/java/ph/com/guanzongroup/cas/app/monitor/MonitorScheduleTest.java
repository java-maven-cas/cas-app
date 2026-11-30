package ph.com.guanzongroup.cas.app.monitor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Random;
import org.junit.After;
import org.junit.Test;

public class MonitorScheduleTest {

    @After
    public void tearDown() {
        System.clearProperty(MonitorSchedule.REFRESH_MINUTES_KEY);
    }

    @Test
    public void defaultIsFiveMinutes() {
        assertEquals(5, MonitorSchedule.refreshMinutes());
        System.setProperty(MonitorSchedule.REFRESH_MINUTES_KEY, "abc");
        assertEquals(5, MonitorSchedule.refreshMinutes());
        System.setProperty(MonitorSchedule.REFRESH_MINUTES_KEY, "0");
        assertEquals(5, MonitorSchedule.refreshMinutes());
    }

    @Test
    public void propertySetsTheInterval() {
        System.setProperty(MonitorSchedule.REFRESH_MINUTES_KEY, " 10 ");
        assertEquals(10, MonitorSchedule.refreshMinutes());
    }

    @Test
    public void firstRefreshFallsWithinTheInterval() {
        Random loRandom = new Random(7);
        for (int i = 0; i < 100; i++) {
            double lnDelay = MonitorSchedule.firstDelaySeconds(5, loRandom);
            assertTrue(lnDelay >= 0 && lnDelay < 300);
        }
    }
}
