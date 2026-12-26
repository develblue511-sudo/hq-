package dev.pvphqtiers.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.function.Consumer;

abstract class BaseScreen extends Screen {
    protected final Screen parent;

    protected BaseScreen(Screen parent, String title) {
        super(Text.literal(title));
        this.parent = parent;
    }

    protected ButtonWidget button(String label, int x, int y, int width, Consumer<ButtonWidget> action) {
        return addDrawableChild(ButtonWidget.builder(Text.literal(label), action::accept)
                .dimensions(x, y, width, 20).build());
    }

    protected TextFieldWidget field(int x, int y, int width, String value, int maxLength, String hint) {
        TextFieldWidget field = new TextFieldWidget(textRenderer, x, y, width, 18, Text.literal(hint));
        field.setMaxLength(maxLength);
        field.setText(value);
        field.setPlaceholder(Text.literal(hint));
        return addDrawableChild(field);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
