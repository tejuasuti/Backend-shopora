package com.shopora.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

@Component
public class RazorpayGateway {
    public static final String METHOD = "Razorpay";
    public static final String PENDING = "Awaiting payment";
    private static final String CURRENCY = "INR";
    private static final URI BASE_URL = URI.create("https://api.razorpay.com/v1/");

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper mapper;
    private final String key;
    private final String secret;
    private final String webhookSecret;

    public RazorpayGateway(ObjectMapper mapper, @Value("${app.razorpay.key-id:}") String key,
                           @Value("${app.razorpay.key-secret:}") String secret,
                           @Value("${app.razorpay.webhook-secret:}") String webhookSecret) {
        this.mapper = mapper;
        this.key = key.strip();
        this.secret = secret.strip();
        this.webhookSecret = webhookSecret.strip();
    }

    public boolean enabled() {
        return !key.isBlank() && !secret.isBlank() && !webhookSecret.isBlank();
    }

    public void requireEnabled() {
        if (!enabled()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Razorpay is not configured.");
    }

    public String keyId() {
        return key;
    }

    public static long amountInPaise(int rupees) {
        return rupees * 100L;
    }

    public String createOrder(String receipt, int total) {
        requireEnabled();
        JsonNode result = request("orders", Map.of("receipt", receipt, "amount", amountInPaise(total),
                "currency", CURRENCY, "partial_payment", false));
        String orderId = result.path("id").asText();
        if (!orderId.matches("order_[A-Za-z0-9]+") || result.path("amount").asLong(-1) != amountInPaise(total)
                || !CURRENCY.equals(result.path("currency").asText())) {
            throw unavailable();
        }
        return orderId;
    }

    public JsonNode verifyCheckout(String orderId, String paymentId, String signature) {
        requireEnabled();
        if (paymentId == null || !paymentId.matches("pay_[A-Za-z0-9]{1,80}")
                || !matches(secret, (orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8), signature)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment signature could not be verified.");
        }
        return request("payments/" + paymentId, null);
    }

    public java.util.Optional<JsonNode> capturedPaymentFor(String orderId) {
        requireEnabled();
        var payments = request("orders/" + orderId + "/payments", null).path("items");
        boolean authorized = false;
        for (JsonNode payment : payments) {
            String status = payment.path("status").asText();
            if ("captured".equals(status)) return java.util.Optional.of(payment);
            if ("authorized".equals(status)) authorized = true;
        }
        if (authorized) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Razorpay is processing payment. Check My Orders shortly.");
        }
        return java.util.Optional.empty();
    }

    public JsonNode verifyWebhook(byte[] body, String signature) {
        requireEnabled();
        if (!matches(webhookSecret, body, signature)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid Razorpay webhook signature.");
        }
        try {
            JsonNode event = mapper.readTree(body);
            if (event == null || !event.isObject()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Razorpay webhook payload.");
            }
            return event;
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Razorpay webhook payload.");
        }
    }

    private boolean matches(String signingSecret, byte[] message, String provided) {
        if (provided == null || !provided.matches("[a-fA-F0-9]{64}")) return false;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return MessageDigest.isEqual(mac.doFinal(message), HexFormat.of().parseHex(provided));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to initialize payment signer.", ex);
        }
    }

    private JsonNode request(String path, Map<String, Object> payload) {
        String credential = Base64.getEncoder().encodeToString((key + ":" + secret).getBytes(StandardCharsets.UTF_8));
        try {
            var builder = HttpRequest.newBuilder(BASE_URL.resolve(path)).timeout(Duration.ofSeconds(12))
                    .header("Authorization", "Basic " + credential).header("Accept", "application/json");
            if (payload != null) {
                builder.header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)));
            }
            var response = http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() < 200 || response.statusCode() >= 300) throw unavailable();
            JsonNode result = mapper.readTree(response.body());
            if (result == null || !result.isObject()) throw unavailable();
            return result;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw unavailable();
        } catch (IOException ex) {
            throw unavailable();
        }
    }

    private ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Razorpay is temporarily unavailable.");
    }
}
