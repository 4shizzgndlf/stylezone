package dk.ek.stylezone.services;

import dk.ek.stylezone.dtos.ReceiptDto;
import dk.ek.stylezone.models.Purchase;
import dk.ek.stylezone.repositories.PurchaseRepository;
import dk.ek.stylezone.repositories.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class PurchaseService {
    private final PurchaseRepository purchases;
    private final UserRepository users;

    public PurchaseService(PurchaseRepository purchases, UserRepository users) {
        this.purchases = purchases;
        this.users = users;
    }

    public int userId(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED)).getId();
    }

    public List<ReceiptDto> history(String username) {
        return purchases.findByUserIdAndShopOrderStatusOrderByIdDesc(userId(username), "paid")
                .stream().map(ReceiptDto::from).toList();
    }

    public ReceiptDto receipt(String username, long number) {
        return purchases.findByIdAndUserIdAndShopOrderStatus(number, userId(username), "paid")
                .map(ReceiptDto::from).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public record PaymentStatus(String status, Long number) {}

    public PaymentStatus status(String username, String sessionId) {
        Purchase purchase = purchases.findByShopOrderSessionIdAndUserId(sessionId, userId(username))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        String status = purchase.getShopOrder().getStatus();
        return new PaymentStatus(status, "paid".equals(status) ? purchase.getId() : null);
    }
}
