package dk.ek.stylezone.dtos;

import java.time.LocalDateTime;

public record UserDto(int id, String username, String email, String firstName,
                      String lastName, LocalDateTime createdAt) {
}
