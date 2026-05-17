package service.usecase;

import domain.model.User;
import domain.repository.UserRepository;
import java.time.Instant;

public class RegisterUserUseCase {
    private final UserRepository userRepository;

    public RegisterUserUseCase(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User execute(String displayName) {
        Instant now = Instant.now();
        User user = new User(null, displayName, now, now);
        return userRepository.save(user);
    }
}
