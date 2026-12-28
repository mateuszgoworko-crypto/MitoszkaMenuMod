package pl.mitoszka;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Przycisk z zieloną książką. */
public class BookButton extends AbstractWidget {
    private final Runnable action;

    public BookButton(int x, int y, String name, Runnable action) {
        super(x, y, 20, 18, Component.literal(name));
        this.action = action;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float delta) {
        g.fill(getX(), getY(), getX() + width, getY() + height, isHovered() ? 0xFF3A8A4A : 0xFF1E5A2E);
        g.renderItem(new ItemStack(Items.KNOWLEDGE_BOOK), getX() + 2, getY() + 1);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        action.run();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
