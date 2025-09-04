package dao;

import model.User;
import enums.Role;
import util.DatabaseUtil;
import java.sql.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class  UserDAO implements IUserDAO {
    private static final Logger logger = Logger.getLogger(UserDAO.class.getName());

    @Override
    //根據 userId 查詢單一使用者資料
    public User findById(int userId) {
        String sql = "SELECT * FROM users WHERE user_id = ?";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    User user = new User();
                    user.setUserId(rs.getInt("user_id")); //將 DB 欄位轉為 User 物件
                    user.setName(rs.getString("name"));
                    user.setEmail(rs.getString("email"));
                    user.setRole(Role.valueOf(rs.getString("role")));
                    user.setPhone(rs.getString("phone"));
                    user.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    return user;
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "查詢使用者失敗, ID: " + userId, e);
        }
        return null;
    }

    @Override
    //新增一筆使用者資料到 users 資料表中
    public User save(User user) {
        String sql = "INSERT INTO users (name, email, phone, password_hash, role, provider, provider_id) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            //取得自動生成的 user_id
            pstmt.setString(1, user.getName());
            pstmt.setString(2, user.getEmail());
            pstmt.setString(3, user.getPhone());
            pstmt.setString(4, user.getPasswordHash());
            pstmt.setString(5, user.getRole().name());
            pstmt.setString(6, user.getProvider());
            pstmt.setString(7, user.getProviderId());

            int affectedRows = pstmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        user.setUserId(rs.getInt(1));
                        return user;
                    }
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "儲存使用者失敗: " + user.getName(), e);
        }
        return null;
    }

    @Override
    //更新指定使用者的角色
    public boolean updateUserRole(int userId, Role newRole) {
        String sql = "UPDATE users SET role = ? WHERE user_id = ?";
        try (Connection conn = DatabaseUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, newRole.name());
            pstmt.setInt(2, userId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "更新使用者角色失敗, ID: " + userId, e);
        }
        return false;
    }
}
