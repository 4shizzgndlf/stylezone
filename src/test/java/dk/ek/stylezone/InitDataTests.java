package dk.ek.stylezone;

import dk.ek.stylezone.config.InitData;
import dk.ek.stylezone.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:seed;MODE=MySQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "stylezone.admin-id=0",
        "stylezone.admin.username=Admin",
        "stylezone.admin.password=test-only",
        "stylezone.admin.email=admin@example.com"
})
class InitDataTests {
    @Test
    void seedsOnceAndChecksOwnershipOnRestart(@Autowired UserRepository users,
            @Autowired PasswordEncoder encoder, @Autowired UserDetailsService login) {
        var admin = users.findByUsername("Admin").orElseThrow();
        assertTrue(encoder.matches("test-only", admin.getPassword()));
        assertTrue(login.loadUserByUsername("Admin").getAuthorities().stream()
                .anyMatch(role -> "ROLE_ADMIN".equals(role.getAuthority())));

        var restart = new InitData(users, encoder, 0, "Admin", "test-only", admin.getEmail());
        restart.run();
        assertTrue(restart.isAdmin(admin.getId()));

        var mismatch = new InitData(users, encoder, 0, "Admin", "wrong", admin.getEmail());
        mismatch.run();
        assertFalse(mismatch.isAdmin(admin.getId()));
        assertEquals(1, users.count());
        assertEquals(admin.getPassword(), users.findById(admin.getId()).orElseThrow().getPassword());
    }
}
