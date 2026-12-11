package vn.homecare.payment.service;

import vn.homecare.payment.dto.request.MomoIpnRequest;
import vn.homecare.payment.dto.request.VnpayIpnRequest;
import vn.homecare.payment.dto.response.MomoIpnResponse;
import vn.homecare.payment.dto.response.VnpayIpnResponse;

/** Handles VNPay/MoMo signed IPN callbacks idempotently and updates escrow ledger (API-SV11-002, 003, R-35). */
public interface PaymentCallbackService {

    VnpayIpnResponse handleVnpayIpn(VnpayIpnRequest request, String clientIp);

    MomoIpnResponse handleMomoIpn(MomoIpnRequest request);
}
