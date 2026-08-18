package dk.ek.stylezone.controllers;

import dk.ek.stylezone.models.User;
import dk.ek.stylezone.services.DashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.ModelAndView;

import java.util.Map;

@Controller
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping("/dashboard")
    public ModelAndView dashboard() {
        ModelAndView mav = new ModelAndView("dashboard");

        Map<Integer, User> users = service.getAllUsers();

        mav.addObject("users", users.values());
        return mav;
    }
}
