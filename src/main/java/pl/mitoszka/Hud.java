package pl.mitoszka;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class Hud {
    static final int ARMOR = 0, FPS = 1, COORDS = 2;
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("mitoszka", "hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || mc.screen instanceof HudPositionScreen) return;
            for (int id = 0; id < 3; id++) draw(g, mc, id, false);
        });
    }

    private static String text(Minecraft mc, int id) {
        return id == FPS ? "FPS: " + mc.getFps()
                : mc.player == null ? "XYZ: 0 64 0"
                : "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
    }

    static int width(Minecraft mc, int id) {
        return (id == ARMOR ? 46 : mc.font.width(text(mc, id)) + 2) * scale(id) / 100;
    }

    static int height(int id) {
        return (id == ARMOR ? 72 : 10) * scale(id) / 100;
    }

    static int scale(int id) {
        Config c = Mitoszka.config;
        return id == ARMOR ? c.armorScale : id == FPS ? c.fpsScale : c.coordsScale;
    }

    static void draw(GuiGraphics g, Minecraft mc, int id, boolean preview) {
        if (mc.player == null && !preview) return;
        Config c = Mitoszka.config;
        if (!preview && (id == FPS && !c.showFps || id == COORDS && !c.showCoords)) return;
        int x = id == ARMOR ? c.hudX : id == FPS ? c.fpsX : c.coordsX;
        int y = id == ARMOR ? c.hudY : id == FPS ? c.fpsY : c.coordsY;
        x = Math.max(0, Math.min(x, g.guiWidth() - width(mc, id)));
        y = Math.max(0, Math.min(y, g.guiHeight() - height(id)));
        float s = scale(id) / 100f;
        if (preview) g.fill(x, y, x + width(mc, id), y + height(id), 0x80A8F0C8);
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(s, s);
        if (id == ARMOR) {
            armor(g, mc, preview);
        } else {
            g.drawString(mc.font, text(mc, id), 1, 1, Theme.accent(), true);
        }
        g.pose().popMatrix();
    }

    private static void armor(GuiGraphics g, Minecraft mc, boolean preview) {
        Config c = Mitoszka.config;
        if (mc.player == null) return;
        for (int i = 0; i < 4; i++) {
            ItemStack s = mc.player.getItemBySlot(SLOTS[i]);
            if (s.isEmpty() || !s.isDamageableItem()) continue;
            int left = s.getMaxDamage() - s.getDamageValue();
            boolean warn = c.armor && left <= c.warn;
            if (!c.armorHud && !warn && !preview) continue;
            int row = i * 18;
            g.renderItem(s, 0, row);
            g.drawString(mc.font, String.valueOf(left), 19, row + 4, warn ? 0xFFFF5050 : 0xFFFFFFFF, true);
            if (warn) g.drawString(mc.font, "!", 40, row + 4, 0xFFFF2020, true);
        }
    }
}
