package pl.mitoszka;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Hud {
    static final int ARMOR = 0, FPS = 1, COORDS = 2, MINE = 3, POPS = 4, DEATH = 5;
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("mitoszka", "hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || mc.screen instanceof HudPositionScreen) return;
            for (int id = 0; id < 6; id++) draw(g, mc, id, false);
        });
    }

    private static List<String> lines(Minecraft mc, int id, boolean preview) {
        Config c = Mitoszka.config;
        if (id == FPS) return List.of("FPS: " + mc.getFps());
        if (id == COORDS) {
            return List.of(mc.player == null ? "XYZ: 0 64 0"
                    : "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ());
        }
        if (id == MINE) return List.of("x" + (preview && mc.player == null ? 5 : Totems.mine(mc)));
        if (id == DEATH) {
            if (c.deathDim.isEmpty()) return List.of("Śmierć: 0 64 0");
            String text = "Śmierć: " + c.deathX + " " + c.deathY + " " + c.deathZ;
            if (mc.player != null && mc.level != null) {
                text += mc.level.dimension().identifier().getPath().equals(c.deathDim)
                        ? " (" + (int) Math.sqrt(mc.player.distanceToSqr(c.deathX + 0.5, c.deathY, c.deathZ + 0.5)) + "m)"
                        : " (" + c.deathDim + ")";
            }
            return List.of(text);
        }
        List<String> out = new ArrayList<>();
        Totems.pops.forEach((name, count) -> out.add(name + ": " + count + " totem"));
        if (out.isEmpty()) return List.of("Nick: 0 totem");
        return out.subList(Math.max(0, out.size() - 5), out.size());
    }

    static int width(Minecraft mc, int id) {
        if (id == ARMOR) return 46 * scale(id) / 100;
        int w = lines(mc, id, true).stream().mapToInt(mc.font::width).max().orElse(0) + 2;
        return (id == MINE ? w + 18 : w) * scale(id) / 100;
    }

    static int height(int id) {
        int h = id == ARMOR ? 72 : id == MINE ? 16 : id == POPS
                ? 10 * Math.max(1, Math.min(5, Totems.pops.size())) : 10;
        return h * scale(id) / 100;
    }

    static int scale(int id) {
        Config c = Mitoszka.config;
        return switch (id) {
            case ARMOR -> c.armorScale;
            case FPS -> c.fpsScale;
            case COORDS -> c.coordsScale;
            case MINE -> c.totScale;
            case POPS -> c.popScale;
            default -> c.deathScale;
        };
    }

    private static boolean visible(int id) {
        Config c = Mitoszka.config;
        return switch (id) {
            case FPS -> c.showFps;
            case COORDS -> c.showCoords;
            case MINE -> c.totemCount;
            case POPS -> c.totemPops && !Totems.pops.isEmpty();
            case DEATH -> c.deathPoint && !c.deathDim.isEmpty();
            default -> true;
        };
    }

    static void move(int id, int x, int y) {
        Config c = Mitoszka.config;
        switch (id) {
            case ARMOR -> { c.hudX = x; c.hudY = y; }
            case FPS -> { c.fpsX = x; c.fpsY = y; }
            case COORDS -> { c.coordsX = x; c.coordsY = y; }
            case MINE -> { c.totX = x; c.totY = y; }
            case POPS -> { c.popX = x; c.popY = y; }
            default -> { c.deathHudX = x; c.deathHudY = y; }
        }
    }

    static void draw(GuiGraphics g, Minecraft mc, int id, boolean preview) {
        if (mc.player == null && !preview) return;
        if (!preview && !visible(id)) return;
        Config c = Mitoszka.config;
        int x = switch (id) {
            case ARMOR -> c.hudX;
            case FPS -> c.fpsX;
            case COORDS -> c.coordsX;
            case MINE -> c.totX;
            case POPS -> c.popX;
            default -> c.deathHudX;
        };
        int y = switch (id) {
            case ARMOR -> c.hudY;
            case FPS -> c.fpsY;
            case COORDS -> c.coordsY;
            case MINE -> c.totY;
            case POPS -> c.popY;
            default -> c.deathHudY;
        };
        x = Math.max(0, Math.min(x, g.guiWidth() - width(mc, id)));
        y = Math.max(0, Math.min(y, g.guiHeight() - height(id)));
        float s = scale(id) / 100f;
        if (preview) g.fill(x, y, x + width(mc, id), y + height(id), 0x80A8F0C8);
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(s, s);
        if (id == ARMOR) {
            armor(g, mc, preview);
        } else if (id == MINE) {
            g.renderItem(new ItemStack(Items.TOTEM_OF_UNDYING), 0, 0);
            g.drawString(mc.font, lines(mc, id, preview).get(0), 18, 4, Theme.accent(), true);
        } else {
            int row = 1;
            for (String line : lines(mc, id, preview)) {
                g.drawString(mc.font, line, 1, row, Theme.accent(), true);
                row += 10;
            }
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
