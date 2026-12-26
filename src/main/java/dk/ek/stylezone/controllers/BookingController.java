package dk.ek.stylezone.controllers;

import dk.ek.stylezone.services.BookingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Controller
public class BookingController {
    private final BookingService bookings;

    public BookingController(BookingService bookings) {
        this.bookings = bookings;
    }

    @GetMapping("/booking")
    public String calendar() {
        return "redirect:/#booking";
    }

    @GetMapping("/booking/times")
    public ResponseEntity<List<BookingService.Day>> times() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(bookings.calendar());
    }

    @GetMapping("/booking/login")
    public String resume() {
        return "redirect:/#booking";
    }

    @PostMapping("/booking/{id}/cancel")
    public String cancel(@PathVariable long id, Principal principal, HttpServletRequest request, RedirectAttributes flash) {
        boolean cancelled = bookings.cancel(id, principal.getName(), request.isUserInRole("ADMIN"));
        flash.addFlashAttribute("cancelled", cancelled);
        return "redirect:/account";
    }

    @PostMapping("/booking/reserve")
    public String reserve(Principal principal, @RequestParam String start,
                          @RequestParam(defaultValue = "false") boolean beard, RedirectAttributes flash) {
        try {
            if (bookings.reserve(principal.getName(), LocalDateTime.parse(start), beard)) {
                flash.addFlashAttribute("booked", true);
                return "redirect:/account";
            }
        } catch (DateTimeParseException | DataIntegrityViolationException ex) {
            // Reload the available slots if the time is invalid or was just taken.
        }
        flash.addFlashAttribute("unavailable", true);
        return "redirect:/#booking";
    }
}
