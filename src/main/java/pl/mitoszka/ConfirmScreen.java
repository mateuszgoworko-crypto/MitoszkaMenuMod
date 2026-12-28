package pl.mitoszka;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Potwierdzenie: Enter = tak, ESC = anuluj. */
public class ConfirmScreen extends Screen {
    private final Screen back;
    private final Runnable action;
    private boolean armed;   // false, gdy trzeba najpierw puścić Enter

    public ConfirmScreen(String question, Screen back, Runnable action, boolean armed) {
        super(Component.literal(question));
        this.back = back;
        this.action = action;
        this.armed = armed;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        int x = width / 2, y = height / 2 - 20;
        g.fill(x - 92, y, x + 92, y + 40, Theme.bg(1));
        g.drawCenteredString(font, title, x, y + 8, 0xFFFFFFFF);
        g.drawCenteredString(font, "Enter = tak   ESC = anuluj", x, y + 24, Theme.accent());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, minecraft.level == null ? 0xFF0B1220 : 0x60000000);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
            if (armed) {
                action.run();
                onClose();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        armed = true;
        return super.keyReleased(event);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(back);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
