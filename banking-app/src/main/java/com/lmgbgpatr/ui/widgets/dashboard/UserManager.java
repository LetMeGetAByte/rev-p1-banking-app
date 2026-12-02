package com.lmgbgpatr.ui.widgets.dashboard;

import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.spacer;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.tree;

import static com.lmgbgpatr.ui.widgets.toolkit.Toolkit.toggle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;
import com.lmgbgpatr.ui.widgets.toolkit.custom.ToggleElement;

import dev.tamboui.style.Color;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.TreeElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.toggle.Toggle;
import dev.tamboui.widgets.toggle.ToggleState;
import dev.tamboui.widgets.tree.TreeNode;

public class UserManager extends Renderable {
    
    private static final Logger logger = LoggerFactory.getLogger(UserManager.class);
    
    private static final String FILTER_TREE_ID = "filter-tree";
    private static final String USER_TREE_ID = "user-tree";

    private static final ToggleState sortByState = new ToggleState(); // true:id, false:username
    private static final ToggleState orderState = new ToggleState(); // true:asc, false:desc
    private static final ToggleState showCustomersState = new ToggleState(true);
    private static final ToggleState showEmployeesState = new ToggleState(false);

    private static List<User> users = List.of();
    private static List<TreeNode<User>> rootNodes = List.of();
    private static TreeElement<ToggleElement> filterTree;
    private static TreeElement<User> userTree;
    private static long lastCacheVersion = -1;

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

        tree.add(root);
        return tree;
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

        if (users == null || users.isEmpty()) {
            rootNodes = roots;
            return tree;
        }

        users.stream()
            .sorted(Comparator.comparing(User::level).reversed())
            .filter(user -> switch (user.level()) {
                case UserLevel.CUSTOMER -> showCustomersState.isOn();
                case UserLevel.EMPLOYEE -> showEmployeesState.isOn();
                case UserLevel.UNAUTHORIZED -> false;
            })
            .forEach(user -> {
                String id = String.valueOf(user.id());
                String summary = String.format("%s | %s", user.username(), user.level().toString());

                TreeNode<User> userNode = TreeNode.of(summary, user);
                userNode.add(TreeNode.of("ID: " + id, user).leaf());
                userNode.add(TreeNode.of("Username: " + user.username(), user).leaf());
                userNode.add(TreeNode.of("First Name: " + user.fname(), user).leaf());
                userNode.add(TreeNode.of("Last Name: " + user.lname(), user).leaf());
                userNode.add(TreeNode.of("Level: " + user.level(), user).leaf());
                userNode.add(TreeNode.of("[OPEN SERVICE MENU]", user).leaf());

                roots.add(userNode);
                tree.add(userNode);
            });

        rootNodes = roots;
        return tree;
    }

    private static void syncIfNeeded() {
        long cacheVersion = ctx.cache().version();

        if (filterTree == null) {
            logger.info(
                "Sync needed, syncing: filter tree is null <-- {}",
                filterTree == null
            );
            refreshFilterTree();
        }

        if (userTree == null || lastCacheVersion != cacheVersion) {
            logger.info(
                "Sync needed, syncing: cache version mismatch <-- {}",
                lastCacheVersion != cacheVersion
            );
            refreshUserData();
        }
    }

    private static EventResult handleKeyFilterTree(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(USER_TREE_ID);
            return EventResult.HANDLED;
        }

        if (event.isRight() && filterTree.selectedNode() != null && filterTree.selectedNode().isLeaf()) {
            String toggleLabel = filterTree.selectedNode().label();
            switch (toggleLabel) {
                case "Sort by" -> sortByState.toggle();
                case "Order" -> orderState.toggle();
                case "Customers" -> showCustomersState.toggle();
                case "Employees" -> showEmployeesState.toggle();
                default -> { return EventResult.UNHANDLED; }
            }
            refreshUserData();
            return EventResult.HANDLED;
        }
        return EventResult.UNHANDLED;
    }

    private static EventResult handleKeyUserTree(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(FILTER_TREE_ID);
            return EventResult.HANDLED;
        }

        if (event.isRight() && userTree.selectedNode() != null && userTree.selectedNode().isLeaf()) {
            String toggleLabel = userTree.selectedNode().label();
            switch (toggleLabel) {
                case "[OPEN SERVICE MENU]" -> {
                    ctx.setSelectedUserID(userTree.selectedNode().data().id());
                    ctx.pushView(ViewState.Service);
                    return EventResult.HANDLED;
                }
                default -> { return EventResult.UNHANDLED; }
            }
        }
        return EventResult.UNHANDLED;
    }

    private static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(FILTER_TREE_ID);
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
        ctx.registerID(ViewState.Dashboard, USER_TREE_ID);
        syncIfNeeded();

        return panel(
            "Users",
            filterTree.onKeyEvent(UserManager::handleKeyFilterTree),
            userTree.onKeyEvent(UserManager::handleKeyUserTree)
        )
        .fill()
        .onKeyEvent(UserManager::handleKey);
    }
}
