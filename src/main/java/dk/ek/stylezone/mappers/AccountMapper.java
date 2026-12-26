package dk.ek.stylezone.mappers;

import dk.ek.stylezone.dtos.AccountDto;
import org.springframework.security.core.Authentication;

public final class AccountMapper {
    private AccountMapper() {}

    public static AccountDto toDto(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(role -> "ROLE_ADMIN".equals(role.getAuthority()));
        return new AccountDto(authentication.getName(), admin);
    }
}
