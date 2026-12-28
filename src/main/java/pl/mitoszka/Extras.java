package pl.mitoszka;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;

public class Extras {
    private static int returnSlot = -1;
    private static int totemWait;

    static void tick(Minecraft mc) {
        Config c = Mitoszka.config;
        LocalPlayer p = mc.player;
        boolean pressed = false;
        while (Mitoszka.lungeKey.consumeClick()) pressed = true;
        if (p == null) {
            returnSlot = -1;
            return;
        }

        // Lunge Swap: tick 1 zmiana slotu i klik, tick 2 powrót
        if (returnSlot >= 0) {
            p.getInventory().setSelectedSlot(returnSlot);
            returnSlot = -1;
        } else if (pressed && c.lunge && mc.screen == null) {
            p.getInventory().setSelectedSlot(c.spearSlot);
            KeyMapping.click(KeyBindingHelper.getBoundKeyOf(mc.options.keyAttack));
            returnSlot = c.swapSlot;
        }

        // Full Bright: noktowizja tylko po stronie klienta, bez ikonki i cząsteczek
        MobEffectInstance night = p.getEffect(MobEffects.NIGHT_VISION);
        if (c.fullBright && night == null) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,
                    MobEffectInstance.INFINITE_DURATION, 0, false, false, false));
        } else if (!c.fullBright && night != null && night.isInfiniteDuration() && !night.isVisible()) {
            p.removeEffect(MobEffects.NIGHT_VISION);
        }

        if (c.autoSprint && p.input.hasForwardImpulse() && !p.isShiftKeyDown() && !p.isUsingItem()
                && !p.horizontalCollision && p.getFoodData().getFoodLevel() > 6) {
            p.setSprinting(true);
        }

        if (totemWait > 0) {
            totemWait--;
        } else if (c.autoTotem && Swapper.ready(mc) && p.getOffhandItem().isEmpty()) {
            for (int i = 9; i < 45; i++) {
                if (p.inventoryMenu.getSlot(i).getItem().is(Items.TOTEM_OF_UNDYING)) {
                    Swapper.swap(mc, i, 45);
                    totemWait = 5;
                    break;
                }
            }
        }
    }
}
