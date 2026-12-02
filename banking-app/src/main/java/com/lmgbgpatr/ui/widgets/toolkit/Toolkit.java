package com.lmgbgpatr.ui.widgets.toolkit;

import com.lmgbgpatr.ui.widgets.toolkit.custom.ToggleElement;

import dev.tamboui.widgets.toggle.ToggleState;

public class Toolkit {

    public static ToggleElement toggle() {
        return new ToggleElement();
    }

    public static ToggleElement toggle(ToggleState state) {
        return new ToggleElement(state);
    }
}
