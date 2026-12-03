package com.lmgbgpatr.ui.widgets.service;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;
import static dev.tamboui.toolkit.Toolkit.tree;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Log;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.style.Color;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.TreeElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.input.TextInputState;
import dev.tamboui.widgets.tree.TreeNode;

/**
 * Employee dashboard activity log viewer widget with filtering by employee,
 * action type, account/target ID, and date range.
 */
public class LogViewer extends Renderable {

    private static final Logger logger = LoggerFactory.getLogger(LogViewer.class);

    public static final String LOG_TREE_ID = "log-viewer-tree";
    private static final String EMP_INPUT_ID = "log-emp-input";
    private static final String ACTION_INPUT_ID = "log-action-input";
    private static final String ACCOUNT_INPUT_ID = "log-account-input";
    private static final String FROM_INPUT_ID = "log-from-input";
    private static final String TO_INPUT_ID = "log-to-input";

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final ZoneId DISPLAY_ZONE = ZoneId.systemDefault();

    private static final TextInputState employeeQuery = new TextInputState();
    private static final TextInputState actionQuery = new TextInputState();
    private static final TextInputState accountQuery = new TextInputState();
    private static final TextInputState fromDate = new TextInputState();
    private static final TextInputState toDate = new TextInputState();

    private static TreeElement<Log> logTree;
    private static long lastCacheVersion = -1;
    private static String lastFilterSignature = "";
    private static int visibleCount = 0;

    private static String safe(String s) {
        return s != null ? s : "";
    }

    private static LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String filterSignature() {
        return String.join("|",
            safe(employeeQuery.text()),
            safe(actionQuery.text()),
            safe(accountQuery.text()),
            safe(fromDate.text()),
            safe(toDate.text())
        );
    }

    private static boolean matchesFilters(
        Log log,
        LocalDate from,
        LocalDate to,
        Map<Integer, User> usersByID,
        Map<Integer, Account> accountsByID
    ) {
        if (log == null) {
            return false;
        }

        String empFilter = safe(employeeQuery.text()).trim().toLowerCase(Locale.ROOT);
        if (!empFilter.isEmpty()) {
            User emp = usersByID.get(log.employeeId());
            boolean idMatch = String.valueOf(log.employeeId()).contains(empFilter);
            boolean nameMatch = emp != null && (
                safe(emp.username()).toLowerCase(Locale.ROOT).contains(empFilter)
                || safe(emp.fname()).toLowerCase(Locale.ROOT).contains(empFilter)
                || safe(emp.lname()).toLowerCase(Locale.ROOT).contains(empFilter)
            );
            if (!idMatch && !nameMatch) {
                return false;
            }
        }

        String actionFilter = safe(actionQuery.text()).trim().toLowerCase(Locale.ROOT);
        if (!actionFilter.isEmpty() && !safe(log.actionType()).toLowerCase(Locale.ROOT).contains(actionFilter)) {
            return false;
        }

        String accFilter = safe(accountQuery.text()).trim().toLowerCase(Locale.ROOT);
        if (!accFilter.isEmpty()) {
            boolean idMatch = String.valueOf(log.affectedId()).contains(accFilter);
            Account acc = accountsByID.get(log.affectedId());
            boolean accNoMatch = acc != null && String.valueOf(acc.accNo()).contains(accFilter);
            if (!idMatch && !accNoMatch) {
                return false;
            }
        }

        if (from != null || to != null) {
            if (log.timestamp() == null) {
                return false;
            }
            LocalDate logDate = log.timestamp().atZoneSameInstant(DISPLAY_ZONE).toLocalDate();
            if (from != null && logDate.isBefore(from)) {
                return false;
            }
            if (to != null && logDate.isAfter(to)) {
                return false;
            }
        }

        return true;
    }

