package com.lmgbgpatr.ui.widgets;

import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.tree;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.dto.TransactionType;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Transaction;
import com.lmgbgpatr.ui.Renderable;

import dev.tamboui.style.Color;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.TreeElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.tree.TreeNode;

public class TxViewer extends Renderable {

    private static final Logger logger = LoggerFactory.getLogger(TxViewer.class);

    private static final String TREE_ID = "tx-tree";
    private static final int INDENT_PER_LEVEL = 3;
    private static final int TREE_PREFIX_WIDTH = 4;
    private static final int PANEL_CHROME_WIDTH = 4;
    private static final int MIN_PANEL_WIDTH = CharWidth.of("Transactions") + 6;
    private static final int MAX_VISIBLE_ROWS = 6;

    private static Account account;
    private static List<Transaction> txs = List.of();
    private static List<TreeNode<String>> rootNodes = List.of();
    private static Map<TreeNode<String>, Integer> nodeTxIDs = Map.of();
    private static TreeElement<String> txTree;
    private static long lastCacheVersion = -1;

    public static Integer getSelectedTransactionID() {
        if (txTree == null || txTree.selectedNode() == null) {
            return null;
        }
        return nodeTxIDs.get(txTree.selectedNode());
    }

    private static TreeElement<String> generateHydratedTree() {
        logger.info("Generating hydrated tree");
        List<TreeNode<String>> roots = new ArrayList<>();
        Map<TreeNode<String>, Integer> txMap = new java.util.IdentityHashMap<>();

        TreeElement<String> tree = tree();
        tree.id(TREE_ID)
            .focusable()
            .highlightColor(Color.CYAN)
            .scrollbar()
            .nodeRenderer(node -> node.data() != null
                ? text(node.label() + ": " + node.data())
                : text(node.label()));

        if (account == null || txs == null || txs.isEmpty()) {
            rootNodes = roots;
            nodeTxIDs = txMap;
            return tree;
        }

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

        boolean isEmployee = ctx.authService().isEmployee();

        txsByDate.forEach((date, dayTxs) -> {
            TreeNode<String> dateNode = TreeNode.of(date.format(dateFmt));

            for (Transaction tx : dayTxs) {
                TransactionType txType = tx.type();
                String typeLabel = txType != null ? txType.name() : "UNKNOWN";
                boolean isDeposit = "DEPOSIT".equalsIgnoreCase(typeLabel);
                boolean isWithdrawal = "WITHDRAWAL".equalsIgnoreCase(typeLabel);
                boolean outgoing = isWithdrawal || (!isDeposit && tx.orgNO() == account.accNo());

                BigDecimal rawAmount = tx.amount() != null ? tx.amount().abs() : BigDecimal.ZERO;
                BigDecimal signedAmount = outgoing ? rawAmount.negate() : rawAmount;
                String sign = signedAmount.signum() > 0 ? "+" : "";
                String formattedAmount = sign + signedAmount.toPlainString();

                BigDecimal resultingBalance = outgoing
                        ? (tx.oBal() != null ? tx.oBal() : tx.dBal())
                        : (tx.dBal() != null ? tx.dBal() : tx.oBal());
                String balanceText = resultingBalance != null ? resultingBalance.toPlainString() : "N/A";

                String time = tx.timestamp().atZoneSameInstant(displayZone).format(timeFmt);
                String summary = String.format("%s | %s | %s", time, typeLabel, formattedAmount);

                TreeNode<String> txNode = TreeNode.of(summary);
                txMap.put(txNode, tx.id());

                if (isEmployee) {
                    TreeNode<String> idLeaf = TreeNode.of("id", String.valueOf(tx.id())).leaf();
                    txMap.put(idLeaf, tx.id());
                    txNode.add(idLeaf);

                    if (tx.empID() != null) {
                        String empLabel = ctx.cache().getUsers().stream()
                            .filter(u -> u != null && u.id() == tx.empID())
                            .findFirst()
                            .map(u -> u.username() + " (#" + tx.empID() + ")")
                            .orElse("Emp #" + tx.empID());
                        TreeNode<String> empLeaf = TreeNode.of("initiated by", empLabel).leaf();
                        txMap.put(empLeaf, tx.id());
                        txNode.add(empLeaf);
                    }
                }

                TreeNode<String> typeLeaf = TreeNode.of("type", typeLabel).leaf();
                TreeNode<String> amountLeaf = TreeNode.of("amount", formattedAmount).leaf();
                TreeNode<String> balanceLeaf = TreeNode.of("balance", balanceText).leaf();
                txMap.put(typeLeaf, tx.id());
                txMap.put(amountLeaf, tx.id());
                txMap.put(balanceLeaf, tx.id());
                txNode.add(typeLeaf);
                txNode.add(amountLeaf);
                txNode.add(balanceLeaf);

                if (!isDeposit && !isWithdrawal) {
                    long counterpartyNo = outgoing ? tx.destNO() : tx.orgNO();
                    if (counterpartyNo > 0 && counterpartyNo != account.accNo()) {
                        String directionLabel = outgoing ? "to" : "from";
                        TreeNode<String> cpLeaf = TreeNode.of(
                            directionLabel,
                            String.format(
                                "%s%04d",
                                isEmployee ? "" : "...",
                                counterpartyNo
                            )
                        ).leaf();
                        txMap.put(cpLeaf, tx.id());
                        txNode.add(cpLeaf);
                    }
                }

                dateNode.add(txNode);
            }

            roots.add(dateNode);
            tree.add(dateNode);
        });

        rootNodes = roots;
        nodeTxIDs = txMap;
        return tree;
    }

