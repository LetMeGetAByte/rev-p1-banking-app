package com.lmgbgpatr.ui.widgets.service;

import static com.lmgbgpatr.ui.widgets.toolkit.Toolkit.toggle;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.Note;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.service.NoteService;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;
import com.lmgbgpatr.ui.widgets.toolkit.custom.ToggleElement;

import dev.tamboui.style.Color;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.TreeElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.input.TextInputState;
import dev.tamboui.widgets.toggle.ToggleState;
import dev.tamboui.widgets.tree.TreeNode;

/**
 * Reusable employee-only note viewer widget with search and filtering by tags (ANY/ALL),
 * author, and date range. Can be rendered globally (all accounts) or scoped to a single account.
 */
public class NoteViewer extends Renderable {

    private static final Logger logger = LoggerFactory.getLogger(NoteViewer.class);

    public static final String DASHBOARD_TREE_ID = "dashboard-notes-tree";
    public static final String ACCOUNT_TREE_ID = "account-notes-tree";

    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final ZoneId DISPLAY_ZONE = ZoneId.systemDefault();

    private static final ViewerState DASHBOARD_STATE = new ViewerState("dashboard-notes", ViewState.Dashboard, DASHBOARD_TREE_ID);
    private static final ViewerState ACCOUNT_STATE = new ViewerState("account-notes", ViewState.Account, ACCOUNT_TREE_ID);

    private static final class ViewerState {
        final String prefix;
        final ViewState parentView;
        final String treeID;
        final String tagInputID;
        final String authorInputID;
        final String fromInputID;
        final String toInputID;
        final String matchTreeID;

        final TextInputState tagQuery = new TextInputState();
        final TextInputState authorQuery = new TextInputState();
        final TextInputState fromDate = new TextInputState();
        final TextInputState toDate = new TextInputState();
        final ToggleState matchAllTags = new ToggleState(false); // false = ANY, true = ALL

        TreeElement<ToggleElement> matchTree;
        TreeElement<Note> notesTree;
        int scopedAccountID = -1;
        long lastCacheVersion = -1;
        String lastFilterSignature = "";
        int visibleCount = 0;

        ViewerState(String prefix, ViewState parentView, String treeID) {
            this.prefix = prefix;
            this.parentView = parentView;
            this.treeID = treeID;
            this.tagInputID = prefix + "-tag-input";
            this.authorInputID = prefix + "-author-input";
            this.fromInputID = prefix + "-from-input";
            this.toInputID = prefix + "-to-input";
            this.matchTreeID = prefix + "-match-tree";
        }

        String filterSignature() {
            return String.join("|",
                safe(tagQuery.text()),
                safe(authorQuery.text()),
                safe(fromDate.text()),
                safe(toDate.text()),
                String.valueOf(matchAllTags.isOn()),
                String.valueOf(scopedAccountID)
            );
        }
    }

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

    private static TreeElement<ToggleElement> regenMatchTree(ViewerState state) {
        TreeElement<ToggleElement> tree = tree();
        tree.id(state.matchTreeID)
            .focusable()
            .highlightColor(Color.CYAN)
            .nodeRenderer(node -> node.data() != null
                ? row(text(node.label() + ": "), node.data())
                : text(node.label()));

        TreeNode<ToggleElement> node = TreeNode.of(
            "Tag match",
            toggle(state.matchAllTags)
                .inlineChoice(true)
                .offLabel("ANY")
                .onLabel("ALL")
        ).leaf();

        tree.add(node);
        return tree;
    }

