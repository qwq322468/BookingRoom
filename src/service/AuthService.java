package service;

import dao.IUserDAO;
import model.User;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

//管理使用者註冊
public class AuthService implements IAuthService {

    private final IUserDAO userDAO;

    public AuthService(IUserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    //註冊本地帳號
    public User registerLocalUser(String name, String email, String phone, String password) throws Exception {
        User user = new User(name, email, phone);
        String passwordHash = hashPassword(password);
        user.setPasswordHash(passwordHash);
        user.setProvider("local");

        System.out.printf("    註冊本地使用者: %s, Email: %s%n", name, email);
        User savedUser = userDAO.save(user);
        if (savedUser == null) {
            throw new Exception("使用者儲存失敗，請檢查日誌以獲取詳細資訊。");
        }
        return savedUser;
    }
    /**
     * 一個私有的輔助方法，用於將傳入的密碼字串進行 SHA-256 雜湊運算。
     * @param password 原始密碼。
     * @return 經過雜湊運算後的十六進位字串。
     * @throws NoSuchAlgorithmException 如果系統不支援 SHA-256 演算法。
     */
    private String hashPassword(String password) throws NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] messageDigest = md.digest(password.getBytes());

        // 將 byte 陣列轉為十六進位字串（每個 byte 補足兩位）
        StringBuilder sb = new StringBuilder();
        for (byte b : messageDigest) {
            sb.append(String.format("%02x", b));
        }

        return sb.toString();
    }



    @Override
    //註冊來自社群平台第三方帳號
    public User registerSocialUser(String name, String email, String provider, String providerId) throws Exception {
        User user = new User(name, email, null);
        user.setProvider(provider);
        user.setProviderId(providerId);

        System.out.printf("    註冊社群使用者: %s, Provider: %s%n", name, provider);
        User savedUser = userDAO.save(user);
        if (savedUser == null) {
            throw new Exception("使用者儲存失敗，請檢查日誌以獲取詳細資訊。");
        }
        return savedUser;
    }
}
