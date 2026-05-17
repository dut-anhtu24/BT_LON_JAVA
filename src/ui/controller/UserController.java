package ui.controller;

import domain.model.User;
import domain.model.TrackedAccount;
import domain.repository.TrackedAccountRepository;
import domain.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import service.dto.UserManagementView;
import service.usecase.RegisterTrackedAccountUseCase;
import service.usecase.RegisterUserUseCase;

public class UserController {
    private final RegisterUserUseCase registerUserUseCase;
    private final RegisterTrackedAccountUseCase registerTrackedAccountUseCase;
    private final UserRepository userRepository;
    private final TrackedAccountRepository trackedAccountRepository;

    public UserController(RegisterUserUseCase registerUserUseCase) {
        this(registerUserUseCase, null, null, null);
    }

    public UserController(
        RegisterUserUseCase registerUserUseCase,
        RegisterTrackedAccountUseCase registerTrackedAccountUseCase,
        UserRepository userRepository,
        TrackedAccountRepository trackedAccountRepository
    ) {
        this.registerUserUseCase = registerUserUseCase;
        this.registerTrackedAccountUseCase = registerTrackedAccountUseCase;
        this.userRepository = userRepository;
        this.trackedAccountRepository = trackedAccountRepository;
    }

    public User registerUser(String displayName) {
        if (registerUserUseCase == null) {
            throw new IllegalStateException("RegisterUserUseCase is not configured.");
        }
        return registerUserUseCase.execute(displayName);
    }

    public TrackedAccount registerTrackedAccount(Long trackedAccountId, String displayName, String platform, String handle, boolean active) {
        if (registerTrackedAccountUseCase == null) {
            throw new IllegalStateException("RegisterTrackedAccountUseCase is not configured.");
        }
        return registerTrackedAccountUseCase.execute(trackedAccountId, displayName, platform, handle, active);
    }

    public List<UserManagementView> listTrackedAccounts() {
        if (userRepository == null || trackedAccountRepository == null) {
            throw new IllegalStateException("UserController is not configured for tracked-account listing.");
        }

        List<UserManagementView> rows = new ArrayList<>();
        for (User user : userRepository.findAll()) {
            if (user == null || user.id() == null) {
                continue;
            }

            List<TrackedAccount> accounts = trackedAccountRepository.findByUserId(user.id());
            if (accounts == null) {
                continue;
            }

            for (TrackedAccount account : accounts) {
                if (account == null) {
                    continue;
                }

                rows.add(new UserManagementView(
                    account.id(),
                    user.id(),
                    user.displayName(),
                    account.platform(),
                    account.handle(),
                    account.isActive()
                ));
            }
        }

        return rows;
    }

    public int deleteTrackedAccounts(List<Long> trackedAccountIds) {
        if (trackedAccountRepository == null) {
            throw new IllegalStateException("UserController is not configured for tracked-account deletion.");
        }

        if (trackedAccountIds == null || trackedAccountIds.isEmpty()) {
            return 0;
        }

        int deleted = 0;
        for (Long id : trackedAccountIds) {
            if (id != null && trackedAccountRepository.deleteById(id)) {
                deleted++;
            }
        }
        return deleted;
    }
}
