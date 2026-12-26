package dk.ek.stylezone;

import com.stripe.StripeClient;
import com.stripe.exception.StripeException;
import dk.ek.stylezone.services.CheckoutService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "STYLEZONE_STRIPE_SMOKE_TEST", matches = "true")
@EnabledIfEnvironmentVariable(named = "STRIPE_SECRET_KEY", matches = "^(rk|sk)_test_.+")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.DEFINED_PORT, properties = {
        "server.port=18453", "server.address=127.0.0.1",
        "stylezone.base-url=http://127.0.0.1:18453", "stylezone.admin.password=", "stylezone.stripe.webhook=",
        "spring.datasource.url=jdbc:h2:mem:smoke;MODE=MySQL", "spring.datasource.username=sa",
        "spring.datasource.password=", "spring.jpa.hibernate.ddl-auto=create-drop", "spring.sql.init.mode=never"
})
class SandboxSmokeTest {
    @Test
    void expiredTestCheckoutUpdatesLocalOrder(@Autowired CheckoutService service) throws Exception {
        String key = System.getenv("STRIPE_SECRET_KEY");
        assertTrue(key.matches("^(rk|sk)_test_.+"));
        try {
            var session = service.create(1, List.of(new CheckoutService.Selection(0, 1)));
            assertFalse(session.getLivemode());
            assertTrue(session.getUrl().startsWith("https://checkout.stripe.com/"));
            System.out.println("Sandbox session created");
            Thread.sleep(2500);
            new StripeClient(key).v1().checkout().sessions().expire(session.getId());
            System.out.println("Sandbox session expired without payment");
            for (int i=0; i<30; i++) {
                if ("failed".equals(service.status(session.getId()))) return;
                Thread.sleep(500);
            }
            fail("Webhook timeout");
        } catch (StripeException e) {
            fail("Stripe response: " + e.getStatusCode() + " code " + e.getCode());
        }
    }
}
