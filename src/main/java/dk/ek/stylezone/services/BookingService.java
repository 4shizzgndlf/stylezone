package dk.ek.stylezone.services;

import dk.ek.stylezone.models.Booking;
import dk.ek.stylezone.repositories.BookingRepository;
import dk.ek.stylezone.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class BookingService {
    private static final ZoneId COPENHAGEN = ZoneId.of("Europe/Copenhagen");
    private static final int DAYS = 28;
    private static final int MINUTES = 30;
    private final BookingRepository bookings;
    private final UserRepository users;

    public BookingService(BookingRepository bookings, UserRepository users) {
        this.bookings = bookings;
        this.users = users;
    }

    public record Day(String date, List<String> times) {}
    public record Appointment(long id, String date, String time, String treatment) {}
    public record Reservation(Appointment visit, String customer, String email) {}
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern(
            "EEEE 'den' d. MMMM yyyy", Locale.forLanguageTag("da-DK"));

    private List<LocalDateTime> slots(LocalDate date, LocalDateTime now) {
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY || date.isBefore(now.toLocalDate())
                || !date.isBefore(now.toLocalDate().plusDays(DAYS))) {
            return List.of();
        }
        var close = date.atTime(date.getDayOfWeek() == DayOfWeek.SATURDAY ? 17 : 18, 30);
        var times = new ArrayList<LocalDateTime>();
        for (var t = date.atTime(10, 0); !t.plusMinutes(MINUTES).isAfter(close); t = t.plusMinutes(MINUTES)) {
            if (t.isAfter(now)) times.add(t);
        }
        return times;
    }

    public List<Day> calendar() {
        var now = LocalDateTime.now(COPENHAGEN);
        var today = now.toLocalDate();
        var end = today.plusDays(DAYS);
        var taken = new HashSet<>(bookings.occupied(now, end.atStartOfDay()));
        return today.datesUntil(end).map(date -> new Day(date.toString(),
                slots(date, now).stream().filter(t -> !taken.contains(t))
                        .map(t -> t.toLocalTime().toString()).toList())).toList();
    }

    public boolean reserve(String username, LocalDateTime start, boolean beard) {
        if (!slots(start.toLocalDate(), LocalDateTime.now(COPENHAGEN)).contains(start)) return false;
        int userId = users.findByUsername(username).orElseThrow().getId();
        // The unique constraint also covers two simultaneous submissions.
        bookings.saveAndFlush(new Booking(userId, start, beard));
        return true;
    }

    @Transactional
    public boolean cancel(long id, String username, boolean admin) {
        int userId = users.findByUsername(username).orElseThrow().getId();
        var now = LocalDateTime.now(COPENHAGEN);
        return bookings.cancel(id, userId, admin, admin ? now.minusMinutes(MINUTES) : now) == 1;
    }

    public List<Appointment> upcoming(String username) {
        int userId = users.findByUsername(username).orElseThrow().getId();
        return bookings.findByUserIdAndStartsAtAfterOrderByStartsAt(userId, LocalDateTime.now(COPENHAGEN))
                .stream().map(b -> appointment(b.getId(), b.getStartsAt(), b.isBeard())).toList();
    }

    public Map<String, List<Reservation>> salonSchedule() {
        var days = new LinkedHashMap<String, List<Reservation>>();
        var cutoff = LocalDateTime.now(COPENHAGEN).minusMinutes(MINUTES);
        for (var row : bookings.reservationsAfter(cutoff)) {
            var visit = appointment(row.getId(), row.getStartsAt(), row.getBeard());
            days.computeIfAbsent(visit.date(), key -> new ArrayList<>())
                    .add(new Reservation(visit, row.getCustomer(), row.getEmail()));
        }
        return days;
    }

    private Appointment appointment(long id, LocalDateTime start, boolean beard) {
        return new Appointment(id, start.format(DATE), start.toLocalTime() + "–" + start.plusMinutes(MINUTES).toLocalTime(),
                beard ? "Herreklip med skæg · 350 kr." : "Herreklip · 300 kr.");
    }
}
