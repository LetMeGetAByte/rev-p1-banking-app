package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.list;
import static dev.tamboui.toolkit.Toolkit.table;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.dto.AccountType;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;
import com.lmgbgpatr.ui.widgets.dashboard.TxViewer;

import dev.tamboui.style.Color;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.table.Row;

public class AccountView extends Renderable {

    private static Account prevAccount;
    private static Account account;

    private static final String OPTIONS_ID = "account-options";
    private static final String TREE_ID = "tx-tree";
    private static final ListElement<?> options =
        list()
            .add("Deposit")
            .add("Withdraw")
            .add("Transfer")
            .add("Close Account")
            .add("Back")
            .highlightColor(Color.CYAN)
            .autoScroll()
            .id(OPTIONS_ID)
            .focusable();

    static {
        options.onKeyEvent(event -> {
            if (!ctx.peekView().equals(ViewState.Account)) return EventResult.UNHANDLED;

            if (event.isConfirm()) {
                int sel = options.selected();
                switch (sel) {
                    case 0: ctx.pushView(ViewState.Deposit); break;
                    case 1: ctx.pushView(ViewState.Withdraw); break;
                    case 2: ctx.pushView(ViewState.Transfer); break;
                    case 3: ctx.pushView(ViewState.CloseAccount); break;
                    default: ctx.popView();
                }
                return EventResult.HANDLED;
            }

            return EventResult.UNHANDLED;
        });
    }

    private static String getStanding() {
        if (account.standing() == null) {
            return "UNKNOWN";
        }

        if (account.standing().equals(AccountStanding.FROZEN) && (prevAccount == null || !prevAccount.equals(account))) {
            ctx.postNotify(
                new NotifyState(
                    "Warning",
                    "Account is frozen pending an investigation. Please contact bank for more information.",
                    false
                )
            );
        }

        return account.standing().toString();
    }

    private static String formatAccountType(AccountType type) {
        if (type == null) {
            return "Unknown";
        }
        String raw = type.name().toLowerCase();
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    private static String formatBalance(BigDecimal balance) {
        if (balance == null) {
            return "$0.00";
        }
        return "$" + balance.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Account)) return EventResult.UNHANDLED;

        if (event.isCancel()) {
            ctx.popView();
        } else if (event.isKey(KeyCode.F1)) {
            ctx.focus(TREE_ID);
        } else {
            return EventResult.UNHANDLED;
        }
        return EventResult.HANDLED;
    }

    public static Element render() {
        int accountID = ctx.state().get("selectedAccount", Integer.class);
        prevAccount = account;
        ctx.registerID(ViewState.Account, OPTIONS_ID);
        account = ctx.cache().getAccounts().stream()
                .filter(acc -> acc.id() == accountID)
                .findFirst()
                .orElse(prevAccount);

        String typeString = formatAccountType(account.type());
        String accNoString = String.valueOf(account.accNo());
        String balanceString = formatBalance(account.balance());
        String standingString = getStanding();

        int maxDetailWidth = (int) (Math.max(
            CharWidth.of("Standing: " + standingString),
            Math.max(
                CharWidth.of("Type: " + typeString),
                Math.max(
                    CharWidth.of("No: " + accNoString),
                    CharWidth.of("Balance: " + balanceString)
                )
            )
        ) * 1.75);

        int dialogWidth = Math.max(TxViewer.preferredWidth() + 4, maxDetailWidth);

        return dialog(
            "Account",
            table().rows(
                    Row.from("No:", accNoString),
                    Row.from("Type:", typeString),
                    Row.from("Balance:", balanceString),
                    Row.from("Standing:", standingString)
                ),

            TxViewer.render(),

            options.length(5)
        )
        .minWidth(dialogWidth)
        .onKeyEvent(AccountView::handleKey);
    }
}