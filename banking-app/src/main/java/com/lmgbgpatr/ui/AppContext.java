package com.lmgbgpatr.ui;

import com.lmgbgpatr.service.AuthService;
import com.lmgbgpatr.service.QueryService;
import com.lmgbgpatr.service.SessionContext;
import com.lmgbgpatr.service.TransactionService;
import com.lmgbgpatr.ui.states.AppState;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

public interface AppContext {

    AppState state();
    AuthService authService();
    TransactionService txService();
    QueryService queryService();
    void postNotify(NotifyState state);
    void registerID(ViewState state, String id);
    void focus(String id);
    ViewState peekView();
    void pushView(ViewState state);
    void popView();
    void clearView();
    void quit();
}