    private static TreeElement<Log> regenLogTree() {
        logger.info("Regenerating activity log tree");

        TreeElement<Log> tree = tree();
        tree.id(LOG_TREE_ID)
            .focusable()
            .highlightColor(Color.CYAN)
            .scrollbar()
            .nodeRenderer(node -> text(node.label()));

        Map<Integer, User> usersByID = new HashMap<>();
        for (User u : ctx.cache().getUsers()) {
            if (u != null) {
                usersByID.put(u.id(), u);
            }
        }

        Map<Integer, Account> accountsByID = new HashMap<>();
        for (Account a : ctx.cache().getAccounts()) {
            if (a != null) {
                accountsByID.put(a.id(), a);
            }
        }

        LocalDate from = parseDate(fromDate.text());
        LocalDate to = parseDate(toDate.text());

        List<Log> filtered = ctx.cache().getLogs().stream()
            .filter(l -> matchesFilters(l, from, to, usersByID, accountsByID))
            .sorted(Comparator.comparing(
                (Log l) -> l.timestamp() != null ? l.timestamp() : OffsetDateTime.MIN
            ).reversed())
            .toList();

        visibleCount = filtered.size();

        if (filtered.isEmpty()) {
            tree.add(TreeNode.<Log>of("(No matching activity logs)").leaf());
            return tree;
        }

        for (Log log : filtered) {
            String tsText = log.timestamp() != null
                ? log.timestamp().atZoneSameInstant(DISPLAY_ZONE).format(TS_FMT)
                : "N/A";
            User emp = usersByID.get(log.employeeId());
            String empLabel = emp != null
                ? emp.username() + " (#" + log.employeeId() + ")"
                : "Emp #" + log.employeeId();
            String action = safe(log.actionType());

            String summary = String.format("%s | %s | %s | #%d", tsText, action, empLabel, log.affectedId());
            TreeNode<Log> logNode = TreeNode.of(summary, log);
            logNode.add(TreeNode.of("Employee: " + empLabel, log).leaf());
            logNode.add(TreeNode.of("Action: " + action, log).leaf());
            logNode.add(TreeNode.of("Affected ID: " + log.affectedId(), log).leaf());
            logNode.add(TreeNode.of("Timestamp: " + tsText, log).leaf());
            logNode.add(TreeNode.of("Details: " + safe(log.details()), log).leaf());

            tree.add(logNode);
        }

        return tree;
    }

    private static void syncIfNeeded() {
        long cacheVersion = ctx.cache().version();
        String sig = filterSignature();

        if (logTree == null || lastCacheVersion != cacheVersion || !sig.equals(lastFilterSignature)) {
            lastCacheVersion = cacheVersion;
            lastFilterSignature = sig;
            logTree = regenLogTree();
        }
    }

    private static EventResult handleKey(String nextID, KeyEvent event, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (externalKey != null && event.isKey(KeyCode.F2)) {
            EventResult ext = externalKey.apply(event);
            if (ext == EventResult.HANDLED) return ext;
        }

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(nextID);
            return EventResult.HANDLED;
        }

        return EventResult.UNHANDLED;
    }

    public static void filterByAccountID(int accountID) {
        accountQuery.setText(accountID > 0 ? String.valueOf(accountID) : "");
        lastFilterSignature = "";
    }

    public static Element render() {
        return render(null);
    }

    public static Element render(Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.authService().isEmployee()) {
            return text("");
        }

        syncIfNeeded();

        Element filters = column(
            row(
                textInput(employeeQuery)
                    .title("Employee")
                    .placeholder("user or ID")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(EMP_INPUT_ID)
                    .onKeyEvent(e -> handleKey(ACTION_INPUT_ID, e, externalKey))
                    .fill(),
                textInput(actionQuery)
                    .title("Action")
                    .placeholder("e.g. WIRE")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(ACTION_INPUT_ID)
                    .onKeyEvent(e -> handleKey(ACCOUNT_INPUT_ID, e, externalKey))
                    .fill(),
                textInput(accountQuery)
                    .title("Account / ID")
                    .placeholder("ID or No.")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(ACCOUNT_INPUT_ID)
                    .onKeyEvent(e -> handleKey(FROM_INPUT_ID, e, externalKey))
                    .fill()
            ).spacing(1).length(3),
            row(
                textInput(fromDate)
                    .title("From")
                    .placeholder("YYYY-MM-DD")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(FROM_INPUT_ID)
                    .onKeyEvent(e -> handleKey(TO_INPUT_ID, e, externalKey))
                    .fill(),
                textInput(toDate)
                    .title("To")
                    .placeholder("YYYY-MM-DD")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(TO_INPUT_ID)
                    .onKeyEvent(e -> handleKey(LOG_TREE_ID, e, externalKey))
                    .fill()
            ).spacing(1).length(3)
        ).length(6);

        return panel(
            String.format("Activity Logs (%d)", visibleCount),
            column(
                filters,
                applyTreeFocus(logTree, LOG_TREE_ID).onKeyEvent(e -> handleKey(EMP_INPUT_ID, e, externalKey)).fill()
            ).spacing(1).fill()
        ).fill();
    }
}
