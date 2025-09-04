package dao;

import model.User;
import enums.Role;

public interface IUserDAO {
    User findById(int userId);
    User save(User user);
    boolean updateUserRole(int userId, Role newRole);
}
