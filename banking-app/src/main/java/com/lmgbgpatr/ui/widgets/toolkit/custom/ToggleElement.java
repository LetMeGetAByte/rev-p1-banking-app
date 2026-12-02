package com.lmgbgpatr.ui.widgets.toolkit.custom;

import dev.tamboui.layout.Rect;
import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.terminal.Frame;
import dev.tamboui.text.CharWidth;
import dev.tamboui.toolkit.element.RenderContext;
import dev.tamboui.toolkit.element.Size;
import dev.tamboui.toolkit.element.StyledElement;
import dev.tamboui.widgets.block.Borders;
import dev.tamboui.widgets.block.Title;
import dev.tamboui.widgets.toggle.Toggle;
import dev.tamboui.widgets.toggle.ToggleState;

/**
 * A DSL wrapper for the Toggle widget.
 */
public final class ToggleElement extends StyledElement<ToggleElement> {
    
    private Color offColor = Color.RESET;
    private Color onColor = Color.RESET;
    private Color selectedColor = Color.RESET;
    private Color unselectedColor = Color.RESET;
    private String offLabel = "NO";
    private String onLabel = "YES";
    private String offSymbol = "[OFF]";
    private String onSymbol = "[ON]";
    private String separator = " | ";
    private boolean inlineChoice = false;
    
    private ToggleState state;

    public ToggleElement() {
        this.state = new ToggleState();
    }

    public ToggleElement(ToggleState state) {
        this.state = state != null ? state : new ToggleState();
    }

    @Override
    public boolean isFocusable() {
        return false;
    }

    public ToggleElement state(ToggleState state) {
        this.state = state != null ? state : new ToggleState();
        return this;
    }

    public ToggleElement offColor(Color color) {
        this.offColor = color;
        return this;
    }

    public ToggleElement onColor(Color color) {
        this.onColor = color;
        return this;
    }

    public ToggleElement selectedColor(Color color) {
        this.selectedColor = color;
        return this;
    }

    public ToggleElement unselectedColor(Color color) {
        this.unselectedColor = color;
        return this;
    }

    public ToggleElement offLabel(String label) {
        this.offLabel = label;
        return this;
    }

    public ToggleElement onLabel(String label) {
        this.onLabel = label;
        return this;
    }

    public ToggleElement offSymbol(String symbol) {
        this.offSymbol = symbol;
        return this;
    }

    public ToggleElement onSymbol(String symbol) {
        this.onSymbol = symbol;
        return this;
    }

    public ToggleElement separator(String separator) {
        this.separator = separator;
        return this;
    }

    public ToggleElement inlineChoice(boolean inlineChoice) {
        this.inlineChoice = inlineChoice;
        return this;
    }

    @Override
    public Size preferredSize(int availableWidth, int availableHeight, RenderContext context) {
        String offLbl = offLabel != null ? offLabel : "";
        String onLbl = onLabel != null ? onLabel : "";
        String offSym = offSymbol != null ? offSymbol : "";
        String onSym = onSymbol != null ? onSymbol : "";

        int offSymWidth = CharWidth.of(offSym);
        int onSymWidth = CharWidth.of(onSym);

        int width;
        if (inlineChoice) {
            String sep = separator != null ? separator : "";
            int symbolsWidth = (offSymWidth > 0 ? offSymWidth + 1 : 0)
                            + (onSymWidth > 0 ? onSymWidth + 1 : 0);
            width = symbolsWidth + CharWidth.of(onLbl) + CharWidth.of(sep) + CharWidth.of(offLbl);
        } else {
            int offWidth = offSymWidth + (offLbl.isEmpty() ? 0 : 1 + CharWidth.of(offLbl));
            int onWidth = onSymWidth + (onLbl.isEmpty() ? 0 : 1 + CharWidth.of(onLbl));
            width = Math.max(offWidth, onWidth);
        }

        return Size.of(width, 1);
    }

    @Override
    protected void renderContent(Frame frame, Rect area, RenderContext context) {
        if (area.isEmpty()) {
            return;
        }

        Toggle.Builder builder = Toggle.builder()
            .style(context.currentStyle())
            .inlineChoice(inlineChoice)
            .offColor(offColor)
            .onColor(onColor)
            .offSymbol(offSymbol)
            .onSymbol(onSymbol)
            .offLabel(offLabel)
            .onLabel(onLabel)
            .selectedColor(selectedColor)
            .unselectedColor(unselectedColor)
            .separator(separator);

        Toggle widget = builder.build();

        frame.renderStatefulWidget(widget, area, state);
    }
}
