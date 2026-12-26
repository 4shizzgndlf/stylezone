package dk.ek.stylezone.services;

import com.stripe.Stripe;
import com.stripe.StripeClient;
import com.stripe.exception.SignatureVerificationException;
import com.sun.net.httpserver.HttpServer;
import dk.ek.stylezone.models.Purchase;
import dk.ek.stylezone.repositories.PurchaseRepository;
import dk.ek.stylezone.repositories.ShopOrderRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CheckoutServiceTest {
    @Test
    void requiresWebhookAndKeepsLivePaymentsOffLocalhost() {
        assertNull(CheckoutService.configuredClient("rk_live_example", "whsec_example", "http://localhost:8080"));
        assertNull(CheckoutService.configuredClient("rk_live_example", "", "https://shop.example.org"));
        assertNotNull(CheckoutService.configuredClient("rk_test_example", "whsec_example", "http://localhost:8080"));
        assertNotNull(CheckoutService.configuredClient("rk_live_example", "whsec_example", "https://shop.example.org"));
    }

    @Test
    void createsDkkSessionAndVerifiesPayment() throws Exception {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var body = new AtomicReference<String>();
        server.createContext("/v1/checkout/sessions", exchange -> {
            body.set(URLDecoder.decode(new String(exchange.getRequestBody().readAllBytes(), UTF_8), UTF_8));
            byte[] response = "{\"id\":\"cs_local\",\"object\":\"checkout.session\"}".getBytes(UTF_8);
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });
        server.start();
        try {
            var repo = mock(ShopOrderRepository.class);
            var stripe = StripeClient.builder().setApiKey("local_test_only")
                    .setApiBase("http://127.0.0.1:" + server.getAddress().getPort()).build();
            var purchases = mock(PurchaseRepository.class);
            var service = new CheckoutService(repo, purchases, stripe, "local-secret", "http://localhost:8080");
            var selection = new CheckoutService.Selection(0, 2);
            assertThrows(IllegalArgumentException.class, () -> service.create(1, List.of(selection, selection)));
            assertThrows(IllegalArgumentException.class, () -> service.create(1, List.of(new CheckoutService.Selection(0, -1))));
            service.create(1, List.of(selection));
            assertTrue(body.get().contains("[unit_amount]=16900"));
            assertTrue(body.get().contains("[currency]=dkk"));
            var saved = ArgumentCaptor.forClass(Purchase.class);
            verify(purchases).saveAndFlush(saved.capture());
            var order = saved.getValue().getShopOrder();
            assertEquals(33800L, order.getAmount());
            when(repo.findBySessionId("cs_local")).thenReturn(Optional.of(order));
            String event = """
                    {"object":"event","api_version":"%s","type":"checkout.session.completed",
                     "data":{"object":{"object":"checkout.session","id":"cs_local","currency":"dkk",
                       "amount_total":33800,"metadata":{"store":"stylezone"},"payment_status":"paid",
                       "customer_details":{"email":"test@example.com"}}}}
                    """.formatted(Stripe.API_VERSION);
            assertThrows(SignatureVerificationException.class, () -> service.handle(event, "t=1,v1=invalid"));
            assertEquals("pending", order.getStatus());
            long now = Instant.now().getEpochSecond();
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec("local-secret".getBytes(UTF_8), "HmacSHA256"));
            String signature = "t=" + now + ",v1=" + HexFormat.of().formatHex(mac.doFinal((now + "." + event).getBytes(UTF_8)));
            service.handle(event, signature);
            service.handle(event, signature);
            assertEquals("paid", order.getStatus());
        } finally {
            server.stop(0);
        }
    }
}
