package com.lmgbgpatr.ui.widgets.dashboard;

import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.tree;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.ui.Renderable;

import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.TreeElement;
import dev.tamboui.widgets.tree.TreeNode;

public class TxViewer extends Renderable {

    private static Account account = ctx.state().get("selectedAccount", Account.class);
    private static List<Transaction> txs = ctx.queryService().getTransactions();

    private static TreeElement<?> generateHydratedTree() {
        ZoneId displayZone = ZoneId.systemDefault();
        DateTimeFormatter dateFmt = DateTimeFormatter.ISO_LOCAL_DATE;
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("HH:mm");

        Map<LocalDate, List<Transaction>> txsByDate = txs.stream()
                .sorted(Comparator.comparing(Transaction::timestamp).reversed())
                .collect(Collectors.groupingBy(
                        tx -> tx.timestamp().atZoneSameInstant(displayZone).toLocalDate(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        TreeElement<String> txTree = tree();

        txsByDate.forEach((date, dayTxs) -> {
            TreeNode<String> dateNode = TreeNode.of(date.format(dateFmt));

            for (Transaction tx : dayTxs) {
                boolean outgoing = tx.orgID() == account.id();
                BigDecimal amount = outgoing ? tx.amount().negate() : tx.amount();
                String directionLabel = outgoing ? "to" : "from";
                String counterpartyId = String.valueOf(outgoing ? tx.destID() : tx.orgID());
                String time = tx.timestamp().atZoneSameInstant(displayZone).format(timeFmt);

                String sign = amount.signum() > 0 ? "+" : "";
                String summary = String.format("%s | %s%s", time, sign, amount.toPlainString());

                TreeNode<String> txNode = TreeNode.of(summary);
                txNode.add(TreeNode.of(directionLabel, counterpartyId).leaf());
                txNode.add(TreeNode.of("amount", amount.toPlainString()).leaf());

                dateNode.add(txNode);
            }

            txTree.add(dateNode);
        });

        return txTree;
    }

    public static void refresh() {
        account = ctx.state().get("selectedAccount", Account.class);
        txs = ctx.queryService().getTransactions();
    }

    public static Element render() {
        return panel(
            "Transactions",
            generateHydratedTree()
        ).rounded().fill();
    }
}
