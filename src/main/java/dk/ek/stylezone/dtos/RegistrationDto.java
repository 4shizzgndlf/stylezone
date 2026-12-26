package dk.ek.stylezone.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegistrationDto(
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @NotBlank @Pattern(regexp = "[\\p{L}\\p{N}_.-]{3,50}") String username,
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 12, max = 72) String password) {

    @Override
    public String toString() {
        return "RegistrationDto[redacted]";
    }
}
