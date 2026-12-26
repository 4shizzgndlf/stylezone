package dk.ek.stylezone.services;

import com.stripe.StripeClient;
import dk.ek.stylezone.config.LocalStripeListener;
import com.stripe.exception.StripeException;
import com.stripe.model.checkout.Session;
import com.stripe.param.checkout.SessionCreateParams;
import com.stripe.param.checkout.SessionCreateParams.LineItem;
import dk.ek.stylezone.models.Product;
import dk.ek.stylezone.models.Purchase;
import dk.ek.stylezone.repositories.PurchaseRepository;
import dk.ek.stylezone.models.ShopOrder;
import dk.ek.stylezone.repositories.ShopOrderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.*;

@Service
public class CheckoutService {
    private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);
    private final ShopOrderRepository orders;
    private final PurchaseRepository purchases;
    private final StripeClient client;
    private final String baseUrl;
    private final String webhookSecret;

    @org.springframework.beans.factory.annotation.Autowired
    public CheckoutService(ShopOrderRepository orders, PurchaseRepository purchases, LocalStripeListener listener,
                           @Value("${stylezone.stripe.key}") String key,
                           @Value("${stylezone.stripe.webhook}") String webhookSecret,
                           @Value("${stylezone.base-url}") String baseUrl) {
        this.orders = orders;
        this.purchases = purchases;
        this.baseUrl = baseUrl.replaceFirst("/+$", "");
        this.webhookSecret = listener.signingSecret(key, webhookSecret, baseUrl);
        this.client = configuredClient(key, this.webhookSecret, baseUrl);
    }

    static StripeClient configuredClient(String key, String webhookSecret, String baseUrl) {
        var issues = new ArrayList<String>();
        boolean live = key.startsWith("rk_live_") || key.startsWith("sk_live_");
        if (!live && !key.startsWith("rk_test_") && !key.startsWith("sk_test_")) {
            issues.add("STRIPE_SECRET_KEY must be a server-side Stripe key");
        }
        if (!webhookSecret.startsWith("whsec_") || webhookSecret.length() <= 6) {
            issues.add("STRIPE_WEBHOOK_SECRET must be the endpoint signing secret");
        }
        try {
            URI uri = URI.create(baseUrl);
            String host = uri.getHost();
            boolean local = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host) || "[::1]".equals(host);
            if (host == null || uri.getRawUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null
                    || (live && local) || (!"https".equalsIgnoreCase(uri.getScheme())
                        && !(local && "http".equalsIgnoreCase(uri.getScheme())))) {
                issues.add("STYLEZONE_BASE_URL must use public HTTPS for live mode and a local or HTTPS URL for testing");
            }
        } catch (IllegalArgumentException ex) {
            issues.add("STYLEZONE_BASE_URL is invalid");
        }
        if (!issues.isEmpty()) {
            log.warn("Stripe Checkout disabled: {}", String.join("; ", issues));
            return null;
        }
        return new StripeClient(key);
    }

    CheckoutService(ShopOrderRepository orders, PurchaseRepository purchases, StripeClient client, String webhookSecret, String baseUrl) {
        this.purchases = purchases;
        this.orders = orders;
        this.baseUrl = baseUrl.replaceFirst("/+$", "");
        this.webhookSecret = webhookSecret;
        this.client = client;
    }

    public record Selection(int id, int quantity) {}

    public Session create(int userId, List<Selection> cart) throws StripeException {
        if (cart == null || cart.isEmpty() || cart.size() > Product.CATALOG.size()) throw new IllegalArgumentException();
        var params = SessionCreateParams.builder()
                .setMode(SessionCreateParams.Mode.PAYMENT)
                .setLocale(SessionCreateParams.Locale.DA)
                .setIntegrationIdentifier("stylezone-kqzfmwpa")
                .setAdaptivePricing(SessionCreateParams.AdaptivePricing.builder().setEnabled(false).build())
                .setSuccessUrl(baseUrl + "/checkout?session_id={CHECKOUT_SESSION_ID}")
                .setCancelUrl(baseUrl + "/checkout?cancelled")
                .putMetadata("store", "stylezone");
        var ids = new HashSet<Integer>();
        var summary = new StringJoiner("\n");
        long total = 0;
        for (Selection line : cart) {
            if (line == null || !ids.add(line.id()) || line.quantity() < 1 || line.quantity() > 99)
                throw new IllegalArgumentException();
            var product = Product.find(line.id());
            long price = product.price() * 100L;
            total += price * line.quantity();
            summary.add(line.quantity() + " × " + product.name() + " à " + product.price()
                    + " kr. — " + line.quantity() * product.price() + " kr.");
            var data = LineItem.PriceData.builder().setCurrency("dkk").setUnitAmount(price)
                    .setProductData(LineItem.PriceData.ProductData.builder().setName(product.name()).build()).build();
            params.addLineItem(LineItem.builder().setQuantity((long) line.quantity()).setPriceData(data).build());
        }
        if (client == null) throw new IllegalStateException();
        var session = client.v1().checkout().sessions().create(params.build());
        purchases.saveAndFlush(new Purchase(userId, new ShopOrder(session.getId(), summary.toString(), total)));
        return session;
    }

    @Transactional
    public void handle(String payload, String signature) throws StripeException {
        if (client == null) throw new IllegalStateException();
        var event = client.constructEvent(payload, signature, webhookSecret);
        String type = event.getType();
        if (!Set.of("checkout.session.completed", "checkout.session.async_payment_succeeded",
                "checkout.session.async_payment_failed", "checkout.session.expired").contains(type)) return;
        var session = (Session) event.getDataObjectDeserializer().getObject().orElseThrow();
        if (session.getMetadata() == null || !"stylezone".equals(session.getMetadata().get("store"))) return;
        var order = orders.findBySessionId(session.getId()).orElseThrow();
        if (!"dkk".equals(session.getCurrency()) || session.getAmountTotal() != order.getAmount())
            throw new IllegalArgumentException();
        if (type.endsWith("failed") || type.endsWith("expired")) order.fail();
        else if ("paid".equals(session.getPaymentStatus())) {
            order.paid(session.getCustomerDetails().getEmail());
        }
    }

    public String status(String id) {
        return orders.findById(id).map(ShopOrder::getStatus).orElse("unknown");
    }
}
