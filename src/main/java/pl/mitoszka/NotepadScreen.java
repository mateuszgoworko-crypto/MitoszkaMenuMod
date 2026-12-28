package pl.mitoszka;

import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class NotepadScreen extends Screen {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("mitoszka-notes.txt");
    private final Screen back;
    private MultiLineEditBox box;
    private String text = "";

    public NotepadScreen(Screen back) {
        super(Component.literal("Notepad"));
        this.back = back;
        try {
            if (Files.exists(FILE)) text = Files.readString(FILE);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void init() {
        if (box != null) text = box.getValue();
        box = MultiLineEditBox.builder().setX(16).setY(24).build(font, width - 32, height - 40, title);
        box.setValue(text);
        addRenderableWidget(box);
        setInitialFocus(box);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        g.drawString(font, "Notepad  (ESC = zapisz i wróć)", 16, 10, Theme.accent(), true);
        super.render(g, mx, my, delta);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {
        g.fill(0, 0, width, height, minecraft.level == null ? 0xFF0B1220 : 0xC0000000);
    }

    @Override
    public void removed() {
        if (box == null) return;
        try {
            Files.writeString(FILE, box.getValue());
        } catch (Exception e) {
            e.printStackTrace();
        }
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
