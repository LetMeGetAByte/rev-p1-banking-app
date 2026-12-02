package com.lmgbgpatr.ui.widgets.dashboard;

import static dev.tamboui.toolkit.Toolkit.list;
import static dev.tamboui.toolkit.Toolkit.panel;

import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;

public class AccountManager extends Renderable {

    private static List<Account> accounts = List.of();
    private static List<Account> rowAccounts = List.of();
    private static ListElement<?> accountsList;

    private static int createRowIndex = -1;
    private static long lastCacheVersion = -1;

    private static String obfuscateAccNo(long accNo) {
        long lastFour = Math.abs(accNo % 10000);
        return String.format("X-XXXX-XXXX-XXXX-%04d", lastFour);
    }

    private static String formatAccountRow(Account acc) {
        String maskedNo = obfuscateAccNo(acc.accNo());
        String balance = acc.balance() != null
                ? "$" + acc.balance().setScale(2, RoundingMode.HALF_UP).toPlainString()
                : "$0.00";
        String standing = acc.standing() != null ? acc.standing().toString() : "UNKNOWN";
        return String.format("  %s | %s | %s", maskedNo, balance, standing);
    }

    private static void appendSection(
            String header,
            List<Account> sectionAccounts,
            List<String> labels,
            List<Account> mappedAccounts
    ) {
        labels.add(header);
        mappedAccounts.add(null);

        if (sectionAccounts.isEmpty()) {
            labels.add("  (None)");
            mappedAccounts.add(null);
            return;
        }

        for (Account acc : sectionAccounts) {
            labels.add(formatAccountRow(acc));
            mappedAccounts.add(acc);
        }
    }

    private static void storeSelectedAccount(Account selected) {
        ctx.state().put("selectedAccount", Integer.class, selected.id());
    }

    public static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (event.isConfirm()) {
            int sel = accountsList.selected();
            if (sel < 0 || sel >= rowAccounts.size()) {
                return EventResult.UNHANDLED;
            }

            if (sel == createRowIndex) {
                ctx.pushView(ViewState.Creation);
            } else {
                Account selected = rowAccounts.get(sel);
                if (selected != null) {
                    storeSelectedAccount(selected);
                    ctx.pushView(ViewState.Account);
                }
            }
            return EventResult.HANDLED;
        }

        return EventResult.UNHANDLED;
    }

    public static Element render() {
        if (accountsList == null || lastCacheVersion != ctx.cache().version()) {
            lastCacheVersion = ctx.cache().version();
            accounts = ctx.cache().getAccounts();

            List<Account> checkingAccounts = accounts.stream()
                    .filter(acc -> acc.type() != null && acc.type().name().equalsIgnoreCase("CHECKING"))
                    .toList();

            List<Account> savingAccounts = accounts.stream()
                    .filter(acc -> acc.type() != null && acc.type().name().toUpperCase().startsWith("SAV"))
                    .toList();

            List<Account> otherAccounts = accounts.stream()
                    .filter(acc -> acc.type() == null
                            || (!acc.type().name().equalsIgnoreCase("CHECKING")
                                && !acc.type().name().toUpperCase().startsWith("SAV")))
                    .toList();

            List<String> labels = new ArrayList<>();
            List<Account> mapped = new ArrayList<>();

            if (!checkingAccounts.isEmpty()) {
                appendSection("Checking", checkingAccounts, labels, mapped);
            }

            if (!savingAccounts.isEmpty()) {
                appendSection("Savings", savingAccounts, labels, mapped);
            }

            if (!otherAccounts.isEmpty()) {
                appendSection("Other", otherAccounts, labels, mapped);
            }

            createRowIndex = labels.size();
            mapped.add(null);
            rowAccounts = mapped;

            accountsList =
                list(labels)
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