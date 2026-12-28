package pl.mitoszka;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class Panic {
    /** Wszystkie ustawienia i bindy wracają do domyślnych. */
    static void resetAll() {
        Minecraft mc = Minecraft.getInstance();
        Freecam.stop(mc);
        Mitoszka.config = new Config();
        Mitoszka.config.save();
        for (KeyMapping key : new KeyMapping[] {Mitoszka.menuKey, Mitoszka.elytraKey, Mitoszka.lungeKey,
                Mitoszka.shieldKey, Mitoszka.panicKey, Mitoszka.freecamKey, Mitoszka.itemKey}) {
            key.setKey(key.getDefaultKey());
        }
        KeyMapping.resetMapping();
        mc.options.save();
        Skin.apply("");
        Glint.apply();
    }

    static void disableAll(Minecraft mc) {
        Config c = Mitoszka.config;
        c.elytra = c.armor = c.armorHud = c.lunge = c.shield = false;
        c.autoElytra = c.autoFly = c.autoLogin = c.autoSprint = c.autoTotem = false;
        c.noFriendlyFire = c.fullBright = c.showFps = c.showCoords = false;
        c.hideGlint = false;
        c.hitboxes = c.seeLava = c.itemSwap = false;
        c.lowFire = c.deathPoint = c.totemPops = c.totemCount = false;
        c.customFov = c.craftHelper = c.potionHelper = false;
        Freecam.stop(mc);
        c.color = 0;
        c.strength = 100;
        c.skin = "";
        Skin.apply("");
        c.save();
        Glint.apply();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.literal("Mitoszka: wszystko wyłączone"), true);
        }
    }
}
