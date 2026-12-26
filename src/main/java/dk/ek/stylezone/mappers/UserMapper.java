package dk.ek.stylezone.mappers;

import dk.ek.stylezone.dtos.RegistrationDto;
import dk.ek.stylezone.dtos.UserDto;
import dk.ek.stylezone.models.User;

public final class UserMapper {
    private UserMapper() {}

    public static User toEntity(RegistrationDto form, String passwordHash) {
        User user = new User();
        user.setFirstName(form.firstName().strip());
        user.setLastName(form.lastName().strip());
        user.setUsername(form.username());
        user.setEmail(form.email());
        user.setPassword(passwordHash);
        return user;
    }

    public static UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getUsername(), user.getEmail(),
                user.getFirstName(), user.getLastName(), user.getCreatedAt());
    }
}
