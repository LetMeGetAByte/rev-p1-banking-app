package com.lmgbgpatr.service;

import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.lmgbgpatr.dao.UserDAO;
import com.lmgbgpatr.dto.AuthResult;
import com.lmgbgpatr.dto.UserData;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.User;

public class AuthService {
    
    private static final PasswordEncoder encoder =
        PasswordEncoderFactories.createDelegatingPasswordEncoder();

    private static final UserDAO dao = new UserDAO();
    private static final SessionContext state = SessionContext.instance();
    private static final AuthService INSTANCE = new AuthService();

    private AuthService() {}

    public static AuthService instance() {
        return INSTANCE;
    }

    /**
     * Verifies that text is ready to be sent to DAO.
     * <br>
     * Checks that the text is not null, not blank, and does not contain special chars or whitespaces.
     * @param text
     * @return Null if no issue, else String describing the issue.
     */
    private static String verifyText(String text) {
        if (text == null) return "Cannot be null.";

        if (text.isBlank()) return "Cannot be blank.";

        if (!text.equals(text.replaceAll("\\W", ""))) return "Cannot contain special characters.";

        if (!text.equals(text.replaceAll("\\s+", ""))) return "Cannot contain whitespaces.";

        return null;
    }

    private static String verifyPassword(String password) {
        if (password == null) return "Cannot be null.";

        if (password.isBlank()) return "Cannot be blank.";

        return null;
    }

    public boolean isAuthorized() {
        return state.isAuthorized();
    }

    public UserData getUserData() {
        return state.userData();
    }

    public AuthResult setUserData(UserData data) {
        String verUN = verifyText(data.username());
        String verFN = verifyText(data.fname());
        String verLN = verifyText(data.lname());

        if (verUN != null) {
            return new AuthResult("Username", verUN);
        }

        if (verFN != null) {
            return new AuthResult("First name", verFN);
        }

        if (verLN != null) {
            return new AuthResult("Last name", verLN);
        }

        dao.updateDataByID(state.id(), data);

        User user = dao.getByID(state.id());

        state.setUserData(
            new UserData(
                user.username(),
                state.password(),
                user.fname(),
                user.lname()
            )
        );

        return new AuthResult("Profile", "Information saved.");
    }

    public AuthResult register(String username, String password, String fname, String lname) {
        String verUN = verifyText(username);
        String verFN = verifyText(fname);
        String verLN = verifyText(lname);
        String verPass = verifyPassword(password);

        if (verUN != null) {
            return new AuthResult("Username", verUN);
        }

        if (verPass != null) {
            return new AuthResult("Password", verPass);
        }

        if (verFN != null) {
            return new AuthResult("First name", verFN);
        }

        if (verLN != null) {
            return new AuthResult("Last name", verLN);
        }

        User verUser = dao.getByUsername(username);
        if (verUser != null) {
            return new AuthResult("Username", "Already exists.");
        }

        User dummyUser = new User(
            -1,
            username,
            encoder.encode(password),
            fname,
            lname,
            UserLevel.UNAUTHORIZED
        );

        dao.insert(dummyUser);

        verUser = dao.getByUsername(username);
        if (verUser == null) {
            return new AuthResult("Registration", "An unknown error occurred.");
        }

        return new AuthResult("Registration", "Successfully registered. Please login.");
    }

    public AuthResult login(String username, String password) {
        String verUN = verifyText(username);
        String verPass = verifyPassword(password);

        if (verUN != null) {
            return new AuthResult("Username", verUN);
        }

        if (verPass != null) {
            return new AuthResult("Password", verPass);
        }

        User user = dao.getByUsername(username);

        if (user == null || !encoder.matches(password, user.password())) {
            return new AuthResult("Login", "Incorrect username or password.");
        }

        state.setUserData(
            new UserData(
                user.username(),
                user.password(),
                user.fname(),
                user.lname()
            )
        );

        state.setID(user.id());
        state.setLevel(user.level());

        return new AuthResult("Login", String.format("Welcome, %s!", username));
    }

    @Override
    public AuthService clone() throws UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }
}
