package com.flower.exhibition.controller;

import com.flower.exhibition.server.PaymentService;
import com.flower.exhibition.server.PaymentStatusService;
import com.flower.exhibition.server.RegistrationQueryService;
import com.flower.exhibition.server.RegistrationService;
import com.flower.exhibition.server.TokenNotificationService;
import com.razorpay.RazorpayException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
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
    private final RegistrationQueryService registrationQueryService;

    @Value("${app.razorpay.org-fee-paise}")
    private long feePerPlantPaise;

    public record RegisterResponse(String token,
                                   String contactEmail,
                                   boolean alreadyRegistered,
                                   Boolean emailSent) {}

    public record IndividualRequest(
            @NotBlank String name,
            String contactPerson,
            @NotBlank @Pattern(regexp = "\\d{10}", message = "Mobile number must be 10 digits") String mobile,
            String telephone,
            @NotBlank String address,
            @NotNull @AssertTrue(message = "Please accept the declaration") Boolean declarationAccepted,
            @NotEmpty List<Long> categoryIds) {
        public RegistrationService.Profile profile() {
            return new RegistrationService.Profile(name, contactPerson, mobile, telephone, address);
        }
    }

    // For razorpay order request
    public record OrgOrderRequest(
            @NotBlank String name,
            @Email String orgEmail,
            String contactPerson,
            @NotBlank @Pattern(regexp = "\\d{10}", message = "Mobile number must be 10 digits") String mobile,
            String telephone,
            @NotBlank String address,
            @NotNull @AssertTrue(message = "Please accept the declaration") Boolean declarationAccepted,
            @NotNull @Min(1) Integer plantCount,
            @NotEmpty List<Long> categoryIds) {
        public RegistrationService.Profile profile() {
            return new RegistrationService.Profile(name, contactPerson, mobile, telephone, address);
        }
    }

    @PostMapping("/register/individual")
    public RegisterResponse registerIndividual(@Valid @RequestBody IndividualRequest req,
                                               Authentication auth) {
        RegistrationService.RegistrationResult result;
        try {
            result = registrationService.registerIndividual(auth.getName(), req.profile(), req.categoryIds());
        } catch (DataIntegrityViolationException e) {
            // a parallel request registered this user first, so return the existing token
            result = registrationService.registerIndividual(auth.getName(), req.profile(), req.categoryIds());
        }
        Boolean emailSent = null;
        if (!result.alreadyRegistered()) {
            emailSent = notificationService.sendToken(result.token(), result.contactEmail(), result.phone());
        }
        return new RegisterResponse(result.token(), result.contactEmail(),
                result.alreadyRegistered(), emailSent);
    }

    @PostMapping("/register/organization/order")
    public PaymentService.OrderResponse createOrgOrder(@Valid @RequestBody OrgOrderRequest req,
                                                       Authentication auth) throws RazorpayException {
        // orgEmail is optional: without it the login key is the contact (a phone login then gets the token on WhatsApp)
        String orgEmail = (req.orgEmail() == null || req.orgEmail().isBlank()) ? auth.getName() : req.orgEmail();
        return paymentService.createOrder(auth.getName(), orgEmail, req.plantCount(),
                req.profile(), req.categoryIds());
    }

    // The logged-in participant's own registration (204 if they have not registered yet)
    @GetMapping("/me")
    public ResponseEntity<RegistrationQueryService.RegistrationView> myRegistration(Authentication auth) {
        return registrationQueryService.myRegistration(auth.getName())
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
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
