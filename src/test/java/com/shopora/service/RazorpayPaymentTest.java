package com.shopora.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopora.entity.User;
import com.shopora.repository.ProductRepository;
import com.shopora.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@TestExecutionListeners(listeners = DependencyInjectionTestExecutionListener.class,
        mergeMode = TestExecutionListeners.MergeMode.REPLACE_DEFAULTS)
@Import(RazorpayPaymentTest.FakeGatewayConfig.class)
@SpringBootTest(properties = {
        "spring.config.import=",
        "spring.datasource.url=jdbc:h2:mem:razorpay-test;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver"
})
class RazorpayPaymentTest {
    @Autowired OrderService orders;
    @Autowired ProductService productService;
    @Autowired ProductRepository products;
    @Autowired UserRepository users;
    @Autowired FakeGateway gateway;

    @TestConfiguration
    static class FakeGatewayConfig {
        @Bean
        @Primary
        FakeGateway fakeGateway(ObjectMapper mapper) {
            return new FakeGateway(mapper);
        }
    }

    static class FakeGateway extends RazorpayGateway {
        String orderId;
        int amount;
        int calls;

        FakeGateway(ObjectMapper mapper) {
            super(mapper, "rzp_test_example", "fake-secret", "fake-webhook-secret");
        }

        @Override
        public String createOrder(String receipt, int total) {
            calls++;
            amount = total;
            if (orderId == null) throw new IllegalStateException("Gateway unavailable");
            return orderId;
        }
    }

    @Test
    void capturedPaymentFinalizesOwnedOrderExactlyOnce() {
        String email = createCustomer();
        String other = createCustomer();
        String product = createProduct();
        String gatewayId = "order_exampleCapture";
        gateway.orderId = gatewayId;
        gateway.calls = 0;
        var request = purchase(product, "Razorpay");
        var draft = orders.createOrder(request, email);
        String id = (String) draft.get("id");
        assertThat(draft).containsEntry("paymentStatus", "Awaiting payment").containsEntry("total", 699);
        assertThat(orders.createOrder(request, email)).containsEntry("id", id);
        assertThat(gateway.calls).isEqualTo(1);
        assertThat(gateway.amount).isEqualTo(699);
        assertThat(products.findById(product).orElseThrow().getStock()).isEqualTo(4);
        assertThatThrownBy(() -> orders.razorpayCheckout(id, other)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> orders.updateOrderStatus(id, Map.of("status", "Shipped")))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> orders.confirmRazorpayPayment(gatewayId, payment(gatewayId, "captured", 1)))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> orders.confirmRazorpayPayment(gatewayId, payment(gatewayId, "authorized", 69900)))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(orders.confirmRazorpayPayment(gatewayId, payment(gatewayId, "captured", 69900)))
                .containsEntry("paymentStatus", "Paid").containsEntry("status", "Order Placed");
        assertThat(orders.confirmRazorpayPayment(gatewayId, payment(gatewayId, "captured", 69900)))
                .containsEntry("status", "Order Placed");
        assertThat(products.findById(product).orElseThrow().getStock()).isEqualTo(4);
    }

    @Test
    void gatewayFailureRollsBackTheStockReservationAndCodStillWorks() {
        String email = createCustomer();
        String product = createProduct();
        gateway.orderId = null;
        assertThatThrownBy(() -> orders.createOrder(purchase(product, "Razorpay"), email))
                .isInstanceOf(IllegalStateException.class);
        assertThat(orders.getCustomerOrders(email)).isEmpty();
        assertThat(products.findById(product).orElseThrow().getStock()).isEqualTo(5);
        assertThat(orders.createOrder(purchase(product, "Cash on Delivery"), email))
                .containsEntry("paymentStatus", "Pending COD");
    }

    @Test
    void webhookRequiresSignatureOfTheExactRawBody() throws Exception {
        var gateway = new RazorpayGateway(new ObjectMapper(), "rzp_test_example", "test-secret", "webhook-secret");
        var payload = "{\"event\":\"payment.captured\"}".getBytes(StandardCharsets.UTF_8);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("webhook-secret".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(payload));
        assertThat(gateway.verifyWebhook(payload, signature).path("event").asText()).isEqualTo("payment.captured");
        assertThatThrownBy(() -> gateway.verifyWebhook("{} ".getBytes(StandardCharsets.UTF_8), signature))
                .isInstanceOf(ResponseStatusException.class);
    }

    private com.fasterxml.jackson.databind.JsonNode payment(String id, String status, int amount) {
        return new ObjectMapper().valueToTree(Map.of("id", "pay_exampleCapture", "order_id", id,
                "currency", "INR", "status", status, "amount", amount));
    }

    private String createCustomer() {
        User user = new User();
        user.setId(UUID.randomUUID().toString());
        user.setEmail(user.getId() + "@test.example");
        user.setName("Test Customer");
        user.setPasswordHash("fixture");
        users.saveAndFlush(user);
        return user.getEmail();
    }

    private String createProduct() {
        return (String) productService.createProduct(Map.of("name", "Payment test shirt", "price", 600,
                "stock", 5, "sizes", List.of("M"))).get("id");
    }

    private Map<String, Object> purchase(String product, String method) {
        return Map.of("requestId", UUID.randomUUID().toString(), "paymentMethod", method,
                "deliveryAddress", Map.of("fullName", "Test Customer", "mobile", "9876543210",
                        "address", "Test address", "city", "Mumbai", "state", "Maharashtra", "pincode", "400001"),
                "items", List.of(Map.of("id", product, "size", "M", "quantity", 1)));
    }
}
