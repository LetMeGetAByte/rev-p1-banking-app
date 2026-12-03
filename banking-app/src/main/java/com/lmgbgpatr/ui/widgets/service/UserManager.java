package com.lmgbgpatr.ui.widgets.service;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.textInput;
import static dev.tamboui.toolkit.Toolkit.tree;

import static com.lmgbgpatr.ui.widgets.toolkit.Toolkit.toggle;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.User;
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

public class UserManager extends Renderable {
    
    private static final Logger logger = LoggerFactory.getLogger(UserManager.class);
    
    public static final String SEARCH_INPUT_ID = "user-search-input";
    private static final String FILTER_TREE_ID = "filter-tree";
    public static final String USER_TREE_ID = "user-tree";

    private static final TextInputState searchState = new TextInputState();
    private static final ToggleState sortByState = new ToggleState(); // true:id, false:username
    private static final ToggleState orderState = new ToggleState(true); // true:asc, false:desc
    private static final ToggleState showCustomersState = new ToggleState(true);
    private static final ToggleState showEmployeesState = new ToggleState(false);
    private static final ToggleState flaggedOnlyState = new ToggleState(false);

    private static List<User> users = List.of();
    private static List<TreeNode<User>> rootNodes = List.of();
    private static TreeElement<ToggleElement> filterTree;
    private static TreeElement<User> userTree;
    private static long lastCacheVersion = -1;
    private static String lastSearchText = "";
    private static int flaggedAccountsTotal = 0;

    private static TreeElement<ToggleElement> regenFilterTree() {
        logger.info("Regenerating filter tree");

        TreeElement<ToggleElement> tree = tree();
        tree.id(FILTER_TREE_ID)
            .focusable()
            .highlightColor(Color.CYAN)
            .nodeRenderer(node -> node.data() != null
                ? row(text(node.label() + ": "), node.data())
                : text(node.label()));

        TreeNode<ToggleElement> root = TreeNode.of("Filters");

        root.add(TreeNode.of("Sort by", toggle(sortByState)
            .inlineChoice(true)
            .offLabel("username")
            .onLabel("id")).leaf());

        root.add(TreeNode.of("Order", toggle(orderState)
            .inlineChoice(true)
            .offLabel("DESC")
            .onLabel("ASC")).leaf());

        root.add(TreeNode.of("Customers", toggle(showCustomersState)
            .inlineChoice(true)
            .offLabel("HIDE")
            .onLabel("SHOW")).leaf());

        root.add(TreeNode.of("Employees", toggle(showEmployeesState)
            .inlineChoice(true)
            .offLabel("HIDE")
            .onLabel("SHOW")).leaf());

        root.add(TreeNode.of("Flagged only", toggle(flaggedOnlyState)
            .inlineChoice(true)
            .offLabel("OFF")
            .onLabel("ON")).leaf());

        tree.add(root);
        return tree;
    }

    private static boolean matchesSearch(User user, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String q = query.trim().toLowerCase(Locale.ROOT);
        String fullName = ((user.fname() != null ? user.fname() : "") + " " + (user.lname() != null ? user.lname() : "")).toLowerCase(Locale.ROOT);
        return String.valueOf(user.id()).contains(q)
            || (user.username() != null && user.username().toLowerCase(Locale.ROOT).contains(q))
            || fullName.contains(q);
    }

