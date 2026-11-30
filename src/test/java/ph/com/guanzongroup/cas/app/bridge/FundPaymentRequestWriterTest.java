package ph.com.guanzongroup.cas.app.bridge;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import ph.com.guanzongroup.cas.po.hook.PaymentRequestWriter;
import ph.com.guanzongroup.cas.po.hook.PaymentRequestWriters;

public class FundPaymentRequestWriterTest {

    @Test
    public void casPoFindsTheFundBridge() {
        PaymentRequestWriter loWriter = PaymentRequestWriters.registered();
        assertNotNull("META-INF/services/ph.com.guanzongroup.cas.po.hook.PaymentRequestWriter is missing", loWriter);
        assertTrue(loWriter instanceof FundPaymentRequestWriter);
    }
}
