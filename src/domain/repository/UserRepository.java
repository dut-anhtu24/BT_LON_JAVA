package domain.repository;

import domain.model.User;

import java.util.List;

public interface UserRepository {
    User save(User user);
    User insert(User user);
    User update(User user);
    List<User> findAll();
    User findById(Long id);
}
