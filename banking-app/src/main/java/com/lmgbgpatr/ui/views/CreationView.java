package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.spacer;
import static dev.tamboui.toolkit.Toolkit.tabs;
import static dev.tamboui.toolkit.Toolkit.text;

import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.tabs.TabsState;

public class CreationView extends Renderable {

    private static TabsState tabsState = new TabsState();

    private static final String BOTTOM_TEXT = "[enter] create / [esc] cancel";
    private static final Integer BOTTOM_TEXT_WIDTH = (int) (CharWidth.of(BOTTOM_TEXT) * 1.25);

    private static final String[] TAB_TITLES = {"Checking", "Saving"};
    private static final Integer TAB_TITLES_WIDTH = (int) ((TAB_TITLES[0].length() + TAB_TITLES[1].length()) * 2);

    private static final Element TAB_BAR =
        tabs(TAB_TITLES)
            .state(tabsState)
            .highlightStyle(Style.EMPTY.bold().fg(Color.CYAN).underlined())
            .divider(" | ");

    public static void create() {
        AccountType type =
            tabsState.selected() == 1 ?
            AccountType.SAVING : AccountType.CHECKING;

        boolean status = ctx.accountService().openAccount(type);

        if (status) {
            ctx.postNotify(new NotifyState("Account", "Account successfully created.", false));
            ctx.cache().markAccountsStale();
        } else {
            ctx.postNotify(
                new NotifyState(
                    "Account",
                    "An error occurred while creating your account. Please try again later.",
                    false
                )
            );
        }
    }

    public static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Creation)) return EventResult.UNHANDLED;

        if (event.code() == KeyCode.F1) {
            tabsState.select(0);
        } else if (event.code() == KeyCode.F2) {
            tabsState.select(1);
        } else if (event.isConfirm()) {
            create();
        } else if (event.isCancel()) {
            ctx.popView();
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
                "Create Account",
                row(
                    spacer(),
                    TAB_BAR,
                    spacer()
                ),
                text(BOTTOM_TEXT)
                    .centered()
                    .dim()
            )
            .width(Math.max(BOTTOM_TEXT_WIDTH, TAB_TITLES_WIDTH))
            .rounded()
            .onKeyEvent(CreationView::handleKey);
    }
}
