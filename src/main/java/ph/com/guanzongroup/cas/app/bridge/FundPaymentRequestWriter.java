package ph.com.guanzongroup.cas.app.bridge;

import ph.com.guanzongroup.appdriver.base.GRiderCAS;
import ph.com.guanzongroup.cas.fund.controller.PaymentRequest;
import ph.com.guanzongroup.cas.fund.services.FundControllers;
import ph.com.guanzongroup.cas.po.hook.PaymentRequestWriter;
import ph.com.guanzongroup.cas.po.status.PurchaseOrderStaticData;

/**
 * The PO advance payment request, written with cas-fund's PaymentRequest
 * (same fields and values cas-po's PurchaseOrderAdvancePayment set with
 * cas-cashflow before). The PRF links the PO's attachments; it does not copy
 * them (see PaymentRequest.loadPOAttachment).
 */
public class FundPaymentRequestWriter implements PaymentRequestWriter {

    @Override
    public PreparedRequest prepare(GRiderCAS foApp, AdvancePayment foPayment) throws Exception {
        PaymentRequest loRequest = new FundControllers(foApp, null).PaymentRequest();
        loRequest.InitTransaction();
        loRequest.NewTransaction();

        loRequest.Master().setTransactionDate(foPayment.getTransactionDate());
        loRequest.Master().setBranchCode(foPayment.getBranchCode());
        if (foPayment.getDepartmentId() != null) {
            loRequest.Master().setDepartmentID(foPayment.getDepartmentId());
        }
        loRequest.Master().setRemarks(foPayment.getRemarks());
        loRequest.Master().setIndustryID(foPayment.getIndustryId());
        loRequest.Master().setCompanyID(foPayment.getCompanyId());
        loRequest.Master().setSourceCode(foPayment.getSourceCode());
        loRequest.Master().setSourceNo(foPayment.getOrderNo());
        loRequest.Master().setPayeeID(foPayment.getPayeeId());
        loRequest.Master().setEntryNo(1);
        loRequest.Master().setSeriesNo(loRequest.getSeriesNoByBranch());
        loRequest.Master().setTranTotal(foPayment.getAmount());
        loRequest.Master().setNetTotal(foPayment.getAmount());
        loRequest.Master().setTransactionStatus(foPayment.getStatus());

        loRequest.Detail(0).setEntryNo(1);
        loRequest.Detail(0).setParticularID(PurchaseOrderStaticData.default_empty_string);
        loRequest.Detail(0).setAmount(foPayment.getAmount());
        loRequest.Detail(0).setDiscount(PurchaseOrderStaticData.default_value_double);
        loRequest.Detail(0).setAddDiscount(PurchaseOrderStaticData.default_value_double);
        loRequest.Detail(0).setVatable(PurchaseOrderStaticData.default_value_string);
        loRequest.Detail(0).setWithHoldingTax(PurchaseOrderStaticData.default_value_double);
        loRequest.Detail(0).setPRFRemarks(foPayment.getRemarks());
        loRequest.Detail(0).isReverse(true);
        loRequest.AddDetail();

        String lsOrderNo = foPayment.getOrderNo();
        return () -> {
            loRequest.loadPOAttachment(lsOrderNo); //links the PO's attachments, saved with the PRF
            loRequest.setWithParent(true);
            return loRequest.SaveTransaction();
        };
    }
}
