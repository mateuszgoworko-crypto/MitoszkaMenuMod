package pl.mitoszka;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudPositionScreen extends Screen {
    private final Screen parent;
    private final int id;

    public HudPositionScreen(Screen parent, int id) {
        super(Component.literal("Pozycja HUD"));
        this.id = id;
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.drawCenteredString(font, "Kliknij lub przeciągnij. ESC = zapisz", width / 2, height / 2, 0xFFFFFFFF);
        Hud.draw(g, minecraft, id, true);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, minecraft.level == null ? 0xFF0B1220 : 0x60000000);
    }

    private void move(MouseButtonEvent e) {
        Config c = Mitoszka.config;
        int w = Hud.width(minecraft, id), h = Hud.height(id);
        int x = Math.max(0, Math.min((int) e.x() - w / 2, width - w));
        int y = Math.max(0, Math.min((int) e.y() - h / 2, height - h));
        if (id == Hud.ARMOR) {
            c.hudX = x;
            c.hudY = y;
        } else if (id == Hud.FPS) {
            c.fpsX = x;
            c.fpsY = y;
        } else {
            c.coordsX = x;
            c.coordsY = y;
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        move(e);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        move(e);
        return true;
    }

    @Override
    public void onClose() {
        Mitoszka.config.save();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
