package com.lmgbgpatr.service;

import com.lmgbgpatr.dto.UserData;
import com.lmgbgpatr.dto.UserLevel;

public class SessionContext {

    private static final SessionContext INSTANCE = new SessionContext();

    private UserData userData;
    private int id = -1;
    private UserLevel level = UserLevel.UNAUTHORIZED;

    public static SessionContext instance() {
        return INSTANCE;
    }

    public void setUserData(UserData userData) {
        this.userData = userData;
    }

    public void setID(int id) {
        this.id = id;
    }

    public void setLevel(UserLevel level) {
        this.level = level;
    }

    public UserData userData() {
        return userData;
    }

    public int id() {
        return id;
    }

    public String username() {
        return userData.username();
    }

    public String password() {
        return userData.password();
    }

    public String fname() {
        return userData.fname();
    }

    public String lname() {
        return userData.lname();
    }

    public Integer hash() {
        return userData.hashCode();
    }

    public Boolean isAuthorized() {
        return !level.equals(UserLevel.UNAUTHORIZED);
    }

    public boolean isEmployee() {
        return level.equals(UserLevel.EMPLOYEE);
    }

    public UserLevel level() {
        return level;
    }

    @Override 
    public SessionContext clone() throws UnsupportedOperationException {
        throw new UnsupportedOperationException();
    }
}
