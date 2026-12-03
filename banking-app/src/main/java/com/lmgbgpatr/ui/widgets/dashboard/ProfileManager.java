package com.lmgbgpatr.ui.widgets.dashboard;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;

import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.dto.UserData;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.widgets.input.TextInputState;

public class ProfileManager extends Renderable {

    private static UserData data;

    private static final TextInputState usernameState = new TextInputState();
    private static final TextInputState fnameState = new TextInputState();
    private static final TextInputState lnameState = new TextInputState();

    private static void syncIfNeeded() {
        UserData current = ctx.authService().getUserData();
        if (current != null && !current.equals(data)) {
            data = current;
            usernameState.setText(current.username() != null ? current.username() : "");
            fnameState.setText(current.fname() != null ? current.fname() : "");
            lnameState.setText(current.lname() != null ? current.lname() : "");
        }
    }
    
    private static void save() {
        ServiceResult result = ctx.authService().setUserData(
            new UserData(
                usernameState.text(),
                null,
                fnameState.text(),
                lnameState.text()
            )
        );
        if (result.status()) {
            data = ctx.authService().getUserData();
        }

        ctx.postNotify(new NotifyState(result.subject(), result.desc(), !result.status())); 
    }

    private static void refresh() {
        data = null;
        syncIfNeeded();
        
        ctx.postNotify(new NotifyState("Profile", "Information refreshed.", false));
    }

    public static Element render() {
        syncIfNeeded();

        return panel(
            "Profile",
            column(
                row(text("Username:     "), textInput(usernameState).id("username-input")),
                row(text("First Name:   "), textInput(fnameState).id("fname-input")),
                row(text("Last Name:    "), textInput(lnameState).id("lname-input"))
            )
        )
        .onKeyEvent(event -> {
            if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

            if (event.isKey(KeyCode.F1)) {
                save(); 
            } else if (event.isKey(KeyCode.F2)) {
                refresh();
            } else {
                return EventResult.UNHANDLED;
            }

            return EventResult.HANDLED;
        });
    }
}
