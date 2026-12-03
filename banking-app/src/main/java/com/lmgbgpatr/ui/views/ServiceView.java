package com.lmgbgpatr.ui.views;

import static com.lmgbgpatr.ui.widgets.toolkit.Toolkit.toggle;
import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;
import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;
import static dev.tamboui.toolkit.Toolkit.text;
import static dev.tamboui.toolkit.Toolkit.tree;

import com.lmgbgpatr.dto.AccountStanding;
import com.lmgbgpatr.model.Account;
import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.NotifyState;
import com.lmgbgpatr.ui.states.ViewState;
import com.lmgbgpatr.ui.widgets.AccountManager;
import com.lmgbgpatr.ui.widgets.service.UserDetails;
import com.lmgbgpatr.ui.widgets.toolkit.custom.ToggleElement;

import dev.tamboui.style.Color;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.TreeElement;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;
import dev.tamboui.widgets.toggle.ToggleState;
import dev.tamboui.widgets.tree.TreeNode;

public class ServiceView extends Renderable {

    private static final String ACTIONS_TREE_ID = "service-actions-tree";

    private static final ToggleState freezeToggleState = new ToggleState(false);
    private static TreeElement<ToggleElement> actionsTree;

    private static TreeElement<ToggleElement> buildActionsTree() {
        TreeElement<ToggleElement> t = tree();
        t.id(ACTIONS_TREE_ID)
            .focusable()
            .highlightColor(Color.CYAN)
            .nodeRenderer(node -> node.data() != null
                ? row(text(node.label() + ": "), node.data())
                : text(node.label()));

        t.add(TreeNode.of(
            "Freeze Account",
            toggle(freezeToggleState)
                .inlineChoice(true)
                .offLabel("GOOD")
                .onLabel("FROZEN")
        ).leaf());
        t.add(TreeNode.<ToggleElement>of("Wire Transfer").leaf());
        t.add(TreeNode.<ToggleElement>of("Add Note").leaf());
        t.add(TreeNode.<ToggleElement>of("Flag Suspicious Activity").leaf());
        t.add(TreeNode.<ToggleElement>of("Open Account View").leaf());

        return t;
    }

    private static Account requireSelectedAccount() {
        Account selected = AccountManager.getSelectedAccount();
        if (selected == null) {
            ctx.postNotify(new NotifyState("Service", "This customer has no accounts to act on.", true));
            return null;
        }
        ctx.setSelectedAccountID(selected.id());
        return selected;
    }

    private static void triggerFreezeToggle() {
        Account selected = requireSelectedAccount();
        if (selected == null) {
            return;
        }
        if (selected.standing() == AccountStanding.CLOSED) {
            ctx.postNotify(new NotifyState("Account", "Cannot freeze or unfreeze a closed account.", true));
            return;
        }
        if (selected.standing() == AccountStanding.FROZEN) {
            NoteView.openUnfreezeAccount(selected.id());
        } else {
            NoteView.openFreezeAccount(selected.id());
        }
    }

    private static EventResult handleActionsKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Service)) return EventResult.UNHANDLED;

        if (event.isCancel()) {
            AccountManager.reset();
            ctx.popView();
            return EventResult.HANDLED;
        }

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(AccountManager.ACCOUNT_MANAGER_ID);
            return EventResult.HANDLED;
        }

        if ((event.isConfirm() || event.isRight() || event.isLeft())
                && actionsTree != null
                && actionsTree.selectedNode() != null) {
            String label = actionsTree.selectedNode().label();
            switch (label) {
                case "Freeze Account" -> {
                    triggerFreezeToggle();
                    return EventResult.HANDLED;
                }
                case "Wire Transfer" -> {
                    if (event.isConfirm() || event.isRight()) {
                        if (requireSelectedAccount() != null) {
                            ctx.pushView(ViewState.Transfer);
                        }
                        return EventResult.HANDLED;
                    }
                }
                case "Add Note" -> {
                    if (event.isConfirm() || event.isRight()) {
                        Account selected = requireSelectedAccount();
                        if (selected != null) {
                            NoteView.openAddNote(selected.id());
                        }
                        return EventResult.HANDLED;
                    }
                }
                case "Flag Suspicious Activity" -> {
                    if (event.isConfirm() || event.isRight()) {
                        Account selected = requireSelectedAccount();
                        if (selected != null) {
                            NoteView.openFlagSuspicious(selected.id(), null);
                        }
                        return EventResult.HANDLED;
                    }
                }
                case "Open Account View" -> {
                    if (event.isConfirm() || event.isRight()) {
                        if (requireSelectedAccount() != null) {
                            ctx.pushView(ViewState.Account);
                        }
                        return EventResult.HANDLED;
                    }
                }
                default -> {}
            }
        }

        return EventResult.UNHANDLED;
    }

    private static EventResult handleAccountManagerKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Service)) return EventResult.UNHANDLED;

        if (event.isKey(KeyCode.F1)) {
            ctx.focus(ACTIONS_TREE_ID);
            return EventResult.HANDLED;
        }

        return EventResult.UNHANDLED;
    }

    private static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Service)) return EventResult.UNHANDLED;

        if (event.isCancel()) {
            AccountManager.reset();
            ctx.popView();
        } else if (event.isKey(KeyCode.F1)) {
            ctx.focus(ACTIONS_TREE_ID);
        } else {
            return EventResult.UNHANDLED;
        }

        return EventResult.HANDLED;
    }

    public static Element render() {
        if (!ctx.authService().isEmployee()) {
            ctx.popView();
            return EmptyView.render();
        }

        AccountManager.disableCreate();
        AccountManager.setParentView(ViewState.Service);

        if (actionsTree == null) {
            actionsTree = buildActionsTree();
        }

        Element accountManagerEl = AccountManager.render(ServiceView::handleAccountManagerKey);
        Account selected = AccountManager.getSelectedAccount();
        freezeToggleState.setValue(selected != null && selected.standing() == AccountStanding.FROZEN);

        String targetHint = selected != null
            ? String.format("Actions for Acc #%d (%s) [F1 switch]", selected.id(), selected.standing())
            : "Actions (No account selected) [F1 switch]";

        return dialog(
            "Service",
            column(
                UserDetails.render(),
                accountManagerEl,
                panel(
                    targetHint,
                    applyTreeFocus(actionsTree, ACTIONS_TREE_ID).onKeyEvent(ServiceView::handleActionsKey)
                )
                .rounded()
                .length(7)
            )
        )
        .minWidth(Math.max(52, Math.max(UserDetails.getWidth(), AccountManager.getWidth())))
        .onKeyEvent(ServiceView::handleKey);
    }
}
