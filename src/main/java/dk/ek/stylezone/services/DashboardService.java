package dk.ek.stylezone.services;

import dk.ek.stylezone.models.User;
import dk.ek.stylezone.repositories.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class DashboardService {
    private final UserRepository repo;

    public DashboardService(UserRepository repo) {
        this.repo = repo;
    }

    public Map<Integer, User> getAllUsers(){
        return repo.findAll();
    }
}