    private static boolean matchesFilters(
        Note note,
        ViewerState state,
        String[] tagFilters,
        LocalDate from,
        LocalDate to,
        Map<Integer, User> usersByID
    ) {
        if (note == null) {
            return false;
        }

        if (state.scopedAccountID > 0 && note.accountID() != state.scopedAccountID) {
            return false;
        }

        if (tagFilters.length > 0) {
            Set<String> noteTags = new HashSet<>();
            if (note.tags() != null) {
                for (String t : note.tags()) {
                    String norm = NoteService.normalizeTag(t);
                    if (!norm.isEmpty()) {
                        noteTags.add(norm);
                    }
                }
            }

            if (state.matchAllTags.isOn()) {
                for (String req : tagFilters) {
                    boolean matched = noteTags.stream().anyMatch(nt -> nt.contains(req));
                    if (!matched) {
                        return false;
                    }
                }
            } else {
                boolean anyMatched = false;
                for (String req : tagFilters) {
                    if (noteTags.stream().anyMatch(nt -> nt.contains(req))) {
                        anyMatched = true;
                        break;
                    }
                }
                if (!anyMatched) {
                    return false;
                }
            }
        }

        String authorFilter = safe(state.authorQuery.text()).trim().toLowerCase(Locale.ROOT);
        if (!authorFilter.isEmpty()) {
            User author = usersByID.get(note.employeeID());
            boolean idMatch = String.valueOf(note.employeeID()).contains(authorFilter);
            boolean userMatch = author != null && (
                safe(author.username()).toLowerCase(Locale.ROOT).contains(authorFilter)
                || safe(author.fname()).toLowerCase(Locale.ROOT).contains(authorFilter)
                || safe(author.lname()).toLowerCase(Locale.ROOT).contains(authorFilter)
            );
            if (!idMatch && !userMatch) {
                return false;
            }
        }

        if (from != null || to != null) {
            if (note.timestamp() == null) {
                return false;
            }
            LocalDate noteDate = note.timestamp().atZoneSameInstant(DISPLAY_ZONE).toLocalDate();
            if (from != null && noteDate.isBefore(from)) {
                return false;
            }
            if (to != null && noteDate.isAfter(to)) {
                return false;
            }
        }

        return true;
    }

    private static TreeElement<Note> regenNotesTree(ViewerState state) {
        logger.info("Regenerating notes tree for scope accountID={}", state.scopedAccountID);

        TreeElement<Note> tree = tree();
        tree.id(state.treeID)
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

        String[] tagFilters = NoteService.parseTagInput(state.tagQuery.text());
        LocalDate from = parseDate(state.fromDate.text());
        LocalDate to = parseDate(state.toDate.text());

        List<Note> filtered = ctx.cache().getNotes().stream()
            .filter(n -> matchesFilters(n, state, tagFilters, from, to, usersByID))
            .sorted(Comparator.comparing(
                (Note n) -> n.timestamp() != null ? n.timestamp() : OffsetDateTime.MIN
            ).reversed())
            .toList();

        state.visibleCount = filtered.size();

        if (filtered.isEmpty()) {
            tree.add(TreeNode.<Note>of("(No matching notes)").leaf());
            return tree;
        }

        boolean globalMode = state.scopedAccountID <= 0;

        for (Note note : filtered) {
            String tsText = note.timestamp() != null
                ? note.timestamp().atZoneSameInstant(DISPLAY_ZONE).format(TS_FMT)
                : "N/A";
            String tagsText = note.tags() != null && note.tags().length > 0
                ? "[" + Arrays.stream(note.tags())
                    .map(NoteService::normalizeTag)
                    .filter(t -> !t.isEmpty())
                    .collect(Collectors.joining(", ")) + "]"
                : "[]";
            String preview = safe(note.text()).replaceAll("\\s+", " ");
            if (preview.length() > 36) {
                preview = preview.substring(0, 33) + "...";
            }

            Account acc = accountsByID.get(note.accountID());
            User author = usersByID.get(note.employeeID());
            String authorLabel = author != null
                ? author.username() + " (#" + note.employeeID() + ")"
                : "Emp #" + note.employeeID();

            String summary = globalMode
                ? String.format("%s | Acc #%d | %s | %s", tsText, note.accountID(), tagsText, preview)
                : String.format("%s | %s | %s", tsText, tagsText, preview);

            TreeNode<Note> noteNode = TreeNode.of(summary, note);
            noteNode.add(TreeNode.of("Text: " + safe(note.text()), note).leaf());
            noteNode.add(TreeNode.of("Tags: " + tagsText, note).leaf());
            noteNode.add(TreeNode.of("Author: " + authorLabel, note).leaf());
            noteNode.add(TreeNode.of("Timestamp: " + tsText, note).leaf());

            if (acc != null) {
                User owner = usersByID.get(acc.custID());
                String ownerStr = owner != null ? " (" + owner.username() + ")" : "";
                noteNode.add(TreeNode.of("Account: #" + acc.id() + " / " + acc.accNo() + ownerStr, note).leaf());
            } else {
                noteNode.add(TreeNode.of("Account ID: " + note.accountID(), note).leaf());
            }

            if (note.transactionID() > 0) {
                noteNode.add(TreeNode.of("Transaction ID: " + note.transactionID(), note).leaf());
            }

            if (globalMode && acc != null) {
                noteNode.add(TreeNode.of("[OPEN ACCOUNT]", note).leaf());
            }

            tree.add(noteNode);
        }

        return tree;
    }

