package com.flower.exhibition.server;

import com.flower.exhibition.entity.Category;
import com.flower.exhibition.entity.Payment;
import com.flower.exhibition.entity.User;
import com.flower.exhibition.enums.ParticipantType;
import com.flower.exhibition.enums.PaymentStatus;
import com.flower.exhibition.enums.Role;
import com.flower.exhibition.repository.CategoryRepository;
import com.flower.exhibition.repository.ParticipantRepository;
import com.flower.exhibition.repository.PaymentRepository;
import com.flower.exhibition.repository.UserRepository;
import com.razorpay.Order;
import com.razorpay.PaymentLink;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
@Slf4j
public class PaymentService {
    private final RazorpayClient client;
    private final PaymentRepository paymentRepo;
    private final UserRepository userRepo;
    private final ParticipantRepository participantRepo;
    private final CategoryRepository categoryRepo;
    private final long feePerPlantPaise;
    private final int maxPlants;
    private final String keyId;

    public PaymentService(PaymentRepository paymentRepo,
                          UserRepository userRepo,
                          ParticipantRepository participantRepo,
                          CategoryRepository categoryRepo,
                          @Value("${app.razorpay.key-id}") String keyId,
                          @Value("${app.razorpay.key-secret}") String keySecret,
                          @Value("${app.razorpay.org-fee-paise}") long feePerPlantPaise,
                          @Value("${app.razorpay.max-plants}") int maxPlants) throws RazorpayException, RazorpayException {
        this.paymentRepo = paymentRepo;
        this.userRepo = userRepo;
        this.participantRepo = participantRepo;
        this.categoryRepo = categoryRepo;
        this.keyId = keyId;
        this.feePerPlantPaise = feePerPlantPaise;
        this.maxPlants = maxPlants;
        this.client = new RazorpayClient(keyId, keySecret);
    }
    public record OrderResponse(String orderId, long amountPaise,
                                String currency, String keyId) {}

    public record LinkResponse(String linkId, String shortUrl, long amountPaise) {}


    private static String nz(String s) {
        return s == null ? "" : s.trim();
    }

    @Transactional   // the user lock below is held until this method ends
    public OrderResponse createOrder(String loginEmail, String orgEmail, int plantCount,
                                     RegistrationService.Profile profile,
                                     List<Long> categoryIds) throws RazorpayException {
        String orgName = profile.name();
        // lock this user first, so a double-click waits and then finds the order the first click made
        User user = userRepo.findForUpdateByEmail(loginEmail)
                .filter(u -> u.getRole() == Role.PARTICIPANT)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Not a participant"));
        String email = orgEmail.trim().toLowerCase();
        if (plantCount < 1 || plantCount > maxPlants) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Plant count must be between 1 and " + maxPlants);
        }
        Set<Long> ids = new HashSet<>(categoryIds);
        List<Category> categories = categoryRepo.findAllById(ids);
        if (categories.size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown category");
        }
        for (Category c : categories) {
            if (!c.allows(ParticipantType.ORGANIZATION)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        c.getSubName() + " is not open to organizations");
            }
        }
        // If he or she is already participated as Individual then not allowed
        if (participantRepo.findByUserId(user.getId()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already registered");
        }
        if (participantRepo.existsByContactEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This email is already registered");
        }
        // Case where payment is created with status created but user
        // is not payed and trying to pay again with same detail  so return same order id and
        // if it is more then 30 mins he or she not paid then pay after 30 min
        Optional<Payment> open = paymentRepo.findTopByUserIdAndStatusOrderByIdDesc(user.getId(), PaymentStatus.CREATED);
        if (open.isPresent()) {
            Payment p = open.get();
            boolean fresh = p.getCreatedAt().isAfter(LocalDateTime.now().minusMinutes(30));
            boolean same = p.getPlantCount() == plantCount
                    && p.getOrgEmail().equals(email)
                    && p.getOrgName().equals(orgName.trim())
                    && Objects.equals(nz(p.getMobile()), nz(profile.mobile()))
                    && Objects.equals(nz(p.getAddress()), nz(profile.address()))
                    && paymentRepo.findCategoryIds(p.getId()).equals(ids);

            if (fresh && same) {
                return new OrderResponse(p.getRazorpayOrderId(), p.getAmountPaise(), "INR", keyId);
            }
            if (fresh) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "You already have a pending payment. Complete it, or try again in 30 minutes.");
            }
        }

        long amountPaise = plantCount * feePerPlantPaise;

        // So we need to create a order using client
        // We need 3 things  amount, currency and receipt
        // we will create this object using  JsonObject
        // to give to cliend to create order
        JSONObject options = new JSONObject();
        options.put("amount", amountPaise);
        options.put("currency", "INR");
        options.put("receipt", "rcpt_" + user.getId() + "_" + System.currentTimeMillis());

        Order order = client.orders.create(options);
        // Now razory pay will create an order which has order id field also
        String orderId = order.get("id");

        Payment payment = new Payment();
        payment.setUser(user);
        payment.setOrgName(orgName.trim());
        payment.setOrgEmail(email);
        payment.setContactPerson(nz(profile.contactPerson()));
        payment.setMobile(nz(profile.mobile()));
        payment.setTelephone(nz(profile.telephone()));
        payment.setAddress(nz(profile.address()));
        payment.setPlantCount(plantCount);
        payment.setAmountPaise(amountPaise);
        payment.setRazorpayOrderId(orderId);
        payment.setStatus(PaymentStatus.CREATED);
        payment.setCategories(new HashSet<>(categories));
        paymentRepo.save(payment);
        return new OrderResponse(orderId, amountPaise, "INR", keyId);
    }


    public LinkResponse createPaymentLink(String loginEmail, String orderId) {
        Payment payment = paymentRepo.findByRazorpayOrderIdAndUserEmail(orderId, loginEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));

        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already paid");
        }

        try {
            JSONObject req = new JSONObject();
            req.put("amount", payment.getAmountPaise());          // from our DB, not from the caller
            req.put("currency", "INR");
            req.put("accept_partial", false);
            req.put("reference_id", payment.getRazorpayOrderId()); // our id, comes back in the webhook
            req.put("description", "Flower Exhibition - " + payment.getOrgName());

            PaymentLink link = client.paymentLink.create(req);
            return new LinkResponse(link.get("id"), link.get("short_url"), payment.getAmountPaise());
        } catch (RazorpayException e) {
            log.error("Payment link creation failed", e);
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Payment service error");
        }
    }
}
