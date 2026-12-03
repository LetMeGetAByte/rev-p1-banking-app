package com.lmgbgpatr.ui;

import static dev.tamboui.toolkit.Toolkit.panel;

import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.toolkit.element.Element;
import dev.tamboui.toolkit.elements.TreeElement;

public abstract class Renderable {

    private static final Style FOCUSED_TREE_HIGHLIGHT = Style.EMPTY.fg(Color.CYAN).bold();

    protected static AppContext ctx;

    protected Renderable() {}

    public static void setApp(AppContext appContext) {
        ctx = appContext;
    }

    protected static <T> TreeElement<T> applyTreeFocus(TreeElement<T> tree, String id) {
        boolean focused = ctx != null && ctx.isFocused(id);
        return tree
            .highlightStyle(focused ? FOCUSED_TREE_HIGHLIGHT : Style.EMPTY)
            .highlightSymbol(focused ? "> " : "  ");
    }

    public static Element render() {
        return panel();
    }
}
