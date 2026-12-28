package pl.mitoszka;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

public class AutoFlight {
    private static final double FALL_EQUIP = 3.0;  // skok to ok. 1.25 bloku, więc go nie łapie
    private static final double FALL_FLY = 1.4;

    private static double peak;              // najwyższy punkt od oderwania od ziemi
    private static boolean wasElytra;
    private static boolean equippedInAir;
    private static boolean blocked;          // ręcznie zdjęta elytra: nie zakładaj aż do lądowania

    static void manualSwap() {
        blocked = true;
    }

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        boolean elytra = p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        boolean grounded = p.onGround() || p.isInWater() || p.onClimbable() || p.isPassenger()
                || p.getAbilities().flying || p.isSpectator();
        if (grounded) {
            peak = p.getY();
            equippedInAir = false;
            blocked = false;
            wasElytra = elytra;
            return;
        }
        peak = p.isFallFlying() ? p.getY() : Math.max(peak, p.getY());
        double fallen = peak - p.getY();
        Config c = Mitoszka.config;

        if (c.autoElytra && !blocked && !elytra && fallen > FALL_EQUIP && Swapper.ready(mc)) {
            Swapper.toggleElytra(mc);
            elytra = p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA);
        }
        if (elytra && !wasElytra) equippedInAir = true;
        wasElytra = elytra;

        if (c.autoFly && elytra && !p.isFallFlying() && (equippedInAir || fallen > FALL_FLY)
                && p.tryToStartFallFlying()) {
            p.connection.send(new ServerboundPlayerCommandPacket(
                    p, ServerboundPlayerCommandPacket.Action.START_FALL_FLYING));
            equippedInAir = false;
        }
    }
}
