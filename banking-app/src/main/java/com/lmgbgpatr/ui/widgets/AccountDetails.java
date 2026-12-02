package com.lmgbgpatr.ui.widgets;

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

import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.widgets.table.Row;

public class AccountDetails extends Renderable {

    private static Account prevAccount;
    private static Account account;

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

    public static int getMinWidth() {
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

        return Math.max(TxViewer.preferredWidth() + 4, maxDetailWidth);
    }

    public static Element render() {
        int accountID = ctx.state().get("selectedAccount", Integer.class);
        prevAccount = account;
        account = ctx.cache().getAccounts().stream()
                .filter(acc -> acc.id() == accountID)
                .findFirst()
                .orElse(prevAccount);

        String typeString = formatAccountType(account.type());
        String accNoString = String.valueOf(account.accNo());
        String balanceString = formatBalance(account.balance());
        String standingString = getStanding();

        return table().rows(
            Row.from("No:", accNoString),
            Row.from("Type:", typeString),
            Row.from("Balance:", balanceString),
            Row.from("Standing:", standingString)
        );
    }
}
