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
import com.lmgbgpatr.ui.widgets.AccountDetails;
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
    
    private static boolean treeFocused = false;

    static {
        options.onKeyEvent(event -> {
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

    private static EventResult handleTreeKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Account)) return EventResult.UNHANDLED;

        if (event.isCancel()) {
            ctx.popView();
        } else if (event.isKey(KeyCode.F1)) {
            ctx.focus(OPTIONS_ID);
        } else {
            return EventResult.UNHANDLED;
        }
        return EventResult.HANDLED;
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
        ctx.registerID(ViewState.Account, OPTIONS_ID);

        return dialog(
            "Account",
            AccountDetails.render(),
            TxViewer.render(AccountView::handleTreeKey),

            options.length(5)
        )
        .minWidth(Math.max(TxViewer.preferredWidth() + 4, AccountDetails.getWidth()))
        .onKeyEvent(AccountView::handleKey);
    }
}