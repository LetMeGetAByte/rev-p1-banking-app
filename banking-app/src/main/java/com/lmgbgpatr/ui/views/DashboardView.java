package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;

import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;
import com.lmgbgpatr.ui.widgets.AccountManager;
import com.lmgbgpatr.ui.widgets.dashboard.ProfileManager;
import com.lmgbgpatr.ui.widgets.service.LogViewer;
import com.lmgbgpatr.ui.widgets.service.NoteViewer;
import com.lmgbgpatr.ui.widgets.service.UserManager;

import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyCode;
import dev.tamboui.tui.event.KeyEvent;

public class DashboardView extends Renderable {

    private static final String[] EMPLOYEE_PANES = {
        UserManager.USER_TREE_ID,
        NoteViewer.DASHBOARD_TREE_ID,
        LogViewer.LOG_TREE_ID
    };
    private static int activePane = 0;

    private static EventResult handleEmployeePaneSwitch(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Dashboard)) return EventResult.UNHANDLED;

        if (event.isKey(KeyCode.F2)) {
            activePane = (activePane + 1) % EMPLOYEE_PANES.length;
            ctx.focus(EMPLOYEE_PANES[activePane]);
            return EventResult.HANDLED;
        }
        return EventResult.UNHANDLED;
    }

    private static Element renderCustomer() {
        return row(
            AccountManager.render(),
            ProfileManager.render()
        )
        .fill();
    }

    private static Element renderEmployee() {
        return row(
            UserManager.render(DashboardView::handleEmployeePaneSwitch),
            column(
                NoteViewer.render(DashboardView::handleEmployeePaneSwitch),
                LogViewer.render(DashboardView::handleEmployeePaneSwitch)
            ).fill()
        ).fill();
    }
    
    private static void logout() {
        ctx.authService().logout();
        ctx.setSelectedAccountID(-1);
        ctx.setSelectedUserID(-1);
        AccountManager.reset();
        ctx.cache().markStale();
        activePane = 0;
    }

    public static Element render() {
        return panel(
            ctx.authService().isEmployee()
            ? renderEmployee()
            : renderCustomer()
        )
        .fill()
        .borderless()
        .onKeyEvent(event -> {
            if (event.isCancel() && ctx.peekView().equals(ViewState.Dashboard)) {
                logout();
                return EventResult.HANDLED;
            } else if (ctx.authService().isEmployee() && event.isKey(KeyCode.F2)) {
                return handleEmployeePaneSwitch(event);
            }

            return EventResult.UNHANDLED;
        });
    }
}
