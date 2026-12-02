package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.panel;
import static dev.tamboui.toolkit.Toolkit.row;

import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;
import com.lmgbgpatr.ui.widgets.dashboard.AccountManager;
import com.lmgbgpatr.ui.widgets.dashboard.ProfileManager;
import com.lmgbgpatr.ui.widgets.dashboard.UserManager;

import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;

public class DashboardView extends Renderable {

    private static Element renderCustomer() {
        return row(
            AccountManager.render(),
            ProfileManager.render()
        )
        .fill();
    }

    private static Element renderEmployee() {
        return row(
            UserManager.render()
        ).fill();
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
                ctx.quit();
            }

            return EventResult.UNHANDLED;
        });
    }
}
