package ph.com.guanzongroup.cas.app.views;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** How much a screen drawn for 1,487 px is scaled at common resolutions. */
public class ScreenFitTest {

    private static final double DESIGN = 1487;

    @Test
    public void wideEnoughNoScale() {
        assertEquals(1.0, ScreenFit.scaleFor(1860, DESIGN), 0.0001); //1920 x 1080
        assertEquals(1.0, ScreenFit.scaleFor(DESIGN, DESIGN), 0.0001);
    }

    @Test
    public void laptopsScaleToTheWidth() {
        assertEquals(1310 / DESIGN, ScreenFit.scaleFor(1310, DESIGN), 0.0001); //1366 x 768: 88%
        assertEquals(1224 / DESIGN, ScreenFit.scaleFor(1224, DESIGN), 0.0001); //1280 wide: 82%
    }

    @Test
    public void neverBelowEightyPercent() {
        assertEquals(ScreenFit.MIN_SCALE, ScreenFit.scaleFor(960, DESIGN), 0.0001); //1024 wide: scrolls sideways
        assertEquals(1.0, ScreenFit.scaleFor(0, DESIGN), 0.0001);
        assertEquals(1.0, ScreenFit.scaleFor(800, 0), 0.0001);
    }
}
