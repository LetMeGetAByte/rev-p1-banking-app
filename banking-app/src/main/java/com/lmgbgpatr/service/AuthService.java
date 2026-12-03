package com.lmgbgpatr.service;

import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.lmgbgpatr.dao.UserDAO;
import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.dto.UserData;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.User;

public class AuthService {

    private final UserDAO dao;
    private final SessionContext state;
    private final PasswordEncoder encoder;

    // package-private so tests can inject mocks
    AuthService(UserDAO dao, SessionContext state, PasswordEncoder encoder) {
        this.dao = dao;
        this.state = state;
        this.encoder = encoder;
    }

    // lazy holder: real dependencies are only created on first real use
    private static final class Holder {
        static final AuthService INSTANCE = new AuthService(
                new UserDAO(),
                SessionContext.instance(),
                PasswordEncoderFactories.createDelegatingPasswordEncoder());
    }

    public static AuthService instance() {
        return Holder.INSTANCE;
    }

    private static String normalizeName(String name) {
        StringBuilder sb = new StringBuilder(name.toLowerCase());
        sb.replace(0, 1, sb.substring(0, 1).toUpperCase());
        return sb.toString();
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

        if (!text.equals(text.replaceAll("\\s+", ""))) return "Cannot contain whitespaces.";

        if (!text.equals(text.replaceAll("\\W", ""))) return "Cannot contain special characters.";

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

    public boolean isEmployee() {
        return state.isEmployee();
    }

    public int getUserID() {
        return state.id();
    }

    public UserData getUserData() {
        return state.userData();
    }

    public ServiceResult setUserData(UserData data) {
        if (!Boolean.TRUE.equals(state.isAuthorized())) {
            return new ServiceResult("Profile", "You must be logged in to update your profile.", false);
        }

        if (data == null) {
            return new ServiceResult("Profile", "User data cannot be null.", false);
        }

        String verUN = verifyText(data.username());
        String verFN = verifyText(data.fname());
        String verLN = verifyText(data.lname());

        if (verUN != null) {
            return new ServiceResult("Username", verUN, false);
        }

        if (verFN != null) {
            verFN = verFN.substring(0, 1).toUpperCase() + verFN.substring(1);
            return new ServiceResult("First name", verFN, false);
        }

        if (verLN != null) {
            verLN = verLN.substring(0, 1).toUpperCase() + verLN.substring(1);
            return new ServiceResult("Last name", verLN, false);
        }

        UserData normalized = new UserData(
            data.username(),
            data.password(),
            normalizeName(data.fname()),
            normalizeName(data.lname())
        );

        boolean status = dao.updateDataByID(state.id(), normalized);

        if (status) {
            state.setUserData(
                new UserData(
                    normalized.username(),
                    state.password(),
                    normalized.fname(),
                    normalized.lname()
                )
            );
            return new ServiceResult("Profile", "Information saved.", status);
        }
        return new ServiceResult(
            "Profile",
            "An unknown error occured while trying to save your information. Please try again later.",
            status);
    }

    public ServiceResult register(String username, String password, String fname, String lname) {
        String verUN = verifyText(username);
        String verFN = verifyText(fname);
        String verLN = verifyText(lname);
        String verPass = verifyPassword(password);

        if (verUN != null) {
            return new ServiceResult("Username", verUN, false);
        }

        if (verPass != null) {
            return new ServiceResult("Password", verPass, false);
        }

        if (verFN != null) {
            return new ServiceResult("First name", verFN, false);
        }

        if (verLN != null) {
            return new ServiceResult("Last name", verLN, false);
        }

        User verUser = dao.getByUsername(username);
        if (verUser != null) {
            return new ServiceResult("Username", "Already exists.", false);
        }

        User dummyUser = new User(
            -1,
            username,
            encoder.encode(password),
            normalizeName(fname),
            normalizeName(lname),
            UserLevel.UNAUTHORIZED
        );

        dao.insert(dummyUser);

        verUser = dao.getByUsername(username);
        if (verUser == null) {
            return new ServiceResult("Registration", "An unknown error occurred.", false);
        }

        return new ServiceResult("Registration", "Successfully registered. Please login.", true);
    }

    public ServiceResult login(String username, String password) {
        String verUN = verifyText(username);
        String verPass = verifyPassword(password);

        if (verUN != null) {
            return new ServiceResult("Username", verUN, false);
        }

        if (verPass != null) {
            return new ServiceResult("Password", verPass, false);
        }

        User user = dao.getByUsername(username);

        if (user == null || !encoder.matches(password, user.password())) {
            return new ServiceResult("Login", "Incorrect username or password.", false);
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

        return new ServiceResult("Login", String.format("Welcome, %s!", username), true);
    }
}
