package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.spacer;
import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;

import java.math.BigDecimal;
import java.util.List;

import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.input.TextInputState;

public class DepositView extends Renderable {

    private static TextInputState amountState = new TextInputState();
    private static final String AMOUNT_INPUT_ID = "amount-input";

    private static final String BOTTOM_TEXT = "[enter] deposit / [esc] cancel";
    private static final Integer BOTTOM_TEXT_WIDTH = (int) (CharWidth.of(BOTTOM_TEXT) * 1.25);

    private static void deposit() {
        int accountID = ctx.state().get("selectedAccount", Integer.class);
        Account account = ctx.cache().getAccounts().stream().filter(acc -> acc.id() == accountID).toList().get(0);
        try {
            BigDecimal amount = new BigDecimal(amountState.text());
            ServiceResult result = ctx.txService().deposit(account.id(), amount);
            if (result.status()) {
                ctx.postNotify(new NotifyState("Deposit", "Deposit was successful.", !result.status()));
                ctx.cache().markTransactionsStale();
                amountState.clear();
            } else {
                ctx.postNotify(new NotifyState("Deposit", "Deposit was unsuccessful. Please try again later.", !result.status()));
            }
        } catch (NumberFormatException e) {
            ctx.postNotify(new NotifyState("Amount", "Must be a valid number.", true));
        }
    }

    public static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Deposit)) return EventResult.UNHANDLED;

        if (event.isConfirm()) {
            deposit();
        } else if (event.isCancel()) {
            amountState.clear();
            ctx.popView();
        } else {
            return EventResult.UNHANDLED;
        }

        return EventResult.HANDLED;
    }

    public static Element render() {
        ctx.registerID(ViewState.Deposit, AMOUNT_INPUT_ID);

        return dialog(
            "Deposit",

            column(
                textInput(amountState)
                    .placeholder("Amount")
                    .id(AMOUNT_INPUT_ID)
                    .onKeyEvent(DepositView::handleKey),
                    
                text(BOTTOM_TEXT).centered()
            )
        )
        .width(BOTTOM_TEXT_WIDTH);
    }
}
