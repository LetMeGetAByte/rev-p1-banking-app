package com.lmgbgpatr.ui;

import com.lmgbgpatr.service.AccountService;
import com.lmgbgpatr.service.AuthService;
import com.lmgbgpatr.service.LogService;
import com.lmgbgpatr.service.NoteService;
import com.lmgbgpatr.service.QueryService;
import com.lmgbgpatr.service.TransactionService;
import com.lmgbgpatr.ui.states.AppState;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.QueryCache;
import com.lmgbgpatr.ui.states.ViewState;

public interface AppContext {

    AppState state();
    AuthService authService();
    TransactionService txService();
    AccountService accountService();
    QueryService queryService();
    NoteService noteService();
    LogService logService();
    QueryCache cache();
    void setSelectedAccountID(int id);
    int getSelectedAccountID();
    void setSelectedUserID(int id);
    int getSelectedUserID();
    void postNotify(NotifyState state);
    void registerID(ViewState state, String id);
    void focus(String id);
    void focusTop();
    boolean isFocused(String id);
    ViewState peekView();
    void pushView(ViewState state);
    void popView();
    void clearView();
    void quit();
}
