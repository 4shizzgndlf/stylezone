package dk.ek.stylezone.repositories;

import dk.ek.stylezone.models.Purchase;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    @EntityGraph(attributePaths = "shopOrder")
    List<Purchase> findByUserIdAndShopOrderStatusOrderByIdDesc(int userId, String status);
    Optional<Purchase> findByIdAndUserIdAndShopOrderStatus(long id, int userId, String status);
    Optional<Purchase> findByShopOrderSessionIdAndUserId(String sessionId, int userId);
}
