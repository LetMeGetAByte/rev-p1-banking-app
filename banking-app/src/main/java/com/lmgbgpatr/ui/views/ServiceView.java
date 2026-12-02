package com.lmgbgpatr.ui.views;

import static dev.tamboui.toolkit.Toolkit.dialog;

import com.lmgbgpatr.ui.Renderable;
import com.lmgbgpatr.ui.states.ViewState;

import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.event.EventResult;
import dev.tamboui.tui.event.KeyEvent;

public class ServiceView extends Renderable {

    private static EventResult handleKey(KeyEvent event) {
        if (!ctx.peekView().equals(ViewState.Service)) return EventResult.UNHANDLED;

        if (event.isCancel()) {
            ctx.quit();
        } else {
            return EventResult.UNHANDLED;
        }

        return EventResult.HANDLED;
    }

    public static Element render() {
        return dialog(
            "Service"
        ).onKeyEvent(ServiceView::handleKey);
    }
}
