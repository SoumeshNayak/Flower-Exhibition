package com.flower.exhibition.controller;

import com.flower.exhibition.server.PaymentService;
import com.flower.exhibition.server.PaymentStatusService;
import com.flower.exhibition.server.RegistrationService;
import com.flower.exhibition.server.TokenNotificationService;
import com.razorpay.RazorpayException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/participant")
@RequiredArgsConstructor
public class ParticipantController {

    private final RegistrationService registrationService;
    private final TokenNotificationService notificationService;
    private final PaymentService paymentService;
    private final PaymentStatusService paymentStatusService;

    @Value("${app.razorpay.org-fee-paise}")
    private long feePerPlantPaise;

    public record RegisterResponse(String token,
                                   String contactEmail,
                                   boolean alreadyRegistered,
                                   Boolean emailSent) {}

    public record IndividualRequest(@NotEmpty List<Long> categoryIds) {}

    // For razorpay order request
    public record OrgOrderRequest(
            @NotBlank String orgName,
            @NotBlank @Email String orgEmail,
            @NotNull @Min(1) Integer plantCount,
            @NotEmpty List<Long> categoryIds) {}

    @PostMapping("/register/individual")
    public RegisterResponse registerIndividual(@Valid @RequestBody IndividualRequest req,
                                               Authentication auth) {
        RegistrationService.RegistrationResult result;
        try {
            result = registrationService.registerIndividual(auth.getName(), req.categoryIds());
        } catch (DataIntegrityViolationException e) {
            // a parallel request registered this user first, so return the existing token
            result = registrationService.registerIndividual(auth.getName(), req.categoryIds());
        }
        Boolean emailSent = null;
        if (!result.alreadyRegistered()) {
            emailSent = notificationService.sendTokenEmail(result.token(), result.contactEmail());
        }
        return new RegisterResponse(result.token(), result.contactEmail(),
                result.alreadyRegistered(), emailSent);
    }

    @PostMapping("/register/organization/order")
    public PaymentService.OrderResponse createOrgOrder(@Valid @RequestBody OrgOrderRequest req,
                                                       Authentication auth) throws RazorpayException {
        return paymentService.createOrder(auth.getName(), req.orgName(), req.orgEmail(), req.plantCount(),
                req.categoryIds());
    }

    @GetMapping("/org-fee")
    public Map<String, Long> orgFee() {
        return Map.of("feePerPlantRupees", feePerPlantPaise / 100);
    }

    @PostMapping("/payments/{orderId}/link")
    public PaymentService.LinkResponse createLink(@PathVariable String orderId, Authentication auth) {
        return paymentService.createPaymentLink(auth.getName(), orderId);
    }

    @GetMapping("/payments/{orderId}/status")
    public PaymentStatusService.StatusResponse paymentStatus(@PathVariable String orderId,
                                                             Authentication auth) {
        return paymentStatusService.getStatus(auth.getName(), orderId);
    }

}
