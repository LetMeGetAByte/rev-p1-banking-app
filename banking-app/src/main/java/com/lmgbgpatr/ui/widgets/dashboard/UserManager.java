package com.lmgbgpatr.ui.widgets.dashboard;

import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.spacer;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.tree;

import static com.lmgbgpatr.ui.widgets.toolkit.Toolkit.toggle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.lmgbgpatr.dto.UserLevel;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.model.User;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;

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
    
    private static final String TREE_ID = "user-tree";

    private static final ToggleState sortByState = new ToggleState(); // true:id, false:username
    private static final ToggleState orderState = new ToggleState(); // true:asc, false:desc
    private static final ToggleState showCustomersState = new ToggleState(true);
    private static final ToggleState showEmployeesState = new ToggleState(true);

    private static List<User> users = List.of();
    private static List<TreeNode<String>> rootNodes = List.of();
    private static TreeElement<String> userTree;
    private static long lastCacheVersion = -1;

    private static TreeElement<String> generateHydratedTree() {
        logger.info("Generating hydrated tree");
        List<TreeNode<String>> roots = new ArrayList<>();

        TreeElement<String> tree = tree();
        tree.id(TREE_ID)
            .focusable()
            .highlightColor(Color.CYAN)
            .scrollbar()
            .nodeRenderer(node -> node.data() != null
                ? text(node.label() + ": " + node.data())
                : text(node.label()));

        if (users == null || users.isEmpty()) {
            rootNodes = roots;
            return tree;
        }

        Map<UserLevel, List<User>> usersByLevel = users.stream()
                .sorted(Comparator.comparing(User::level).reversed())
                .collect(Collectors.groupingBy(
                        user -> user.level(),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        usersByLevel.forEach((level, usersAtLevel) -> {
            switch (level) {
                case UserLevel.CUSTOMER -> {
                    if (!showCustomersState.isOn()) return;
                }
                case UserLevel.EMPLOYEE -> {
                    if (!showEmployeesState.isOn()) return;
                }
                case UserLevel.UNAUTHORIZED -> {
                    return;
                }
            }

            TreeNode<String> levelNode = TreeNode.of(level.toString());

            for (User user : usersAtLevel) {
                String id = String.valueOf(user.id());
                String username = user.username();
                String fname = user.fname();
                String lname = user.lname();

                String summary = String.format("%s | %s", id, username);

                TreeNode<String> userNode = TreeNode.of(summary);
                userNode.add(TreeNode.of("id", id).leaf());
                userNode.add(TreeNode.of("username", username).leaf());
                userNode.add(TreeNode.of("first name", fname).leaf());
                userNode.add(TreeNode.of("last name", lname).leaf());
                userNode.add(TreeNode.of("level", level.toString()).leaf());

                levelNode.add(userNode);
            }

            roots.add(levelNode.expanded());
            tree.add(levelNode);
        });

        rootNodes = roots;
        return tree;
    }

    private static void syncIfNeeded() {
        long cacheVersion = ctx.cache().version();

        if (userTree == null || lastCacheVersion != cacheVersion) {
            logger.info(
                "Sync needed, syncing: cache version mismatch <-- {}",
                lastCacheVersion != cacheVersion
            );
            refresh();
        }
    }

    private static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (event.isKey(KeyCode.F1)) {
            sortByState.toggle();
            refresh();
        } else if (event.isKey(KeyCode.F2)) {
            orderState.toggle();
            refresh();
        } else if (event.isKey(KeyCode.F3)) {
            showCustomersState.toggle();
            refresh();
        } else if (event.isKey(KeyCode.F4)) {
            showEmployeesState.toggle();
            refresh();
        } else {
            return EventResult.UNHANDLED;
        }

        return EventResult.HANDLED;
    }

    public static void refresh() {
        logger.info("Refreshing data");
        lastCacheVersion = ctx.cache().version();

        users = ctx.cache().getUsers();

        userTree = generateHydratedTree();
    }

    public static Element render() {
        syncIfNeeded();

        return panel(
            "Users",
            row(
                toggle(sortByState)
                    .inlineChoice(true)
                    .offLabel("username")
                    .onLabel("id"),

                toggle(orderState)
                    .inlineChoice(true)
                    .offLabel("DESC")
                    .onLabel("ASC"),

                toggle(showCustomersState)
                    .inlineChoice(true),

                toggle(showEmployeesState)
                    .inlineChoice(true)
            ),
            userTree
        )
        .fill()
        .onKeyEvent(UserManager::handleKey);
    }
}
