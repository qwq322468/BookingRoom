package service;

import model.User;

public interface IAuthService {
    User registerLocalUser(String name, String email, String phone, String password) throws Exception;
    User registerSocialUser(String name, String email, String provider, String providerId) throws Exception;
}
