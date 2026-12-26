package dk.ek.stylezone.services;

import dk.ek.stylezone.config.InitData;
import dk.ek.stylezone.dtos.RegistrationDto;
import dk.ek.stylezone.mappers.UserMapper;
import dk.ek.stylezone.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrationService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final InitData initData;
    private final String adminName;

    public RegistrationService(UserRepository users, PasswordEncoder encoder, InitData initData,
                               @Value("${stylezone.admin.username}") String adminName) {
        this.users = users;
        this.encoder = encoder;
        this.initData = initData;
        this.adminName = adminName;
    }

    @Transactional
    public void register(RegistrationDto form) {
        if (adminName.equalsIgnoreCase(form.username())
                || users.existsByUsernameIgnoreCaseOrEmailIgnoreCase(form.username(), form.email())) {
            throw new UnavailableAccount();
        }
        var user = users.saveAndFlush(UserMapper.toEntity(form, encoder.encode(form.password())));
        if (initData.isAdmin(user.getId())) {
            throw new UnavailableAccount();
        }
    }

    public static class UnavailableAccount extends RuntimeException {}
}
