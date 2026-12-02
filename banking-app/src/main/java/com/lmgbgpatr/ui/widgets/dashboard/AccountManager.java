package com.lmgbgpatr.ui.widgets.dashboard;

import static dev.tamboui.toolkit.Toolkit.list;
import static dev.tamboui.toolkit.Toolkit.panel;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;

public class AccountManager extends Renderable {

    private static List<Account> accounts;
    private static List<String> accountsAsStrings;
    private static ListElement<?> accountsList;

    private static long lastCacheVersion = -1;

    private static void storeSelectedAccount() {
        ctx.state().put("selectedAccount", Integer.class, accounts.get(accountsList.selected()).id());
    }

    public static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (event.isConfirm()) {
            int sel = accountsList.selected();
            if (sel == accounts.size()) {
                ctx.pushView(ViewState.Creation);
            } else {
                storeSelectedAccount();
                ctx.pushView(ViewState.Account);
            }
        } else {
            return EventResult.UNHANDLED;
        }

        return EventResult.HANDLED;
    }

    public static Element render() {

        if (accountsList == null || lastCacheVersion != ctx.cache().version()) {
            lastCacheVersion = ctx.cache().version();
            accounts = ctx.cache().getAccounts();

            accountsAsStrings =
                accounts
                    .stream()
                    .map(Account::accNo)
                    .map(String::valueOf)
                    .collect(Collectors.toList());

            accountsList =
                list(accountsAsStrings)
                    .add("[+] Create Account")
                    .highlightColor(Color.CYAN)
                    .autoScroll();
        }

        return panel("Account Manager",
            accountsList.onKeyEvent(AccountManager::handleKey)
        )
        .fill();
    }
}
