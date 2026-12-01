package com.lmgbgpatr.ui.widgets.dashboard;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.list;
import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;

import com.lmgbgpatr.dto.AuthResult;
import com.lmgbgpatr.dto.UserData;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.widgets.input.TextInputState;

public class ProfileManager extends Renderable {

    private static UserData data = ctx.authService().getUserData();

    private static TextInputState usernameState = new TextInputState(data.username());
    private static TextInputState fnameState = new TextInputState(data.fname());
    private static TextInputState lnameState = new TextInputState(data.lname());
    
    private static void save() {
        AuthResult result = ctx.authService().setUserData(
            new UserData(
                usernameState.text(),
                null,
                fnameState.text(),
                lnameState.text()
            )
        );

        ctx.postNotify(new NotifyState(result.subject(), result.desc(), false)); 
    }

    private static void refresh() {
        data = ctx.authService().getUserData();
        usernameState.setText(data.username());
        fnameState.setText(data.fname());
        lnameState.setText(data.lname());
        
        ctx.postNotify(new NotifyState("Profile", "Information refreshed.", false));
    }

    public static Element render() {
        data = ctx.authService().getUserData();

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
