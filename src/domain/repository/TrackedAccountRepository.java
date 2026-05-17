package domain.repository;

import domain.model.TrackedAccount;
import java.util.List;

public interface TrackedAccountRepository {
    TrackedAccount save(TrackedAccount account);
    TrackedAccount insert(TrackedAccount account);
    TrackedAccount update(TrackedAccount account);
    TrackedAccount findById(Long id);
    List<TrackedAccount> findByUserId(Long userId);
    boolean deleteById(Long id);
}