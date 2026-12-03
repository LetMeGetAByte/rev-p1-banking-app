package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.spacer;
import static dev.tamboui.toolkit.Toolkit.tabs;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;

import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.TextInputElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.input.TextInputState;
import dev.tamboui.widgets.tabs.TabsState;

public final class LoginView extends Renderable {
    
    private static final String BOTTOM_TEXT = "[enter] submit / [esc] exit";
    private static final String[] TAB_TITLES = {"Login", "Register"};
    
    private static final Integer BOTTOM_TEXT_WIDTH = (int) (CharWidth.of(BOTTOM_TEXT) * 1.25);
    private static final Integer TAB_TITLES_WIDTH = (int) (CharWidth.of(TAB_TITLES[0] + TAB_TITLES[1]) * 1.25);

    private static final TextInputState usernameState = new TextInputState();
    private static final TextInputState passwordState = new TextInputState();
    private static final TextInputState fnameState = new TextInputState();
    private static final TextInputState lnameState = new TextInputState();
    private static final TabsState tabsState = new TabsState();

    private static TextInputElement generateField(String label) {
        if (label == null || label.strip().isEmpty()) {
            label = "blank";
        }
        String labelID = label.strip().replaceAll("\\s+", "-") + "-input";
        
        TextInputState state;
        if (label.equals("username")) {
            state = usernameState;
            ctx.registerID(ViewState.Login, labelID);
        } else if (label.equals("password")) {
            state = passwordState;
        } else if (label.equals("first name")) {
            state = fnameState;
        } else {
            state = lnameState;
        }

        return textInput(state).placeholder(label).id(labelID);
    }

    private static void callService() {
        ServiceResult result;
        if (tabsState.selected() == 0) {
            result = ctx.authService().login(usernameState.text(), passwordState.text());
            if (result.status()) {
                usernameState.clear();
                passwordState.clear();
            }
        } else {
            result = ctx.authService().register(
                usernameState.text(),
                passwordState.text(),
                fnameState.text(),
                lnameState.text()
            );
        }

        ctx.postNotify(new NotifyState(result.subject(), result.desc(), !result.status()));
    }

    public static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Login)) return EventResult.UNHANDLED;
        
        if (event.code() == KeyCode.F1) {
            tabsState.select(Integer.valueOf(0).equals(tabsState.selected()) ? 1 : 0);
        } else if (event.isConfirm()) {
            callService();
        } else if (event.isCancel()) {
            ctx.quit();
        } else {
            return EventResult.UNHANDLED;
        }

        return EventResult.HANDLED;
    }

    public static Element render() {

        if (tabsState.selected() == null) {
            tabsState.select(0);
        }

        return dialog(
                row(
                    spacer(),
                    tabs(TAB_TITLES)
                        .state(tabsState)
                        .highlightStyle(Style.EMPTY.bold().fg(Color.CYAN).underlined())
                        .divider(" | "),
                    spacer()
                ),
                switch (tabsState.selected()) {
                    case 1 -> column(
                        generateField("username"),
                        generateField("password"),
                        generateField("first name"),
                        generateField("last name"),
                        text(BOTTOM_TEXT)
                            .centered()
                            .dim()
                        );
                    default -> column(
                        generateField("username"),
                        generateField("password"),
                        text(BOTTOM_TEXT)
                            .centered()
                            .dim()
                        );
                }
            )
            .width(Math.max(BOTTOM_TEXT_WIDTH, TAB_TITLES_WIDTH))
            .rounded()
            .onKeyEvent(LoginView::handleKey);
    }
}