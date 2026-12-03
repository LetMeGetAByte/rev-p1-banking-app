package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.list;

import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;
import com.lmgbgpatr.ui.widgets.AccountDetails;
import com.lmgbgpatr.ui.widgets.TxViewer;
import com.lmgbgpatr.ui.widgets.service.NoteViewer;

import dev.tamboui.style.Color;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;

public class AccountView extends Renderable {

    private static final String OPTIONS_ID = "account-options";
    private static final String EMP_OPTIONS_ID = "employee-account-options";
    private static final String TREE_ID = "tx-tree";
    
    private static final ListElement<?> customerOptions =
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

    private static final ListElement<?> employeeOptions =
        list()
            .add("Wire Transfer")
            .add("Freeze / Unfreeze Account")
            .add("Add Note")
            .add("Flag Suspicious Activity")
            .add("Back")
            .highlightColor(Color.CYAN)
            .autoScroll()
            .id(EMP_OPTIONS_ID)
            .focusable();

    static {
        customerOptions.onKeyEvent(event -> {
            if (!ctx.peekView().equals(ViewState.Account)) return EventResult.UNHANDLED;

            if (event.isCancel()) {
                ctx.popView();
                return EventResult.HANDLED;
            }

            if (event.isKey(KeyCode.F1)) {
                ctx.focus(TREE_ID);
                return EventResult.HANDLED;
            }

            if (event.isConfirm()) {
                int sel = customerOptions.selected();
                switch (sel) {
                    case 0 -> ctx.pushView(ViewState.Deposit);
                    case 1 -> ctx.pushView(ViewState.Withdraw);
                    case 2 -> ctx.pushView(ViewState.Transfer);
                    case 3 -> ctx.pushView(ViewState.CloseAccount);
                    default -> ctx.popView();
                }
                return EventResult.HANDLED;
            }

            return EventResult.UNHANDLED;
        });

        employeeOptions.onKeyEvent(event -> {
            if (!ctx.peekView().equals(ViewState.Account)) return EventResult.UNHANDLED;

            if (event.isCancel()) {
                ctx.popView();
                return EventResult.HANDLED;
            }

            if (event.isKey(KeyCode.F1) || event.isKey(KeyCode.F2)) {
                ctx.focus(TREE_ID);
                return EventResult.HANDLED;
            }

            if (event.isConfirm()) {
                int accountID = ctx.getSelectedAccountID();
                int sel = employeeOptions.selected();
                switch (sel) {
                    case 0 -> ctx.pushView(ViewState.Transfer);
                    case 1 -> triggerStandingToggle(accountID);
                    case 2 -> NoteView.openAddNote(accountID);
                    case 3 -> NoteView.openFlagSuspicious(accountID, TxViewer.getSelectedTransactionID());
                    default -> ctx.popView();
                }
                return EventResult.HANDLED;
            }

            return EventResult.UNHANDLED;
        });
    }

    private static void triggerStandingToggle(int accountID) {
        Account account = ctx.cache().getAccounts().stream()
            .filter(acc -> acc.id() == accountID)
            .findFirst()
            .orElse(null);

        if (account == null) {
            ctx.postNotify(new NotifyState("Account", "Could not find the associated account.", true));
            return;
        }
        if (account.standing() == AccountStanding.CLOSED) {
            ctx.postNotify(new NotifyState("Account", "Cannot freeze or unfreeze a closed account.", true));
            return;
        }
        if (account.standing() == AccountStanding.FROZEN) {
            NoteView.openUnfreezeAccount(accountID);
        } else {
            NoteView.openFreezeAccount(accountID);
        }
    }

    private static EventResult handleTreeKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Account)) return EventResult.UNHANDLED;

        if (event.isCancel()) {
            ctx.popView();
        } else if (event.isKey(KeyCode.F1) || event.isKey(KeyCode.F2)) {
            if (ctx.authService().isEmployee()) {
                ctx.focus(NoteViewer.ACCOUNT_TREE_ID);
            } else {
                ctx.focus(OPTIONS_ID);
            }
        } else {
            return EventResult.UNHANDLED;
        }
        return EventResult.HANDLED;
    }

    private static EventResult handleNotesKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Account)) return EventResult.UNHANDLED;

        if (event.isCancel()) {
            ctx.popView();
            return EventResult.HANDLED;
        }
        if (event.isKey(KeyCode.F2)) {
            ctx.focus(EMP_OPTIONS_ID);
            return EventResult.HANDLED;
        }
        return EventResult.UNHANDLED;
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
        boolean isEmployee = ctx.authService().isEmployee();
        ctx.registerID(ViewState.Account, isEmployee ? EMP_OPTIONS_ID : OPTIONS_ID);

        if (isEmployee) {
            int accountID = ctx.getSelectedAccountID();
            return dialog(
                "Account (Employee)",
                AccountDetails.render(),
                TxViewer.render(AccountView::handleTreeKey),
                NoteViewer.renderForAccount(accountID, AccountView::handleNotesKey),
                employeeOptions.length(5)
            )
            .minWidth(Math.max(64, Math.max(TxViewer.preferredWidth() + 4, AccountDetails.getWidth())))
            .onKeyEvent(AccountView::handleKey);
        }

        return dialog(
            "Account",
            AccountDetails.render(),
            TxViewer.render(AccountView::handleTreeKey),
            customerOptions.length(5)
        )
        .minWidth(Math.max(TxViewer.preferredWidth() + 4, AccountDetails.getWidth()))
        .onKeyEvent(AccountView::handleKey);
    }
}