    private static void syncIfNeeded(ViewerState state, int accountID) {
        state.scopedAccountID = accountID;
        long cacheVersion = ctx.cache().version();
        String sig = state.filterSignature();

        if (state.matchTree == null) {
            state.matchTree = regenMatchTree(state);
        }

        if (state.notesTree == null || state.lastCacheVersion != cacheVersion || !sig.equals(state.lastFilterSignature)) {
            state.lastCacheVersion = cacheVersion;
            state.lastFilterSignature = sig;
            state.notesTree = regenNotesTree(state);
        }
    }

    private static EventResult handleMatchKey(ViewerState state, KeyEvent event, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.peekView().equals(state.parentView)) return EventResult.UNHANDLED;

        if (externalKey != null) {
            EventResult ext = externalKey.apply(event);
            if (ext == EventResult.HANDLED) return ext;
        }

        if (event.isRight() || event.isLeft() || event.isConfirm()) {
            state.matchAllTags.toggle();
            state.lastFilterSignature = "";
            return EventResult.HANDLED;
        }

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(state.treeID);
            return EventResult.HANDLED;
        }

        return EventResult.UNHANDLED;
    }

    private static EventResult handleTreeKey(ViewerState state, KeyEvent event, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.peekView().equals(state.parentView)) return EventResult.UNHANDLED;

        if (externalKey != null) {
            EventResult ext = externalKey.apply(event);
            if (ext == EventResult.HANDLED) return ext;
        }

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(state.tagInputID);
            return EventResult.HANDLED;
        }

        if ((event.isRight() || event.isConfirm())
                && state.notesTree.selectedNode() != null
                && state.notesTree.selectedNode().isLeaf()
                && "[OPEN ACCOUNT]".equals(state.notesTree.selectedNode().label())) {
            Note note = state.notesTree.selectedNode().data();
            if (note != null) {
                ctx.cache().getAccounts().stream()
                    .filter(a -> a.id() == note.accountID())
                    .findFirst()
                    .ifPresent(acc -> {
                        ctx.setSelectedUserID(acc.custID());
                        ctx.setSelectedAccountID(acc.id());
                        ctx.pushView(ViewState.Account);
                    });
                return EventResult.HANDLED;
            }
        }

        return EventResult.UNHANDLED;
    }

    private static EventResult handleInputKey(ViewerState state, String nextID, KeyEvent event, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.peekView().equals(state.parentView)) return EventResult.UNHANDLED;

        if (externalKey != null && (event.isCancel() || event.isKey(KeyCode.F1) || event.isKey(KeyCode.F2))) {
            EventResult ext = externalKey.apply(event);
            if (ext == EventResult.HANDLED) return ext;
        }

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(nextID);
            return EventResult.HANDLED;
        }

        return EventResult.UNHANDLED;
    }

    private static Element renderState(ViewerState state, int accountID, boolean compact, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.authService().isEmployee()) {
            return text("");
        }

        syncIfNeeded(state, accountID);

        String existingHint = ctx.cache().getExistingTags().stream()
            .limit(6)
            .collect(Collectors.joining(", "));
        String tagsBar = existingHint.isEmpty()
            ? "Tags in use: (none)"
            : "Tags in use: " + existingHint;

        String title = accountID > 0
            ? String.format("Account Notes (%d)", state.visibleCount)
            : String.format("Notes Search (%d)", state.visibleCount);

        TreeElement<Note> treeEl = applyTreeFocus(state.notesTree, state.treeID)
            .onKeyEvent(e -> handleTreeKey(state, e, externalKey));
        TreeElement<ToggleElement> matchEl = applyTreeFocus(state.matchTree, state.matchTreeID)
            .length(1)
            .onKeyEvent(e -> handleMatchKey(state, e, externalKey));

        if (compact) {
            Element compactFilters = column(
                row(
                    row(
                        text("Tags: ").dim(),
                        textInput(state.tagQuery)
                            .placeholder("csv")
                            .id(state.tagInputID)
                            .onKeyEvent(e -> handleInputKey(state, state.authorInputID, e, externalKey))
                            .fill()
                    ).fill(),
                    row(
                        text("Author: ").dim(),
                        textInput(state.authorQuery)
                            .placeholder("user or id")
                            .id(state.authorInputID)
                            .onKeyEvent(e -> handleInputKey(state, state.fromInputID, e, externalKey))
                            .fill()
                    ).fill()
                ).spacing(2).length(1),
                row(
                    row(
                        text("From: ").dim(),
                        textInput(state.fromDate)
                            .placeholder("YYYY-MM-DD")
                            .id(state.fromInputID)
                            .onKeyEvent(e -> handleInputKey(state, state.toInputID, e, externalKey))
                            .fill()
                    ).fill(),
                    row(
                        text("To: ").dim(),
                        textInput(state.toDate)
                            .placeholder("YYYY-MM-DD")
                            .id(state.toInputID)
                            .onKeyEvent(e -> handleInputKey(state, state.matchTreeID, e, externalKey))
                            .fill()
                    ).fill()
                ).spacing(2).length(1),
                matchEl,
                text(tagsBar).dim().length(1)
            ).spacing(1).length(7);

            return panel(
                title,
                column(
                    compactFilters,
                    treeEl.length(Math.max(2, Math.min(state.visibleCount + 1, 5)))
                ).spacing(1)
            )
            .rounded()
            .length(13);
        }

        Element dashboardFilters = column(
            row(
                textInput(state.tagQuery)
                    .title("Tags (csv)")
                    .placeholder("e.g. fraud-review, wire-transfer")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(state.tagInputID)
                    .onKeyEvent(e -> handleInputKey(state, state.authorInputID, e, externalKey))
                    .fill(),
                textInput(state.authorQuery)
                    .title("Author")
                    .placeholder("username or ID")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(state.authorInputID)
                    .onKeyEvent(e -> handleInputKey(state, state.fromInputID, e, externalKey))
                    .fill()
            ).spacing(1).length(3),
            row(
                textInput(state.fromDate)
                    .title("From")
                    .placeholder("YYYY-MM-DD")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(state.fromInputID)
                    .onKeyEvent(e -> handleInputKey(state, state.toInputID, e, externalKey))
                    .fill(),
                textInput(state.toDate)
                    .title("To")
                    .placeholder("YYYY-MM-DD")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(state.toInputID)
                    .onKeyEvent(e -> handleInputKey(state, state.matchTreeID, e, externalKey))
                    .fill()
            ).spacing(1).length(3),
            matchEl,
            text(tagsBar).dim().length(1)
        ).length(8);

        return panel(
            title,
            column(
                dashboardFilters,
                treeEl.fill()
            ).spacing(1).fill()
        ).fill();
    }

    /** Renders the global cross-account notes search widget for the employee dashboard. */
    public static Element render() {
        return render(null);
    }

    public static Element render(Function<KeyEvent, EventResult> externalKey) {
        return renderState(DASHBOARD_STATE, -1, false, externalKey);
    }

    /** Renders the account-scoped notes widget inside AccountView. */
    public static Element renderForAccount(int accountID, Function<KeyEvent, EventResult> externalKey) {
        return renderState(ACCOUNT_STATE, accountID, true, externalKey);
    }
}
