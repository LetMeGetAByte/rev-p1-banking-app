package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.spacer;
import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;

import java.math.BigDecimal;

import com.lmgbgpatr.dto.ServiceResult;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.service.AccountService;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.input.TextInputState;

public class TransferView extends Renderable {

    private static final String DESTID_INPUT_ID = "destid-input";
    private static final String AMOUNT_INPUT_ID = "amount-input";
    private static final String BOTTOM_TEXT = "[enter] send / [esc] cancel";
    
    private static final Integer BOTTOM_TEXT_WIDTH = (int) (CharWidth.of(BOTTOM_TEXT) * 1.25);

    private static TextInputState destIDState = new TextInputState();
    private static TextInputState amountState = new TextInputState();

    private static void transfer() {
        int accountID = ctx.state().get("selectedAccount", Integer.class);
        Account org = ctx.cache().getAccounts().stream().filter(acc -> acc.id() == accountID).findFirst().orElse(null);
        Account dest = ctx.cache().getAccounts().stream().filter(acc -> acc.accNo() == Long.valueOf(destIDState.text())).findFirst().orElse(null);
        try {
            if (dest != null) {
                BigDecimal amount = new BigDecimal(amountState.text());
                ServiceResult result = ctx.txService().transfer(org, dest, amount);
                if (result.status()) {
                    ctx.cache().markTransactionsStale();
                    destIDState.clear();
                    amountState.clear();
                }
                ctx.postNotify(new NotifyState(result.subject(), result.desc(), !result.status()));
            } else {
                ctx.postNotify(new NotifyState("Account No.", "Could not find the associated account.", true));
            }
        } catch (NumberFormatException e) {
            ctx.postNotify(new NotifyState("Account No./Amount", "Must be a valid number.", true));
        }
    }

    public static Color accNoValidityToColor() {
        try {
            if (AccountService.isValidAccNo(Long.valueOf(destIDState.text()))) {
                return Color.RESET;
            }
        } catch (NumberFormatException e) {}
        return Color.RED;
    }

    public static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Transfer)) return EventResult.UNHANDLED;

        if (event.isConfirm()) {
            transfer();
        } else if (event.isCancel()) {
            destIDState.clear();
            amountState.clear();
            ctx.popView();
        } else {
            return EventResult.UNHANDLED;
        }

        return EventResult.HANDLED;
    }

    public static Element render() {
        ctx.registerID(ViewState.Transfer, DESTID_INPUT_ID);

        return dialog(
            "Transfer",

            column(
                textInput(destIDState)
                    .placeholder("Recp Account No.")
                    .id(DESTID_INPUT_ID)
                    .fg(accNoValidityToColor())
                    .onKeyEvent(TransferView::handleKey),
                textInput(amountState)
                    .placeholder("Amount")
                    .id(AMOUNT_INPUT_ID)
                    .onKeyEvent(TransferView::handleKey),
                text(BOTTOM_TEXT).centered()
            )
        )
        .width(BOTTOM_TEXT_WIDTH);
    }
}
