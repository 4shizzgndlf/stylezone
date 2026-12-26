package dk.ek.stylezone.controllers;

import com.stripe.exception.StripeException;
import dk.ek.stylezone.services.CheckoutService;
import dk.ek.stylezone.services.PurchaseService;
import java.security.Principal;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class CheckoutController {
    private final CheckoutService checkout;
    private final PurchaseService purchases;

    public CheckoutController(CheckoutService checkout, PurchaseService purchases) {
        this.checkout = checkout;
        this.purchases = purchases;
    }

    @PostMapping("/checkout/session")
    public ResponseEntity<?> create(@RequestBody List<CheckoutService.Selection> cart, Principal principal) {
        try {
            var session = checkout.create(purchases.userId(principal.getName()), cart);
            return ResponseEntity.ok(Map.of("url", session.getUrl(), "id", session.getId()));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        } catch (IllegalStateException | StripeException ex) {
            return ResponseEntity.status(503).build();
        }
    }

    @GetMapping("/checkout/status")
    public ResponseEntity<PurchaseService.PaymentStatus> status(@RequestParam String id, Principal principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(purchases.status(principal.getName(), id));
    }

    @PostMapping("/stripe/webhook")
    public ResponseEntity<Void> webhook(@RequestBody String payload,
                                        @RequestHeader("Stripe-Signature") String signature) {
        try {
            checkout.handle(payload, signature);
            return ResponseEntity.ok().build();
        } catch (StripeException | IllegalArgumentException ex) {
            return ResponseEntity.badRequest().build();
        } catch (IllegalStateException ex) {
            return ResponseEntity.status(503).build();
        }
    }
}
