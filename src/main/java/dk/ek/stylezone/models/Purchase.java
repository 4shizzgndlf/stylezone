package dk.ek.stylezone.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Entity
@Table(name = "purchases")
public class Purchase {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private int userId;

    @OneToOne(optional = false, cascade = CascadeType.PERSIST)
    @JoinColumn(name = "session_id", unique = true)
    private ShopOrder shopOrder;

    @Column(name = "ordered_at", nullable = false)
    private LocalDateTime orderedAt;

    protected Purchase() {}

    public Purchase(int userId, ShopOrder shopOrder) {
        this.userId = userId;
        this.shopOrder = shopOrder;
        this.orderedAt = LocalDateTime.now(ZoneId.of("Europe/Copenhagen"));
    }

    public Long getId() { return id; }
    public ShopOrder getShopOrder() { return shopOrder; }
    public LocalDateTime getOrderedAt() { return orderedAt; }
}
