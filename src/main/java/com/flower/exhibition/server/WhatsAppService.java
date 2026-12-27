package com.flower.exhibition.server;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.time.Duration;

// Sends the login OTP and the token PDF on WhatsApp (WhatsApp Business Cloud API from Meta).
// When app.whatsapp.enabled is false it only writes to the log (for local tests and load tests).
// The access token and the phone number ID come only from the environment, never from code.
@Service
@Slf4j
public class WhatsAppService {

    @Value("${app.whatsapp.enabled}") private boolean enabled;
    @Value("${app.whatsapp.base-url}") private String baseUrl;
    @Value("${app.whatsapp.api-version}") private String apiVersion;
    @Value("${app.whatsapp.phone-number-id}") private String phoneNumberId;
    @Value("${app.whatsapp.access-token}") private String accessToken;
    @Value("${app.whatsapp.country-code}") private String countryCode;
    @Value("${app.whatsapp.template-language}") private String language;
    @Value("${app.whatsapp.otp-template}") private String otpTemplate;
    @Value("${app.whatsapp.token-template}") private String tokenTemplate;

    private RestClient client;

    // Refuse to start when WhatsApp is on but the secrets are missing: no silent failure on event day.
    @PostConstruct
    void init() {
        if (!enabled) {
            return;
        }
        if (accessToken.isBlank() || phoneNumberId.isBlank()) {
            throw new IllegalStateException(
                    "WhatsApp is enabled but WHATSAPP_ACCESS_TOKEN or WHATSAPP_PHONE_NUMBER_ID is not set");
        }
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofSeconds(15));
        client = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl + "/" + apiVersion + "/" + phoneNumberId)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .build();
    }

    public void sendOtp(String phone, String otp) {
        if (!enabled) {
            log.info("WhatsApp is OFF (log only). OTP for {} is {}", phone, otp);
            return;
        }
        send(otpBody(countryCode + phone, otpTemplate, language, otp));
        log.info("WhatsApp OTP sent to ******{}", last4(phone));
    }

    public void sendToken(String phone, String token, byte[] pdf) {
        if (!enabled) {
            log.info("WhatsApp is OFF (log only). Token {} for {} (PDF {} bytes)", token, phone, pdf.length);
            return;
        }
        String filename = "token-" + token + ".pdf";
        String mediaId = uploadPdf(pdf, filename);
        send(tokenBody(countryCode + phone, tokenTemplate, language, token, mediaId, filename));
        log.info("WhatsApp token {} sent to ******{}", token, last4(phone));
    }

    private void send(String json) {
        try {
            client.post().uri("/messages")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(json)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            throw new IllegalStateException("WhatsApp send failed: " + e.getMessage(), e);
        }
    }

    // WhatsApp needs the PDF uploaded first; the upload returns an id used in the message.
    private String uploadPdf(byte[] pdf, String filename) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("messaging_product", "whatsapp");
        form.add("type", "application/pdf");
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentType(MediaType.APPLICATION_PDF);
        form.add("file", new HttpEntity<>(new ByteArrayResource(pdf) {
            @Override
            public String getFilename() {
                return filename;
            }
        }, partHeaders));
        try {
            String response = client.post().uri("/media")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(form)
                    .retrieve()
                    .body(String.class);
            return new JSONObject(response).getString("id");
        } catch (RuntimeException e) {
            throw new IllegalStateException("WhatsApp PDF upload failed: " + e.getMessage(), e);
        }
    }

    private static String last4(String phone) {
        return phone.substring(Math.max(0, phone.length() - 4));
    }

    private static JSONObject text(String value) {
        return new JSONObject().put("type", "text").put("text", value);
    }

    // Authentication template: the code goes in the body and in the copy-code button.
    static String otpBody(String to, String template, String language, String otp) {
        JSONArray components = new JSONArray()
                .put(new JSONObject().put("type", "body")
                        .put("parameters", new JSONArray().put(text(otp))))
                .put(new JSONObject().put("type", "button").put("sub_type", "url").put("index", "0")
                        .put("parameters", new JSONArray().put(text(otp))));
        return templateMessage(to, template, language, components);
    }

    // Utility template: a PDF document in the header and the token number as the one variable.
    static String tokenBody(String to, String template, String language, String token,
                            String mediaId, String filename) {
        JSONObject document = new JSONObject().put("id", mediaId).put("filename", filename);
        JSONArray components = new JSONArray()
                .put(new JSONObject().put("type", "header")
                        .put("parameters", new JSONArray()
                                .put(new JSONObject().put("type", "document").put("document", document))))
                .put(new JSONObject().put("type", "body")
                        .put("parameters", new JSONArray().put(text(token))));
        return templateMessage(to, template, language, components);
    }

    private static String templateMessage(String to, String template, String language, JSONArray components) {
        JSONObject tpl = new JSONObject()
                .put("name", template)
                .put("language", new JSONObject().put("code", language))
                .put("components", components);
        return new JSONObject()
                .put("messaging_product", "whatsapp")
                .put("to", to)
                .put("type", "template")
                .put("template", tpl)
                .toString();
    }
}
