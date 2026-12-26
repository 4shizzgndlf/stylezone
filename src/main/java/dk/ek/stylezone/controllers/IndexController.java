package dk.ek.stylezone.controllers;

import dk.ek.stylezone.models.Product;
import dk.ek.stylezone.dtos.AdminOrderDto;
import dk.ek.stylezone.repositories.ShopOrderRepository;
import dk.ek.stylezone.services.PurchaseService;
import org.springframework.web.bind.annotation.PathVariable;
import dk.ek.stylezone.services.BookingService;
import dk.ek.stylezone.mappers.AccountMapper;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.servlet.ModelAndView;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ModelAttribute;

@Controller
public class IndexController {
    private final BookingService bookings;

    private final PurchaseService purchases;

    private final ShopOrderRepository orders;

    public IndexController(BookingService bookings, PurchaseService purchases, ShopOrderRepository orders) {
        this.bookings = bookings;
        this.purchases = purchases;
        this.orders = orders;
    }

    @ModelAttribute("adminView")
    public boolean adminView(HttpServletRequest request) {
        return request.isUserInRole("ADMIN");
    }

    @ModelAttribute("signedIn")
    public boolean signedIn(HttpServletRequest request) {
        return request.getUserPrincipal() != null;
    }

    @ModelAttribute("catalog")
    public java.util.List<Product> catalog() {
        return Product.CATALOG;
    }

    @GetMapping("/checkout")
    public String checkout() {
        return "checkout";
    }

    @GetMapping("/shop")
    public String shop() {
        return "shop";
    }

    @GetMapping("/shop/{id}")
    public ModelAndView product(@PathVariable int id) {
        var item = Product.CATALOG.stream().filter(product -> product.id() == id).findFirst()
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND));
        var related = Product.CATALOG.stream().filter(product -> product.id() != id)
                .sorted(java.util.Comparator.comparing((Product p) -> !p.category().equals(item.category())))
                .limit(4).toList();
        return new ModelAndView("product", "item", item).addObject("catalog", related);
    }

    @GetMapping("/logout")
    public ModelAndView confirmLogout(Authentication authentication) {
        if (authentication == null) return new ModelAndView("redirect:/");
        return new ModelAndView("logout", "username", authentication.getName());
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/account")
    public ModelAndView account(Authentication authentication) {
        var account = AccountMapper.toDto(authentication);
        var page = new ModelAndView("account", "account", account)
                .addObject("purchases", purchases.history(authentication.getName()))
                .addObject("appointments", bookings.upcoming(authentication.getName()));
        if (account.admin()) {
            page.addObject("schedule", bookings.salonSchedule());
            page.addObject("allOrders", orders.adminOrders(purchases.userId(account.username()))
                    .stream().map(AdminOrderDto::from).toList());
        }
        return page;
    }

    @GetMapping("/account/orders/{number}")
    public ModelAndView order(Authentication authentication, @PathVariable long number) {
        return new ModelAndView("receipt", "receipt", purchases.receipt(authentication.getName(), number));
    }

    @GetMapping("/")
    public ModelAndView index() {
        ModelAndView mav = new ModelAndView("index");
        return mav;
    }
}