    private static TreeElement<User> regenUserTree() {
        logger.info("Regenerating user tree");
        List<TreeNode<User>> roots = new ArrayList<>();

        TreeElement<User> tree = tree();
        tree.id(USER_TREE_ID)
            .focusable()
            .highlightColor(Color.CYAN)
            .scrollbar()
            .nodeRenderer(node -> text(node.label()));

        Set<Integer> flaggedAccountIDs = ctx.cache().getFlaggedAccountIDs();
        Map<Integer, List<Account>> flaggedByUser = new HashMap<>();
        for (Account acc : ctx.cache().getAccounts()) {
            if (acc != null && flaggedAccountIDs.contains(acc.id())) {
                flaggedByUser.computeIfAbsent(acc.custID(), k -> new ArrayList<>()).add(acc);
            }
        }
        flaggedAccountsTotal = flaggedAccountIDs.size();

        if (users == null || users.isEmpty()) {
            rootNodes = roots;
            return tree;
        }

        Comparator<User> comparator = sortByState.isOn()
            ? Comparator.comparingInt(User::id)
            : Comparator.comparing(u -> u.username() != null ? u.username().toLowerCase(Locale.ROOT) : "");
        if (!orderState.isOn()) {
            comparator = comparator.reversed();
        }

        String query = searchState.text();

        users.stream()
            .filter(user -> switch (user.level()) {
                case UserLevel.CUSTOMER -> showCustomersState.isOn();
                case UserLevel.EMPLOYEE -> showEmployeesState.isOn();
                case UserLevel.UNAUTHORIZED -> false;
            })
            .filter(user -> matchesSearch(user, query))
            .filter(user -> !flaggedOnlyState.isOn() || flaggedByUser.containsKey(user.id()))
            .sorted(comparator)
            .forEach(user -> {
                String id = String.valueOf(user.id());
                List<Account> userFlagged = flaggedByUser.getOrDefault(user.id(), List.of());
                String flagSuffix = userFlagged.isEmpty()
                    ? ""
                    : String.format(" [FLAGGED: %d]", userFlagged.size());
                String summary = String.format("%s | %s%s", user.username(), user.level().toString(), flagSuffix);

                TreeNode<User> userNode = TreeNode.of(summary, user);
                userNode.add(TreeNode.of("ID: " + id, user).leaf());
                userNode.add(TreeNode.of("Username: " + user.username(), user).leaf());
                userNode.add(TreeNode.of("First Name: " + user.fname(), user).leaf());
                userNode.add(TreeNode.of("Last Name: " + user.lname(), user).leaf());
                userNode.add(TreeNode.of("Level: " + user.level(), user).leaf());

                if (!userFlagged.isEmpty()) {
                    String flaggedList = userFlagged.stream()
                        .map(a -> "#" + a.id() + " (" + a.accNo() + ")")
                        .collect(Collectors.joining(", "));
                    userNode.add(TreeNode.of("Open Flags: " + flaggedList, user).leaf());
                }

                userNode.add(TreeNode.of("[OPEN SERVICE MENU]", user).leaf());

                roots.add(userNode);
                tree.add(userNode);
            });

        if (roots.isEmpty()) {
            tree.add(TreeNode.<User>of("(No matching users)").leaf());
        }

        rootNodes = roots;
        return tree;
    }

    private static void syncIfNeeded() {
        long cacheVersion = ctx.cache().version();
        String currentSearch = searchState.text() != null ? searchState.text() : "";

        if (filterTree == null) {
            logger.info(
                "Sync needed, syncing: filter tree is null <-- {}",
                filterTree == null
            );
            refreshFilterTree();
        }

        if (userTree == null || lastCacheVersion != cacheVersion || !currentSearch.equals(lastSearchText)) {
            logger.info(
                "Sync needed, syncing: cache version mismatch <-- {}",
                lastCacheVersion != cacheVersion
            );
            lastSearchText = currentSearch;
            refreshUserData();
        }
    }

    private static EventResult handleKeySearch(KeyEvent event, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (externalKey != null && event.isKey(KeyCode.F2)) {
            EventResult ext = externalKey.apply(event);
            if (ext == EventResult.HANDLED) return ext;
        }

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(FILTER_TREE_ID);
            return EventResult.HANDLED;
        }

