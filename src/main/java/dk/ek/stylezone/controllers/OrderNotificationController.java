package dk.ek.stylezone.controllers;

import dk.ek.stylezone.repositories.ShopOrderRepository;
import dk.ek.stylezone.services.PurchaseService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/dashboard/orders")
public class OrderNotificationController {
    private final ShopOrderRepository orders;
    private final PurchaseService purchases;

    public OrderNotificationController(ShopOrderRepository orders, PurchaseService purchases) {
        this.orders = orders;
        this.purchases = purchases;
    }

    @GetMapping("/unread")
    public long unread(Principal principal) {
        return orders.unreadCount(purchases.userId(principal.getName()));
    }

    @Transactional
    @PostMapping("/viewed")
    public long viewed(Principal principal, @RequestBody List<Long> numbers) {
        int adminId = purchases.userId(principal.getName());
        if (!numbers.isEmpty()) orders.markViewed(adminId, numbers);
        return orders.unreadCount(adminId);
    }
}
