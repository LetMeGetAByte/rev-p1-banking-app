package com.lmgbgpatr.ui;

import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.stack;

import com.lmgbgpatr.service.AccountService;
import com.lmgbgpatr.service.AuthService;
import com.lmgbgpatr.service.LogService;
import com.lmgbgpatr.service.NoteService;
import com.lmgbgpatr.service.QueryService;
import com.lmgbgpatr.service.TransactionService;
import com.lmgbgpatr.ui.states.AppState;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.QueryCache;
import com.lmgbgpatr.ui.states.ViewStack;
import com.lmgbgpatr.ui.states.ViewState;
import dev.tamboui.toolkit.app.ToolkitApp;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;

public class App extends ToolkitApp implements AppContext {
    
    private final AppState state = new AppState();
    
    private final AuthService authService = AuthService.instance();
    private final TransactionService txService = TransactionService.instance();
    private final AccountService accountService = AccountService.instance();
    private final QueryService queryService = QueryService.instance();
    private final NoteService noteService = NoteService.instance();
    private final LogService logService = LogService.instance();
    private final QueryCache cache = QueryCache.instance();

    private ViewStack viewStack;

    public App(String title) {
        state.put("title", String.class, title);
        state.put("needsRefresh", Boolean.class, true);

        setSelectedAccountID(-1);
        setSelectedUserID(-1);

        Renderable.setApp(this);
    }

    public App() {
        this("Revature Banking App");
    }

    public AppState state() {
        return state;
    }

    public AuthService authService() {
        return authService;
    }

    public TransactionService txService() {
        return txService;
    }

    public AccountService accountService() {
        return accountService;
    }

    public QueryService queryService() {
        return queryService;
    }

    public NoteService noteService() {
        return noteService;
    }

    public LogService logService() {
        return logService;
    }

    public QueryCache cache() {
        return cache;
    }

    public void setSelectedAccountID(int id) {
        state.put("selectedAccount", Integer.class, id);
    }
    
    public int getSelectedAccountID() {
        return state.get("selectedAccount", Integer.class);
    }

    public void setSelectedUserID(int id) {
        state.put("selectedUser", Integer.class, id);
    }
    
    public int getSelectedUserID() {
        return state.get("selectedUser", Integer.class);
    }

    public void postNotify(NotifyState state) {
        this.state.put("notify", NotifyState.class, state);
    }

    public void registerID(ViewState state, String id) {
        viewStack.registerID(state, id);
    }

    public void focus(String id) {
        viewStack.focus(id);
    }

    public void focusTop() {
        viewStack.focusTop();
    }

    public boolean isFocused(String id) {
        return viewStack != null && viewStack.isFocused(id);
    }

    public ViewState peekView() {
        return viewStack.peek();
    }

    public void pushView(ViewState state) {
        viewStack.push(state);
    }

    public void popView() {
        viewStack.pop();
    }

    public void clearView() {
        viewStack.clear();
    }

    @Override
    protected void onStart() {
        viewStack = new ViewStack(runner());
        runner().eventRouter().addGlobalHandler(event -> {
            if (event instanceof KeyEvent keyEvent && keyEvent.isKey(KeyCode.F3)) {
                viewStack.focusTop();
                return EventResult.HANDLED;
            }
            return EventResult.UNHANDLED;
        });
    }

    private void pollNotify() {
        ViewState top = peekView();
        NotifyState notify = state.get("notify", NotifyState.class);

        if (notify != null) {
            ViewState target = notify.isError() ? ViewState.Error : ViewState.Notify;
            if (top != target && (top == ViewState.Notify || top == ViewState.Error)) {
                popView();
            }
            pushView(target);
        } else if (top == ViewState.Notify || top == ViewState.Error) {
            popView();
        }
    }

    private void pollLoginState() {
        boolean authorized = Boolean.TRUE.equals(authService.isAuthorized());
        ViewState top = peekView();

        if (authorized) {
            if (top == null || top == ViewState.Login) {
                if (top == ViewState.Login) {
                    popView();
                }
                pushView(ViewState.Dashboard);
            }
        } else if (!viewStack.isRendered(ViewState.Login)) {
            viewStack.clear();
            pushView(ViewState.Login);
        }
    }

    @Override
    protected Element render() {
        pollLoginState();
        pollNotify();

        return panel(
            state.get("title", String.class),
            stack(
                viewStack.elementsToArray()
            ).fill()
        )
        .titleCenter()
        .fill();
    }

    @Override
    public void quit() {
        super.quit();
    }
}