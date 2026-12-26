package com.flower.exhibition.controller;


import com.flower.exhibition.server.PaymentWebhookService;
import com.flower.exhibition.server.TokenNotificationService;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookController {

    private final PaymentWebhookService webhookService;
    private final TokenNotificationService notificationService;


    @Value("${app.razorpay.webhook-secret}")
    private String webhookSecret;

    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(
            @RequestBody String payload,
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {

        if (signature == null) {
            return ResponseEntity.badRequest().body("Missing signature");
        }

        boolean valid;
        try {
            valid = Utils.verifyWebhookSignature(payload, signature, webhookSecret);
        } catch (RazorpayException e) {
            valid = false;
        }

        if (!valid) {
            log.warn("Webhook rejected: invalid signature");
            return ResponseEntity.badRequest().body("Invalid signature");
        }
        try {
            JSONObject root = new JSONObject(payload);
            String event = root.optString("event");
            log.info("Webhook verified, event = {}", event);
            JSONObject payment = root.getJSONObject("payload")
                    .getJSONObject("payment").getJSONObject("entity");
            String orderId = payment.optString("order_id");
            String paymentId = payment.optString("id");

            if ("payment.captured".equals(event)) {
                webhookService.markPaid(orderId, paymentId).ifPresent(done ->
                        notificationService.sendToken(done.token(), done.orgEmail(), done.phone()));
            } else if ("payment.failed".equals(event)) {
                webhookService.markFailed(orderId);
            }else if ("payment_link.paid".equals(event)) {
                JSONObject p = root.getJSONObject("payload");
                String refId = p.getJSONObject("payment_link").getJSONObject("entity").optString("reference_id");
                String payId = p.getJSONObject("payment").getJSONObject("entity").optString("id");
                webhookService.markPaid(refId, payId).ifPresent(done ->
                        notificationService.sendToken(done.token(), done.orgEmail(), done.phone()));
            }
            else {
                log.info("Ignoring event {}", event);
            }
        } catch (JSONException e) {
            log.warn("Webhook payload could not be read", e);
        }

        return ResponseEntity.ok("ok");
    }

}
