package com.lmgbgpatr.service;

import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.lmgbgpatr.dao.UserDAO;
import com.lmgbgpatr.dto.UserData;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.User;

public class AuthService {

    public record AuthResult(String subject, String desc) {}
    
    private static final PasswordEncoder encoder =
        PasswordEncoderFactories.createDelegatingPasswordEncoder();

    private static final UserDAO dao = new UserDAO();
    private static final SessionContext state = SessionContext.instance();
    private static final AuthService INSTANCE = new AuthService();

    private AuthService() {}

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

        if (!text.equals(text.replaceAll("\\S+", ""))) return "Cannot contain whitespaces.";

        return null;
    }

    public AuthResult register(String username, String password, String fname, String lname) {
        String verUN = verifyText(username);
        String verFN = verifyText(fname);
        String verLN = verifyText(lname);

        if (verUN != null) {
            return new AuthResult("Username", verUN);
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

        return null;
    }

    public AuthResult login(String username, String password) {
        String verUN = verifyText(username);

        if (verUN != null) {
            return new AuthResult("Username", verUN);
        }

        User user = dao.getByUsername(username);

        if (!encoder.matches(password, user.password())) {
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

        return null;
    }

    public AuthService instance() {
        return INSTANCE;
    }

    @Override
    public AuthService clone() throws UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }
}
