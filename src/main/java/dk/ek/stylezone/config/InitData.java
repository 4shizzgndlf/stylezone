package dk.ek.stylezone.config;

import dk.ek.stylezone.models.User;
import dk.ek.stylezone.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class InitData implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String username;
    private final String password;
    private final String email;
    private volatile int adminId;

    public InitData(UserRepository users, PasswordEncoder encoder,
                    @Value("${stylezone.admin-id}") int adminId,
                    @Value("${stylezone.admin.username}") String username,
                    @Value("${stylezone.admin.password}") String password,
                    @Value("${stylezone.admin.email}") String email) {
        this.users = users;
        this.encoder = encoder;
        this.adminId = adminId;
        this.username = username;
        this.password = password;
        this.email = email;
    }

    @Override
    public void run(String... args) {
        if (adminId > 0 || password.isBlank()) {
            return;
        }

        var existing = users.findByUsername(username);
        if (existing.isPresent()) {
            // A matching username alone must never grant administrator access.
            User user = existing.get();
            if (encoder.matches(password, user.getPassword())) {
                adminId = user.getId();
            }
            return;
        }

        User admin = new User();
        admin.setUsername(username);
        admin.setEmail(email);
        admin.setFirstName("Stylezone");
        admin.setLastName("Admin");
        admin.setPassword(encoder.encode(password));
        adminId = users.saveAndFlush(admin).getId();
    }

    public boolean isAdmin(int userId) {
        return adminId > 0 && userId == adminId;
    }
}
