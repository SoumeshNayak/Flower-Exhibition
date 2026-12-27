package com.flower.exhibition.server;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Plain unit test (no Spring, no network): checks the exact message bodies sent to WhatsApp.
class WhatsAppServiceTest {

    @Test
    void otpMessageHasTheCodeInTheBodyAndInTheCopyCodeButton() throws Exception {
        JSONObject msg = new JSONObject(
                WhatsAppService.otpBody("919876543210", "flower_login_otp", "en_US", "123456"));

        assertEquals("whatsapp", msg.getString("messaging_product"));
        assertEquals("919876543210", msg.getString("to"));
        assertEquals("template", msg.getString("type"));
        JSONObject tpl = msg.getJSONObject("template");
        assertEquals("flower_login_otp", tpl.getString("name"));
        assertEquals("en_US", tpl.getJSONObject("language").getString("code"));

        JSONArray components = tpl.getJSONArray("components");
        JSONObject body = components.getJSONObject(0);
        assertEquals("body", body.getString("type"));
        assertEquals("123456", body.getJSONArray("parameters").getJSONObject(0).getString("text"));
        JSONObject button = components.getJSONObject(1);
        assertEquals("button", button.getString("type"));
        assertEquals("url", button.getString("sub_type"));
        assertEquals("0", button.getString("index"));
        assertEquals("123456", button.getJSONArray("parameters").getJSONObject(0).getString("text"));
    }

    @Test
    void tokenMessageHasThePdfInTheHeaderAndTheTokenInTheBody() throws Exception {
        JSONObject msg = new JSONObject(WhatsAppService.tokenBody(
                "919876543210", "flower_token", "en_US", "A0031", "media-77", "token-A0031.pdf"));

        assertEquals("919876543210", msg.getString("to"));
        JSONObject tpl = msg.getJSONObject("template");
        assertEquals("flower_token", tpl.getString("name"));

        JSONArray components = tpl.getJSONArray("components");
        JSONObject header = components.getJSONObject(0);
        assertEquals("header", header.getString("type"));
        JSONObject param = header.getJSONArray("parameters").getJSONObject(0);
        assertEquals("document", param.getString("type"));
        assertEquals("media-77", param.getJSONObject("document").getString("id"));
        assertEquals("token-A0031.pdf", param.getJSONObject("document").getString("filename"));

        JSONObject body = components.getJSONObject(1);
        assertEquals("body", body.getString("type"));
        assertEquals("A0031", body.getJSONArray("parameters").getJSONObject(0).getString("text"));
    }
}
