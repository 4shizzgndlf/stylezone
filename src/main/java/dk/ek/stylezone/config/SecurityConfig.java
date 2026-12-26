package dk.ek.stylezone.config;

import dk.ek.stylezone.repositories.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;

@Configuration
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        var denied = new AccessDeniedHandlerImpl();
        return http
                .exceptionHandling(errors -> errors.accessDeniedHandler((request, response, ex) -> {
                    if (ex instanceof CsrfException && "POST".equals(request.getMethod())
                            && request.getRequestURI().equals(request.getContextPath() + "/logout")) {
                        // Recheck the current session without acting on a stale form.
                        response.sendRedirect(request.getContextPath() + "/logout");
                        return;
                    }
                    denied.handle(request, response, ex);
                }))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/stripe/webhook"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/stripe/webhook").permitAll()
                        .requestMatchers("/", "/logout", "/css/**", "/js/**", "/images/**", "/error",
                                "/priser", "/booking", "/booking/times", "/shop", "/shop/*", "/galleri", "/om-os", "/kontakt").permitAll()
                        .requestMatchers("/register").anonymous()
                        .requestMatchers("/dashboard", "/dashboard/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").defaultSuccessUrl("/account").permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/").permitAll())
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService userDetailsService(UserRepository users, InitData initData) {
        return username -> {
            var user = users.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
            boolean admin = initData.isAdmin(user.getId());
            return User.withUsername(user.getUsername())
                    .password(user.getPassword())
                    .roles(admin ? "ADMIN" : "USER")
                    .build();
        };
    }
}
