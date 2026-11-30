package ph.com.guanzongroup.cas.app.monitor;

import java.util.Random;

/**
 * How often each signed-in user's monitors are read.
 *
 * <p>
 * Every refresh runs the monitor queries for the user (one per monitor), so
 * the database load is about users x monitors per interval. The interval is
 * the {@value #REFRESH_MINUTES_KEY} property (minutes, at least 1; default
 * {@value #DEFAULT_REFRESH_MINUTES}), and each user's timer starts at a
 * random point of it so the users' queries do not arrive together.</p>
 */
public final class MonitorSchedule {

    public static final String REFRESH_MINUTES_KEY = "cas.monitor.refresh.minutes";
    public static final int DEFAULT_REFRESH_MINUTES = 5;

    private MonitorSchedule() {
    }

    /** Minutes between refreshes: the property, else the default; never below 1. */
    public static int refreshMinutes() {
        try {
            int lnMinutes = Integer.parseInt(System.getProperty(REFRESH_MINUTES_KEY, "").trim());
            return lnMinutes >= 1 ? lnMinutes : DEFAULT_REFRESH_MINUTES;
        } catch (NumberFormatException ex) {
            return DEFAULT_REFRESH_MINUTES;
        }
    }

    /** Seconds before the first timed refresh: anywhere in the interval. */
    public static double firstDelaySeconds(int fnMinutes, Random foRandom) {
        return foRandom.nextDouble() * Math.max(1, fnMinutes) * 60;
    }
}
