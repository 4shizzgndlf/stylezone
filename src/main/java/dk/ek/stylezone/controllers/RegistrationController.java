package dk.ek.stylezone.controllers;

import dk.ek.stylezone.dtos.RegistrationDto;
import dk.ek.stylezone.services.RegistrationService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/register")
public class RegistrationController {
    private final RegistrationService service;

    public RegistrationController(RegistrationService service) {
        this.service = service;
    }

    @ModelAttribute("signedIn")
    public boolean signedIn() {
        return false;
    }

    @GetMapping
    public String form(@ModelAttribute("form") RegistrationDto form) {
        return "register";
    }

    @PostMapping
    public String register(@Valid @ModelAttribute("form") RegistrationDto form,
                           BindingResult errors, Model model, HttpServletRequest request) {
        if (form.password() != null && form.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            errors.rejectValue("password", "tooLong", "Adgangskoden må højst fylde 72 byte.");
        }
        if (errors.hasErrors()) {
            model.addAttribute("error", "Ret de markerede felter, og indtast adgangskoden igen.");
            return "register";
        }
        try {
            service.register(form);
        } catch (RegistrationService.UnavailableAccount ex) {
            model.addAttribute("error", "Brugernavnet eller e-mailadressen er ikke ledig.");
            return "register";
        } catch (DataIntegrityViolationException ex) {
            model.addAttribute("error", "Brugeren kunne ikke gemmes. Tjek dine oplysninger, og prøv igen.");
            return "register";
        }
        try {
            request.login(form.username(), form.password());
        } catch (ServletException ex) {
            return "redirect:/login?registered";
        }
        return "redirect:/";
    }
}
