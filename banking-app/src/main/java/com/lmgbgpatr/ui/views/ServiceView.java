package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.column;
import static dev.tamboui.toolkit.Toolkit.dialog;

import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;
import com.lmgbgpatr.ui.widgets.AccountDetails;
import com.lmgbgpatr.ui.widgets.dashboard.AccountManager;
import com.lmgbgpatr.ui.widgets.service.UserDetails;

import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;

public class ServiceView extends Renderable {

    private static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Service)) return EventResult.UNHANDLED;

        if (event.isCancel()) {
            AccountManager.reset();
            ctx.popView();
        } else {
            return EventResult.UNHANDLED;
        }

        return EventResult.HANDLED;
    }

    public static Element render() {
        AccountManager.disableCreate();
        AccountManager.setParentView(ViewState.Service);
        
        return dialog(
            "Service",
            column(
                UserDetails.render(),
                AccountManager.render()
            )
        )
        .minWidth(Math.max(UserDetails.getWidth(), AccountManager.getWidth()))
        .onKeyEvent(ServiceView::handleKey);
    }
}