    private static void syncIfNeeded() {
        Integer selectedID = ctx.state().get("selectedAccount", Integer.class);
        long cacheVersion = ctx.cache().version();

        boolean accountChanged = (selectedID == null && account != null)
                || (selectedID != null && (account == null || account.id() != selectedID));

        if (txTree == null || accountChanged || lastCacheVersion != cacheVersion) {
            logger.info("Sync needed, syncing: accountChanged <-- {}", accountChanged);
            refresh();
        }
    }

    private static int maxNodeWidth(List<TreeNode<String>> nodes, int depth, boolean visibleOnly) {
        int max = 0;
        for (TreeNode<String> node : nodes) {
            String rendered = node.data() != null
                ? node.label() + ": " + node.data()
                : node.label();
            int lineWidth = (depth * INDENT_PER_LEVEL) + TREE_PREFIX_WIDTH + CharWidth.of(rendered);
            if (lineWidth > max) {
                max = lineWidth;
            }
            if (!node.children().isEmpty() && (!visibleOnly || node.isExpanded())) {
                int childMax = maxNodeWidth(node.children(), depth + 1, visibleOnly);
                if (childMax > max) {
                    max = childMax;
                }
            }
        }
        return max;
    }

    private static int countVisibleRows(List<TreeNode<String>> nodes) {
        int count = 0;
        for (TreeNode<String> node : nodes) {
            count++;
            if (node.isExpanded() && !node.children().isEmpty()) {
                count += countVisibleRows(node.children());
            }
        }
        return count;
    }

    public static int preferredWidth() {
        syncIfNeeded();
        int contentWidth = maxNodeWidth(rootNodes, 0, true) + PANEL_CHROME_WIDTH;
        return Math.max(MIN_PANEL_WIDTH, contentWidth);
    }

    public static void refresh() {
        logger.info("Refreshing data");
        Integer accountID = ctx.state().get("selectedAccount", Integer.class);
        lastCacheVersion = ctx.cache().version();

        if (accountID == null) {
            account = null;
            txs = List.of();
        } else {
            account = ctx.cache().getAccounts().stream()
                    .filter(acc -> acc.id() == accountID)
                    .findFirst()
                    .orElse(null);

            txs = account == null
                    ? List.of()
                    : ctx.cache().getTransactions().stream()
                            .filter(tx -> tx.orgNO() == account.accNo() || tx.destNO() == account.accNo())
                            .toList();
        }

        txTree = generateHydratedTree();
    }

    public static Element render() {
        return render(null);
    }

    public static Element render(Function<KeyEvent, EventResult> onKey) {
        syncIfNeeded();

        int visibleRows = Math.max(1, Math.min(countVisibleRows(rootNodes), MAX_VISIBLE_ROWS));
        int panelHeight = visibleRows + 2;

        if (onKey != null) {
            txTree.onKeyEvent(onKey::apply);
        }

        return panel(
            "Transactions",
            applyTreeFocus(txTree, TREE_ID)
        )
        .rounded()
        .length(panelHeight);
    }
}