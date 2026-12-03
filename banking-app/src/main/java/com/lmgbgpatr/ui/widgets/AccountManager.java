package com.lmgbgpatr.ui.widgets;

import static dev.tamboui.toolkit.Toolkit.list;
import static dev.tamboui.toolkit.Toolkit.panel;

import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.ListElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;

public class AccountManager extends Renderable {

    public static final String ACCOUNT_MANAGER_ID = "account-manager-widget";

    private static List<Account> accounts = List.of();
    private static List<Account> rowAccounts = List.of();
    private static ListElement<?> accountsList;

    private static ViewState parentView = ViewState.Dashboard;
    private static boolean createEnabled = true;
    private static int createRowIndex = -1;
    private static long lastCacheVersion = -1;
    private static int lastUserID = Integer.MIN_VALUE;

    private static int width;

    public static int getWidth() {
        return width;
    }

    public static void setWidth(int width) {
        AccountManager.width = width;
    }

    public static Account getSelectedAccount() {
        if (accountsList != null) {
            int sel = accountsList.selected();
            if (sel >= 0 && sel < rowAccounts.size()) {
                Account direct = rowAccounts.get(sel);
                if (direct != null) {
                    return direct;
                }
            }
        }
        return accounts.isEmpty() ? null : accounts.getFirst();
    }

    private static String obfuscateAccNo(long accNo) {
        long lastFour = Math.abs(accNo % 10000);
        return String.format("X-XXXX-XXXX-XXXX-%04d", lastFour);
    }

    private static String formatAccountRow(Account acc) {
        boolean isEmployee = ctx.authService().isEmployee();
        String accNoDisplay = isEmployee ? String.valueOf(acc.accNo()) : obfuscateAccNo(acc.accNo());
        String balance = acc.balance() != null
                ? "$" + acc.balance().setScale(2, RoundingMode.HALF_UP).toPlainString()
                : "$0.00";
        String standing = acc.standing() != null ? acc.standing().toString() : "UNKNOWN";
        String flagSuffix = (isEmployee && ctx.cache().isAccountFlagged(acc.id())) ? " | [FLAGGED]" : "";
        return String.format("  %s | %s | %s%s", accNoDisplay, balance, standing, flagSuffix);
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

    private static EventResult handleKey(KeyEvent event, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.peekView().equals(parentView)) return EventResult.UNHANDLED;

        if (externalKey != null) {
            EventResult ext = externalKey.apply(event);
            if (ext == EventResult.HANDLED) return ext;
        }

        if (event.isCancel() && parentView.equals(ViewState.Service)) {
            reset();
            ctx.popView();
            return EventResult.HANDLED;
        }

        if (event.isConfirm()) {
            int sel = accountsList.selected();

            if (sel < 0 || sel >= rowAccounts.size()) {
                return EventResult.UNHANDLED;
            }

            if (createEnabled && sel == createRowIndex) {
                ctx.pushView(ViewState.Creation);
            } else {
                Account selected = rowAccounts.get(sel);
                if (selected != null) {
                    ctx.setSelectedAccountID(selected.id());
                    ctx.pushView(ViewState.Account);
                }
            }
            return EventResult.HANDLED;
        }

        return EventResult.UNHANDLED;
    }

    public static void setParentView(ViewState state) {
        parentView = state;
    }

    public static void disableCreate() {
        createEnabled = false;
    }

    public static void reset() {
        parentView = ViewState.Dashboard;
        createEnabled = true;
        accounts = List.of();
        rowAccounts = List.of();
        accountsList = null;
        lastUserID = Integer.MIN_VALUE;
        width = 0;
    }

    public static Element render() {
        return render(null);
    }

    public static Element render(Function<KeyEvent, EventResult> externalKey) {
        int userID = ctx.getSelectedUserID();
        ctx.registerID(parentView, ACCOUNT_MANAGER_ID);

        if (accountsList == null || lastCacheVersion != ctx.cache().version() || lastUserID != userID) {
            lastCacheVersion = ctx.cache().version();
            lastUserID = userID;
            accounts =
                ctx
                    .cache()
                    .getAccounts()
                    .stream()
                    .filter( acc ->
                        userID == -1 ? true : acc.custID() == userID
                    ).toList();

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

            int contentWidth = labels.stream()
                    .mapToInt(String::length)
                    .max()
                    .orElse("[+] Create Account".length()) + 4;
            width = Math.max(width, contentWidth);

            accountsList =
                list(labels)
                    .id(ACCOUNT_MANAGER_ID)
                    .focusable()
                    .highlightColor(Color.CYAN)
                    .autoScroll();
            
            if (createEnabled) {
                accountsList.add("[+] Create Account");
            }
        }

        return panel(
            "Account Manager",
            accountsList.onKeyEvent(e -> handleKey(e, externalKey))
        ).fill();
    }
}