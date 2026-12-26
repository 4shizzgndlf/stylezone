package dk.ek.stylezone;

import com.stripe.Stripe;
import dk.ek.stylezone.models.ShopOrder;
import dk.ek.stylezone.repositories.ShopOrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import dk.ek.stylezone.models.Purchase;
import dk.ek.stylezone.repositories.PurchaseRepository;
import org.springframework.test.context.jdbc.Sql;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.hamcrest.Matchers.containsString;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.time.Instant;
import java.util.HexFormat;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:checkout;MODE=MySQL",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "stylezone.admin.password=", "stylezone.stripe.key=rk_test_fixture",
        "stylezone.stripe.webhook=whsec_fixture", "stylezone.base-url=http://localhost:8080"
})
class CheckoutWebhookTests {
    @Test
    @Sql(statements = {
            "CREATE TABLE users (id INT PRIMARY KEY, username VARCHAR(50), email VARCHAR(100), password VARCHAR(100), firstName VARCHAR(50), lastName VARCHAR(50), created_at TIMESTAMP)",
            "INSERT INTO users (id, username) VALUES (1, 'buyer'), (2, 'other')"
    })
    void showsPaidOrdersOnlyToOwner(@Autowired WebApplicationContext context, @Autowired ShopOrderRepository orders,
                                    @Autowired PurchaseRepository purchases) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mvc.perform(get("/checkout")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/checkout/session").with(csrf()).contentType("application/json").content("[]"))
                .andExpect(redirectedUrl("/login"));
        var saved = purchases.saveAndFlush(new Purchase(1, new ShopOrder("cs_fixture", "1 × Matte Clay", 16900)));
        var admin = user("other").roles("ADMIN");
        var unread = "/dashboard/orders/unread";
        var viewed = "/dashboard/orders/viewed";
        var ids = "[" + saved.getId() + "]";
        mvc.perform(get(unread).with(admin)).andExpect(content().string("0"));
        mvc.perform(get(unread).with(user("buyer"))).andExpect(status().isForbidden());
        mvc.perform(post(viewed).with(user("buyer")).with(csrf()).contentType("application/json").content(ids))
                .andExpect(status().isForbidden());
        String path = "/account/orders/" + saved.getId();
        mvc.perform(get(path).with(user("buyer"))).andExpect(status().isNotFound());
        mvc.perform(get("/account").with(user("buyer"))).andExpect(content().string(containsString("ingen køb")));
        String payload = """
                {"object":"event","api_version":"%s","type":"checkout.session.completed",
                "data":{"object":{"object":"checkout.session","id":"cs_fixture","currency":"dkk",
                "amount_total":16900,"metadata":{"store":"stylezone"},"payment_status":"paid",
                "customer_details":{"email":"buyer@example.org"}}}}
                """.formatted(Stripe.API_VERSION);
        mvc.perform(post("/stripe/webhook").contentType("application/json").content(payload)
                .header("Stripe-Signature", "t=1,v1=invalid")).andExpect(status().isBadRequest());
        assertEquals("pending", orders.findById("cs_fixture").orElseThrow().getStatus());
        long timestamp = Instant.now().getEpochSecond();
        var mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("whsec_fixture".getBytes(UTF_8), "HmacSHA256"));
        String digest = HexFormat.of().formatHex(mac.doFinal((timestamp + "." + payload).getBytes(UTF_8)));
        mvc.perform(post("/stripe/webhook").contentType("application/json").content(payload)
                .header("Stripe-Signature", "t=" + timestamp + ",v1=" + digest)).andExpect(status().isOk());
        mvc.perform(get("/checkout/status").with(user("other")).param("id", "cs_fixture")).andExpect(status().isNotFound());
        mvc.perform(get("/checkout/status").with(user("buyer")).param("id", "cs_fixture"))
                .andExpect(jsonPath("$.status").value("paid")).andExpect(jsonPath("$.number").value(saved.getId()));
        mvc.perform(get(path).with(user("other"))).andExpect(status().isNotFound());
        mvc.perform(get(unread).with(admin)).andExpect(content().string("1"));
        mvc.perform(get("/account").with(admin)).andExpect(content().string(containsString("Alle ordrer")))
                .andExpect(content().string(containsString("buyer@example.org")))
                .andExpect(content().string(containsString("data-unread=")));
        mvc.perform(post(viewed).with(admin).with(csrf()).contentType("application/json").content(ids))
                .andExpect(content().string("0"));
        mvc.perform(get(unread).with(admin)).andExpect(content().string("0"));
        mvc.perform(get("/account").with(user("other")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("buyer@example.org"))));
        mvc.perform(get("/account").with(user("other"))).andExpect(content().string(containsString("ingen køb")));
        mvc.perform(get("/account").with(user("buyer"))).andExpect(content().string(containsString(path)));
        mvc.perform(get(path).with(user("buyer"))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Ordre #" + saved.getId())))
                .andExpect(content().string(containsString("Matte Clay")))
                .andExpect(content().string(containsString("Tilbage til konto")));
    }
}
