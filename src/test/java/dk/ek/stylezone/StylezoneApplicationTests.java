package dk.ek.stylezone;

import dk.ek.stylezone.services.DashboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "stylezone.admin-id=1",
        "spring.datasource.url=jdbc:h2:mem:stylezone;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@Sql(statements = {
        "DROP TABLE IF EXISTS users", "CREATE TABLE users (id INT AUTO_INCREMENT PRIMARY KEY, username VARCHAR(50), email VARCHAR(100), " +
                "password VARCHAR(100), firstName VARCHAR(50), lastName VARCHAR(50), created_at TIMESTAMP)",
        "INSERT INTO users VALUES (1, 'alex', 'alex@example.org', 'dummy', 'Alex', 'Lee', '2025-01-02 12:00:00')"
})
class StylezoneApplicationTests {
    @Test
    void everyProductHasAPublicDetailPage(@Autowired WebApplicationContext context) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        for (var item : dk.ek.stylezone.models.Product.CATALOG) {
            mvc.perform(get("/shop/{id}", item.id())).andExpect(status().isOk())
                    .andExpect(view().name("product"))
                    .andExpect(content().string(containsString("<h1>" + item.name() + "</h1>")))
                    .andExpect(content().string(containsString(item.usage())));
        }
        mvc.perform(get("/shop/9999")).andExpect(status().isNotFound());
    }

    @Test
    void shopIsPublicAndShowsCatalog(@Autowired WebApplicationContext context) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mvc.perform(get("/shop")).andExpect(status().isOk())
                .andExpect(view().name("shop"))
                .andExpect(content().string(containsString("Matte Clay")))
                .andExpect(content().string(containsString("Conditioner")))
                .andExpect(content().string(containsString("Sortér produkter")));
    }

    @Test
    void bookingFlow(@Autowired WebApplicationContext context,
                     @Autowired dk.ek.stylezone.services.BookingService service,
                     @Autowired JdbcTemplate jdbc) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        var days = service.calendar();
        assertEquals(28, days.size());
        var saturday = days.stream().skip(1).filter(d -> java.time.LocalDate.parse(d.date())
                .getDayOfWeek() == java.time.DayOfWeek.SATURDAY).findFirst().orElseThrow();
        assertEquals(15, saturday.times().size());
        var start = saturday.date() + "T17:00";
        mvc.perform(get("/booking/times")).andExpect(status().isOk())
                .andExpect(content().string(containsString(saturday.date())));
        mvc.perform(post("/booking/reserve").with(csrf()).param("start", start))
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/booking/reserve").with(user("alex")).with(csrf())
                .param("start", saturday.date() + "T17:30")).andExpect(redirectedUrl("/#booking"));
        mvc.perform(post("/booking/reserve").with(user("alex")).with(csrf())
                .param("start", start).param("beard", "true").param("userId", "7"))
                .andExpect(redirectedUrl("/account"));
        mvc.perform(post("/booking/reserve").with(user("alex")).with(csrf())
                .param("start", start)).andExpect(redirectedUrl("/#booking"));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM bookings WHERE user_id=1", Integer.class));
        assertEquals(14, service.calendar().get(days.indexOf(saturday)).times().size());
        mvc.perform(get("/account").with(user("alex"))).andExpect(model().attributeDoesNotExist("schedule"))
                .andExpect(content().string(containsString("17:00–17:30")))
                .andExpect(content().string(containsString("350 kr.")));
        jdbc.update("INSERT INTO users (username) VALUES ('salon')");
        mvc.perform(get("/account").with(user("salon").roles("ADMIN")))
                .andExpect(content().string(containsString("Reserverede tider")))
                .andExpect(content().string(containsString("Alex Lee")))
                .andExpect(content().string(containsString("mailto:alex@example.org")))
                .andExpect(content().string(containsString("17:00–17:30")))
                .andExpect(content().string(containsString("Herreklip med skæg · 350 kr.")));
        mvc.perform(get("/account").with(user("salon")))
                .andExpect(model().attributeDoesNotExist("schedule"))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("alex@example.org"))));

        String cancel = "/booking/" + jdbc.queryForObject("SELECT id FROM bookings WHERE user_id=1", Long.class) + "/cancel";
        mvc.perform(get("/account").with(user("alex"))).andExpect(content().string(containsString(cancel)));
        mvc.perform(get("/account").with(user("salon").roles("ADMIN")))
                .andExpect(content().string(containsString(cancel)));
        mvc.perform(post(cancel).with(user("alex"))).andExpect(status().isForbidden());
        mvc.perform(post(cancel).with(user("salon")).with(csrf()).param("admin", "true"))
                .andExpect(flash().attribute("cancelled", false));
        mvc.perform(post(cancel).with(user("alex")).with(csrf()))
                .andExpect(redirectedUrl("/account")).andExpect(flash().attribute("cancelled", true));
        assertEquals(15, service.calendar().get(days.indexOf(saturday)).times().size());
        mvc.perform(post("/booking/reserve").with(user("alex")).with(csrf()).param("start", start))
                .andExpect(flash().attribute("booked", true));
        mvc.perform(post(cancel).with(user("alex")).with(csrf())).andExpect(flash().attribute("cancelled", false));
        long newId = jdbc.queryForObject("SELECT id FROM bookings WHERE user_id=1", Long.class);
        mvc.perform(post("/booking/{id}/cancel", newId).with(user("salon").roles("ADMIN")).with(csrf()))
                .andExpect(flash().attribute("cancelled", true));
        assertEquals(15, service.calendar().get(days.indexOf(saturday)).times().size());
    }

    @Test
    void registrationFlow(@Autowired WebApplicationContext context, @Autowired JdbcTemplate jdbc) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mvc.perform(get("/login")).andExpect(content().string(containsString("Opret bruger")));
        mvc.perform(get("/register")).andExpect(status().isOk())
                .andExpect(content().string(containsString("_csrf")));
        mvc.perform(post("/register")).andExpect(status().isForbidden());
        mvc.perform(post("/register").with(csrf())).andExpect(model().attributeExists("error"));
        mvc.perform(post("/register").with(csrf()).param("username", "Sofia Lund")
                .param("firstName", "Sofia").param("lastName", "Lund Jensen")
                .param("email", "sofia@stud.example.dk").param("password", "test-password"))
                .andExpect(model().attributeHasFieldErrors("form", "username"))
                .andExpect(content().string(containsString("uden mellemrum eller @")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("Brug mindst 12 tegn"))));
        var request = post("/register").with(csrf()).param("username", "sofia")
                .param("firstName", "Sofia").param("lastName", "Lund Jensen")
                .param("email", "sofia@example.org").param("password", "test-password")
                .param("id", "1").param("admin", "true");
        var registration = mvc.perform(request).andExpect(redirectedUrl("/")).andReturn();
        var newSession = (MockHttpSession) registration.getRequest().getSession(false);
        mvc.perform(get("/").session(newSession)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Log ud")));
        mvc.perform(get("/account").session(newSession))
                .andExpect(content().string(containsString("sofia")));
        assertEquals(1, jdbc.queryForObject(
                "SELECT COUNT(*) FROM users WHERE username='sofia' AND created_at IS NOT NULL", Integer.class));
        mvc.perform(request).andExpect(model().attributeExists("error"));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class));
        var login = mvc.perform(formLogin().user("sofia").password("test-password"))
                .andExpect(redirectedUrl("/account")).andReturn();
        var session = (MockHttpSession) login.getRequest().getSession(false);
        mvc.perform(get("/account").session(session)).andExpect(content().string(containsString("sofia")));
        mvc.perform(get("/dashboard").session(session)).andExpect(status().isForbidden());
    }

    @Test
    void loginFlow(@Autowired WebApplicationContext context, @Autowired JdbcTemplate jdbc,
                   @Autowired PasswordEncoder encoder) throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        jdbc.update("UPDATE users SET password=? WHERE id=1", encoder.encode("test-only"));
        mvc.perform(get("/")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(content().string(containsString("_csrf")));
        mvc.perform(get("/dashboard")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/dashboard").with(user("member"))).andExpect(status().isForbidden());
        mvc.perform(formLogin().user("alex").password("wrong")).andExpect(redirectedUrl("/login?error"));
        var result = mvc.perform(formLogin().user("alex").password("test-only"))
                .andExpect(redirectedUrl("/account")).andReturn();
        var session = (MockHttpSession) result.getRequest().getSession(false);
        mvc.perform(get("/account").session(session)).andExpect(content().string(containsString("Log ud")));
        mvc.perform(get("/dashboard").session(session)).andExpect(content().string(containsString("Alex Lee")));
        mvc.perform(post("/logout").session(session)).andExpect(redirectedUrl("/logout"));
        mvc.perform(get("/logout").session(session)).andExpect(view().name("logout"))
                .andExpect(content().string(containsString("_csrf")));
        mvc.perform(get("/account").session(session)).andExpect(status().isOk());
        mvc.perform(post("/logout").session(session).with(csrf())).andExpect(redirectedUrl("/"));
        mvc.perform(post("/logout").with(csrf().useInvalidToken())).andExpect(redirectedUrl("/logout"));
        mvc.perform(get("/logout")).andExpect(redirectedUrl("/"));
    }

    @Test
    void dashboardReadsUsers(@Autowired DashboardService service) {
        var users = service.getAllUsers();
        assertEquals(1, users.size());
        var user = users.get(0);
        assertEquals("Alex", user.firstName());
        assertEquals("Lee", user.lastName());
        assertEquals(2025, user.createdAt().getYear());
    }

}
