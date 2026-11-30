package com.lmgbgpatr.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

import com.lmgbgpatr.dto.RetrievalRequest;
import com.lmgbgpatr.dto.RetrievalResult;
import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.service.handlers.RegistrationHandler;
import com.lmgbgpatr.service.handlers.TransactionHandler;
import com.lmgbgpatr.ui.states.AppState;
import com.lmgbgpatr.ui.states.NotifyState;

@Deprecated
public class Bridge {

    @Deprecated
    @FunctionalInterface
    public interface LoginHandler extends Function<Integer, UserLevel> {}

    @Deprecated
    @FunctionalInterface
    public interface RetrievalHandler extends BiFunction<Integer, RetrievalRequest, RetrievalResult<?>> {}

    private final UserState user = UserState.instance();

    private AppState state;
    private LoginHandler loginHandler;
    private RegistrationHandler registrationHandler;
    private TransactionHandler transactionHandler;
    private RetrievalHandler retrievalHandler;

    @Deprecated
    public Bridge() {}

    @Deprecated
    public Bridge(AppState state) {
        this.state = state;
    }

    @Deprecated
    public void setState(AppState state) {
        this.state = state;
    }

    @Deprecated
    public void setLoginHandler(LoginHandler loginHandler) {
        this.loginHandler = loginHandler;
    }

    @Deprecated
    public void setRegisterHandler(RegistrationHandler registrationHandler) {
        this.registrationHandler = registrationHandler;
    }

    @Deprecated
    public void setTransactionHandler(TransactionHandler transactionHandler) {
        this.transactionHandler = transactionHandler;
    }

    @Deprecated
    public void setRetrievalHandler(RetrievalHandler retrievalHandler) {
        this.retrievalHandler = retrievalHandler;
    }

    @Deprecated
    public void notify(String title, String message, Boolean isError) {
        state.put("notify", NotifyState.class, new NotifyState(title, message, isError));
    }

    @Deprecated
    public void handleLogin() {
        UserLevel userLevel = loginHandler.apply(user.hash());

        if (userLevel.compareTo(UserLevel.CUSTOMER) < 0) {
            notify("Login Failed", "Incorrect username or password.", false);
        } else {
            user.setLevel(userLevel);
        }
    }

    @Deprecated
    public void handleRegistration() {
        UserLevel userLevel = registrationHandler.apply(user.username(), user.fname(), user.lname(), user.hash());

        if (userLevel.compareTo(UserLevel.CUSTOMER) < 0) {
            notify("Registration Failed", "An unknown error occured.", false);
        } else {
            notify("Registration Successful", "Please login to access your account.", false);
        }
    }

    @Deprecated
    public void handleTransaction(Integer var1, Integer var2, Double var3) {
        Integer id = transactionHandler.apply(var1, var2, var3);
    }

    @Deprecated
    public RetrievalResult<?> handleRetrieval(RetrievalRequest request) {
        return retrievalHandler.apply(user.hash(), request);
    }
}
