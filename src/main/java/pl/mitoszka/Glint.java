package pl.mitoszka;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.io.InputStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Zmienia świecenie enchantu przez podmianę tekstur glintu (bez mixinów). */
public class Glint {
    public static final String[] NAMES = {"Oryginalny", "Czerwony", "Zielony", "Niebieski", "Żółty", "Różowy", "Turkus", "Biały"};
    public static final int[] COLORS = {0, 0xFF3030, 0x30FF60, 0x3070FF, 0xFFE030, 0xFF50C0, 0x30FFE0, 0xFFFFFF};

    private static class Repeating extends DynamicTexture {
        Repeating(String name, NativeImage image) {
            super(() -> name, image);
            this.sampler = RenderSystem.getSamplerCache().getRepeat(FilterMode.LINEAR);
        }
    }

    static void apply() {
        recolor("textures/misc/enchanted_glint_item.png");
        recolor("textures/misc/enchanted_glint_armor.png");
    }

    private static void recolor(String path) {
        Minecraft mc = Minecraft.getInstance();
        Identifier id = Identifier.withDefaultNamespace(path);
        Config c = Mitoszka.config;
        try (InputStream in = mc.getResourceManager().getResourceOrThrow(id).open()) {
            NativeImage img = NativeImage.read(in);
            float power = c.hideGlint ? 0f : c.strength / 100f;
            int tint = COLORS[Math.floorMod(c.color, COLORS.length)];
            for (int x = 0; x < img.getWidth(); x++) {
                for (int y = 0; y < img.getHeight(); y++) {
                    int p = img.getPixel(x, y);
                    int r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
                    if (c.color != 0) {
                        int light = Math.max(r, Math.max(g, b));
                        r = light * (tint >> 16 & 255) / 255;
                        g = light * (tint >> 8 & 255) / 255;
                        b = light * (tint & 255) / 255;
                    }
                    r = Math.min(255, (int) (r * power));
                    g = Math.min(255, (int) (g * power));
                    b = Math.min(255, (int) (b * power));
                    img.setPixel(x, y, p & 0xFF000000 | r << 16 | g << 8 | b);
                }
            }
            mc.getTextureManager().register(id, new Repeating(path, img));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
