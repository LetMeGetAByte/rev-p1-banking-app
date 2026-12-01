package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.text;

import java.math.BigDecimal;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.input.TextInputState;

public class CloseAccountView extends Renderable {

    private static final String WARNING_TEXT = "Closing an account is irreversible. You will lose access to this account.";
    private static final String BOTTOM_TEXT = "[enter] close / [esc] cancel";

    private static final Integer WARNING_TEXT_WIDTH = (int) (CharWidth.of(WARNING_TEXT) * 1.25);
    private static final Integer BOTTOM_TEXT_WIDTH = (int) (CharWidth.of(BOTTOM_TEXT) * 1.25);

    private static void close() {
        int accountID = ctx.state().get("selectedAccount", Integer.class);
        boolean status = ctx.accountService().closeAccount(accountID);
        if (status) {
            ctx.clearView();
            ctx.postNotify(new NotifyState("Account", "Account was successfully closed.", false));
            ctx.cache().markTransactionsStale();
        } else {
            ctx.postNotify(
                new NotifyState(
                    "Account","An error occurred while closing your account. Please try again later.",false
                )
            );
        }
    }

    public static Element render() {
        return dialog(
            "Warning: Irreversible Action",

            column(
                text(WARNING_TEXT).centered(),
                text(BOTTOM_TEXT).centered()
            )
        )
        .id("close-view")
        .focusable()
        .bg(Color.RED)
        .width(Math.max(BOTTOM_TEXT_WIDTH, WARNING_TEXT_WIDTH))
        .onConfirm(CloseAccountView::close)
        .onCancel(ctx::popView);
    }
}
