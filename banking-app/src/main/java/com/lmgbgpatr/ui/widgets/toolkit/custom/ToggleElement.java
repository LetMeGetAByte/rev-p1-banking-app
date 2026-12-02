package com.lmgbgpatr.ui.widgets.toolkit.custom;

import dev.tamboui.layout.Rect;
import dev.tamboui.style.Color;
import dev.tamboui.style.Style;
import dev.tamboui.terminal.Frame;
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

    private String offLabel = Toggle.DEFAULT_OFF_LABEL;
    private String onLabel = Toggle.DEFAULT_ON_LABEL;
    private String offSymbol = Toggle.DEFAULT_OFF_SYMBOL;
    private String onSymbol = Toggle.DEFAULT_ON_SYMBOL;
    private String separator = Toggle.DEFAULT_SEPARATOR;
    private boolean inline = false;
    
    private ToggleState state;
    private Color offColor = Color.RESET;
    private Color onColor = Color.RESET;
    private Color selectedColor = Color.RESET;
    private Color unselectedColor = Color.RESET;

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

    @Override
    public Size preferredSize(int availableWidth, int availableHeight, RenderContext context) {
        int width = (state.isOn() ? onSymbol : offSymbol).length();
        int height = 1;
        return Size.of(width, height);
    }

    @Override
    protected void renderContent(Frame frame, Rect area, RenderContext context) {
        if (area.isEmpty()) {
            return;
        }

        Toggle.Builder builder = Toggle.builder()
            .style(context.currentStyle())
            .inlineChoice(inline)
            .offColor(offColor)
            .onColor(onColor)
            .offSymbol(offSymbol)
            .onSymbol(onSymbol)
            .offLabel(offLabel)
            .onLabel(onLabel)
            .separator(separator);

        Toggle widget = builder.build();

        frame.renderStatefulWidget(widget, area, state);
    }
}
