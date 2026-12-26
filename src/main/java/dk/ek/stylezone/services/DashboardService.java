package dk.ek.stylezone.services;

import dk.ek.stylezone.dtos.UserDto;
import dk.ek.stylezone.mappers.UserMapper;
import dk.ek.stylezone.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DashboardService {
    private final UserRepository repo;

    public DashboardService(UserRepository repo) {
        this.repo = repo;
    }

    public List<UserDto> getAllUsers() {
        return repo.findAll().stream().map(UserMapper::toDto).toList();
    }
}
