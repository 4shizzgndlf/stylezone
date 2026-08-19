package dk.ek.stylezone.services;

import dk.ek.stylezone.repositories.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class IndexService {
    private final UserRepository repo;

    public IndexService(UserRepository repo) {
        this.repo = repo;
    }
}
