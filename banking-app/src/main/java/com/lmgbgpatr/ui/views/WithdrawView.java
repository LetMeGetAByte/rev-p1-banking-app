package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.spacer;
import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;

import java.math.BigDecimal;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.widgets.input.TextInputState;

public class WithdrawView extends Renderable {

    private static TextInputState amountState = new TextInputState();
    private static final String AMOUNT_INPUT_ID = "amount-input";

    private static final String BOTTOM_TEXT = "[enter] withdraw / [esc] cancel";
    private static final Integer BOTTOM_TEXT_WIDTH = (int) (CharWidth.of(BOTTOM_TEXT) * 1.25);

    private static void withdraw() {
        int accountID = ctx.state().get("selectedAccount", Integer.class);
        Account account = ctx.cache().getAccounts().stream().filter(acc -> acc.id() == accountID).toList().get(0);
        try {
            BigDecimal amount = new BigDecimal(amountState.text());
            boolean withdrawStatus = ctx.txService().withdraw(account.id(), amount);
            if (withdrawStatus) {
                ctx.postNotify(new NotifyState("Withdrawal", "Withdrawal was successful.", false));
                ctx.cache().markTransactionsStale();
            } else {
                ctx.postNotify(new NotifyState("Withdrawal", "Withdrawal was unsuccessful. Please try again later.", false));
            }
        } catch (NumberFormatException e) {
            ctx.postNotify(new NotifyState("Amount", "Must be a valid number.", true));
        }
        amountState.clear();
    }

    public static Element render() {
        ctx.registerID(ViewState.Withdraw, AMOUNT_INPUT_ID);

        return dialog(
            "Withdraw",

            column(
                textInput(amountState)
                    .placeholder("Amount")
                    .id(AMOUNT_INPUT_ID)
                    .onKeyEvent(event -> {
                        if (!ctx.peekView().equals(ViewState.Withdraw)) return EventResult.UNHANDLED;

                        if (event.isConfirm()) {
                            withdraw();
                        } else if (event.isCancel()) {
                            amountState.clear();
                            ctx.popView();
                        } else {
                            return EventResult.UNHANDLED;
                        }

                        return EventResult.HANDLED;
                    }),

                text(BOTTOM_TEXT).centered()
            )
        )
        .width(BOTTOM_TEXT_WIDTH);
    }
}
