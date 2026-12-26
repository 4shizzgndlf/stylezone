package dk.ek.stylezone.models;

import jakarta.persistence.*;

@Entity
@Table(name = "shop_orders")
public class ShopOrder {
    @Id @Column(name = "session_id")
    private String sessionId;
    private String items;
    @Column(name = "amount_ore")
    private long amount;
    @Column(name = "payment_status")
    private String status;
    @Column(name = "customer_email")
    private String email;
    @Column(name = "created_at", updatable = false)
    @org.hibernate.annotations.CreationTimestamp
    private java.time.LocalDateTime createdAt;

    protected ShopOrder() {}

    public ShopOrder(String sessionId, String items, long amount) {
        this.sessionId = sessionId;
        this.items = items;
        this.amount = amount;
        this.status = "pending";
    }

    public String getItems() { return items; }
    public String getEmail() { return email; }
    public String getStatus() { return status; }
    public long getAmount() { return amount; }
    public void paid(String email) {
        this.status = "paid";
        this.email = email;
    }
    public void fail() {
        if (!"paid".equals(status)) status = "failed";
    }
}
