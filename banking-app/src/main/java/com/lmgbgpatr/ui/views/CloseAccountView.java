package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.text;


import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;

import dev.tamboui.style.Color;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;

public class CloseAccountView extends Renderable {

    private static final String WARNING_TEXT = "Closing an account is irreversible. You will lose access to this account.";
    private static final String BOTTOM_TEXT = "[enter] close / [esc] cancel";

    private static final Integer WARNING_TEXT_WIDTH = (int) (CharWidth.of(WARNING_TEXT) * 1.25);
    private static final Integer BOTTOM_TEXT_WIDTH = (int) (CharWidth.of(BOTTOM_TEXT) * 1.25);

    private static void close() {
        int accountID = ctx.state().get("selectedAccount", Integer.class);

        ServiceResult result = ctx.accountService().closeAccount(accountID);

        if (result.status()) {
            ctx.clearView();
            ctx.cache().markTransactionsStale();
        }
        
        ctx.postNotify(new NotifyState(result.subject(), result.desc(), !result.status()));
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
        .borderColor(Color.RED)
        .fg(Color.RED)
        .width(Math.max(BOTTOM_TEXT_WIDTH, WARNING_TEXT_WIDTH))
        .onKeyEvent(event -> {
            if (event.isKey(KeyCode.F3)) {
                ctx.focusTop();
                return EventResult.HANDLED;
            }
            return EventResult.UNHANDLED;
        })
        .onConfirm(CloseAccountView::close)
        .onCancel(ctx::popView);
    }
}
