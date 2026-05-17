package service.usecase;

import domain.model.TrackedAccount;
import domain.model.User;
import domain.repository.TrackedAccountRepository;
import domain.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

public class RegisterTrackedAccountUseCase {
    private final UserRepository userRepository;
    private final TrackedAccountRepository trackedAccountRepository;

    public RegisterTrackedAccountUseCase(UserRepository userRepository, TrackedAccountRepository trackedAccountRepository) {
        this.userRepository = userRepository;
        this.trackedAccountRepository = trackedAccountRepository;
    }

    public TrackedAccount execute(Long trackedAccountId, String displayName, String platform, String handle, boolean active) {
        String normalizedDisplayName = normalizeDisplayName(displayName, handle);
        String normalizedPlatform = normalizePlatform(platform);
        String normalizedHandle = requireNonBlank(handle, "Handle không được để trống.");

        TrackedAccount existingAccount = trackedAccountId == null
            ? findExistingAccount(normalizedPlatform, normalizedHandle)
            : trackedAccountRepository.findById(trackedAccountId);
        User owner = resolveOrCreateUser(normalizedDisplayName, existingAccount == null ? null : existingAccount.userId());
        Long accountId = trackedAccountId != null ? trackedAccountId : (existingAccount == null ? null : existingAccount.id());

        Instant now = Instant.now();
        TrackedAccount account = new TrackedAccount(
            accountId,
            owner.id(),
            normalizedPlatform,
            normalizedHandle,
            active,
            existingAccount != null && existingAccount.createdAt() != null ? existingAccount.createdAt() : now,
            now
        );

        return trackedAccountRepository.save(account);
    }

    private TrackedAccount findExistingAccount(String platform, String handle) {
        List<User> users = userRepository.findAll();
        for (User user : users) {
            if (user == null || user.id() == null) {
                continue;
            }

            List<TrackedAccount> trackedAccounts = trackedAccountRepository.findByUserId(user.id());
            if (trackedAccounts == null) {
                continue;
            }

            for (TrackedAccount account : trackedAccounts) {
                if (account == null) {
                    continue;
                }

                if (samePlatform(account.platform(), platform) && sameHandle(account.handle(), handle)) {
                    return account;
                }
            }
        }
        return null;
    }

    private User resolveOrCreateUser(String displayName, Long preferredUserId) {
        if (preferredUserId != null) {
            User existing = userRepository.findById(preferredUserId);
            if (existing != null) {
                User updated = new User(existing.id(), displayName, existing.createdAt(), Instant.now());
                return userRepository.save(updated);
            }
        }

        List<User> existingUsers = userRepository.findAll();
        for (User user : existingUsers) {
            if (user != null && user.displayName() != null && user.displayName().equalsIgnoreCase(displayName)) {
                User updated = new User(user.id(), displayName, user.createdAt(), Instant.now());
                return userRepository.save(updated);
            }
        }

        Instant now = Instant.now();
        return userRepository.save(new User(null, displayName, now, now));
    }

    private String normalizeDisplayName(String displayName, String handle) {
        String candidate = displayName == null || displayName.isBlank() ? handle : displayName.trim();
        return requireNonBlank(candidate, "Tên hiển thị không được để trống.");
    }

    private String normalizePlatform(String platform) {
        String value = requireNonBlank(platform, "Nền tảng không được để trống.");
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if ("CODEFORCES".equals(normalized) || "CF".equals(normalized)) {
            return "Codeforces";
        }
        if ("VJUDGE".equals(normalized) || "VJ".equals(normalized)) {
            return "Vjudge";
        }
        return value.trim();
    }

    private boolean samePlatform(String left, String right) {
        if (left == null || right == null) {
            return false;
        }

        return normalizePlatform(left).equalsIgnoreCase(normalizePlatform(right));
    }

    private boolean sameHandle(String left, String right) {
        if (left == null || right == null) {
            return false;
        }

        return left.trim().equalsIgnoreCase(right.trim());
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}