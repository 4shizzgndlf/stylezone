package dk.ek.stylezone.repositories;

import dk.ek.stylezone.models.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    @Query("select b.startsAt from Booking b where b.startsAt >= ?1 and b.startsAt < ?2")
    List<LocalDateTime> occupied(LocalDateTime start, LocalDateTime end);

    List<Booking> findByUserIdAndStartsAtAfterOrderByStartsAt(int userId, LocalDateTime now);

    @Modifying
    @Query("""
            delete from Booking b where b.id = :id and b.startsAt > :cutoff
            and (:admin = true or b.userId = :userId)
            """)
    int cancel(long id, int userId, boolean admin, LocalDateTime cutoff);

    interface Reservation {
        Long getId();
        LocalDateTime getStartsAt();
        boolean getBeard();
        String getCustomer();
        String getEmail();
    }

    @Query("""
            select b.id as id, b.startsAt as startsAt, b.beard as beard,
                   coalesce(nullif(trim(concat(u.firstName, ' ', u.lastName)), ''), u.username, 'Ukendt kunde') as customer,
                   u.email as email
            from Booking b left join User u on u.id = b.userId
            where b.startsAt > :cutoff
            order by b.startsAt
            """)
    List<Reservation> reservationsAfter(LocalDateTime cutoff);
}