        return EventResult.UNHANDLED;
    }

    private static EventResult handleKeyFilterTree(KeyEvent event, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (externalKey != null && event.isKey(KeyCode.F2)) {
            EventResult ext = externalKey.apply(event);
            if (ext == EventResult.HANDLED) return ext;
        }

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(USER_TREE_ID);
            return EventResult.HANDLED;
        }

        if ((event.isRight() || event.isLeft() || event.isConfirm())
                && filterTree.selectedNode() != null
                && filterTree.selectedNode().isLeaf()) {
            String toggleLabel = filterTree.selectedNode().label();
            switch (toggleLabel) {
                case "Sort by" -> sortByState.toggle();
                case "Order" -> orderState.toggle();
                case "Customers" -> showCustomersState.toggle();
                case "Employees" -> showEmployeesState.toggle();
                case "Flagged only" -> flaggedOnlyState.toggle();
                default -> { return EventResult.UNHANDLED; }
            }
            refreshUserData();
            return EventResult.HANDLED;
        }
        return EventResult.UNHANDLED;
    }

    private static EventResult handleKeyUserTree(KeyEvent event, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (externalKey != null && event.isKey(KeyCode.F2)) {
            EventResult ext = externalKey.apply(event);
            if (ext == EventResult.HANDLED) return ext;
        }

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(SEARCH_INPUT_ID);
            return EventResult.HANDLED;
        }

        if ((event.isRight() || event.isConfirm())
                && userTree.selectedNode() != null
                && userTree.selectedNode().isLeaf()) {
            String toggleLabel = userTree.selectedNode().label();
            User selected = userTree.selectedNode().data();
            if ("[OPEN SERVICE MENU]".equals(toggleLabel) && selected != null) {
                ctx.setSelectedUserID(selected.id());
                ctx.logService().addLog(
                    ctx.authService().getUserID(),
                    "VIEW_CUSTOMER_ACCOUNTS",
                    selected.id(),
                    OffsetDateTime.now(),
                    "Viewed accounts for user " + selected.username()
                );
                ctx.cache().markLogsStale();
                ctx.pushView(ViewState.Service);
                return EventResult.HANDLED;
            }
        }
        return EventResult.UNHANDLED;
    }

    private static EventResult handleKey(KeyEvent event, Function<KeyEvent, EventResult> externalKey) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (externalKey != null && event.isKey(KeyCode.F2)) {
            EventResult ext = externalKey.apply(event);
            if (ext == EventResult.HANDLED) return ext;
        }

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(SEARCH_INPUT_ID);
            return EventResult.HANDLED;
        }

        return EventResult.UNHANDLED;
    }

    public static void refreshFilterTree() {
        logger.info("Refreshing filter tree");

        filterTree = regenFilterTree();
    }

    public static void refreshUserData() {
        logger.info("Refreshing user data");
        lastCacheVersion = ctx.cache().version();

        users = ctx.cache().getUsers();

        userTree = regenUserTree();
    }

    public static Element render() {
        return render(null);
    }

    public static Element render(Function<KeyEvent, EventResult> externalKey) {
        ctx.registerID(ViewState.Dashboard, USER_TREE_ID);
        syncIfNeeded();

        String title = flaggedAccountsTotal > 0
            ? String.format("Users (Open Flags: %d)", flaggedAccountsTotal)
            : "Users";

        return panel(
            title,
            column(
                textInput(searchState)
                    .title("Search")
                    .placeholder("id, username, or name...")
                    .rounded()
                    .focusedBorderColor(Color.CYAN)
                    .id(SEARCH_INPUT_ID)
                    .length(3)
                    .onKeyEvent(e -> handleKeySearch(e, externalKey)),
                applyTreeFocus(filterTree, FILTER_TREE_ID).onKeyEvent(e -> handleKeyFilterTree(e, externalKey)),
                applyTreeFocus(userTree, USER_TREE_ID).onKeyEvent(e -> handleKeyUserTree(e, externalKey)).fill()
            ).spacing(1).fill()
        )
        .fill()
        .onKeyEvent(e -> handleKey(e, externalKey));
    }
}
