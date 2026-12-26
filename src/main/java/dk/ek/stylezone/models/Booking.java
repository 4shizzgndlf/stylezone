package dk.ek.stylezone.models;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private int userId;

    @Column(name = "starts_at", nullable = false, unique = true)
    private LocalDateTime startsAt;

    private boolean beard;

    protected Booking() {}

    public Booking(int userId, LocalDateTime startsAt, boolean beard) {
        this.userId = userId;
        this.startsAt = startsAt;
        this.beard = beard;
    }

    public Long getId() { return id; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public boolean isBeard() { return beard; }
}
