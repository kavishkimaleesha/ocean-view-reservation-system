package com.oceanview.app.service;

import com.oceanview.app.dao.UserDao;
import com.oceanview.app.model.User;

public class AuthService {
    private final UserDao userDao = new UserDao();

    public User login(String username, String password) throws Exception {
        User u = userDao.findByUsername(username);
        if (u == null) return null;
        if (!u.getPassword().equals(password)) return null;
        return u;
    }

    /**
     * Auto-approved guest registration.
     * @return null if success, otherwise an error message.
     */
    public String registerGuest(String username, String email, String password) throws Exception {
        username = username == null ? "" : username.trim();
        email = email == null ? "" : email.trim();
        password = password == null ? "" : password;

        if (username.isEmpty() || email.isEmpty() || password.isEmpty()) return "All fields are required";
        if (username.length() < 3) return "Username must be at least 3 characters";
        if (!email.contains("@") || !email.contains(".")) return "Please enter a valid email";
        if (password.length() < 4) return "Password must be at least 4 characters";

        if (userDao.usernameExists(username)) return "Username already exists";
        if (userDao.emailExists(email)) return "Email already exists";

        userDao.createGuest(username, email, password);
        return null;
    }
}
