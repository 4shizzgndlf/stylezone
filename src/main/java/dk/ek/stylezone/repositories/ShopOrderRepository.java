package dk.ek.stylezone.repositories;

import dk.ek.stylezone.models.ShopOrder;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import java.time.LocalDateTime;
import java.util.List;

import java.util.Optional;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ShopOrder> findBySessionId(String sessionId);

    interface OrderRow {
        Long getNumber();
        LocalDateTime getOrderedAt();
        String getUsername();
        String getEmail();
        String getItems();
        long getAmount();
        String getStatus();
        Long getViewed();
    }

    @Query(value = """
            SELECT p.id AS number, COALESCE(p.ordered_at, o.created_at) AS orderedAt,
                   u.username, COALESCE(o.customer_email, u.email) AS email,
                   o.items, o.amount_ore AS amount, o.payment_status AS status, v.purchase_id AS viewed
            FROM shop_orders o
            LEFT JOIN purchases p ON p.session_id = o.session_id
            LEFT JOIN users u ON u.id = p.user_id
            LEFT JOIN admin_order_views v ON v.purchase_id = p.id AND v.admin_id = :adminId
            ORDER BY COALESCE(p.ordered_at, o.created_at) DESC, p.id DESC
            """, nativeQuery = true)
    List<OrderRow> adminOrders(int adminId);

    @Query(value = """
            SELECT COUNT(*) FROM purchases p JOIN shop_orders o ON o.session_id = p.session_id
            WHERE o.payment_status = 'paid' AND NOT EXISTS (
                SELECT 1 FROM admin_order_views v WHERE v.purchase_id = p.id AND v.admin_id = :adminId)
            """, nativeQuery = true)
    long unreadCount(int adminId);

    @Modifying
    @Query(value = """
            INSERT IGNORE INTO admin_order_views (admin_id, purchase_id)
            SELECT :adminId, p.id FROM purchases p JOIN shop_orders o ON o.session_id = p.session_id
            WHERE p.id IN (:numbers) AND o.payment_status = 'paid'
            """, nativeQuery = true)
    void markViewed(int adminId, List<Long> numbers);
}
