package pl.mitoszka;

import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public class ShieldBreaker {
    private static int back = -1;

    static void register() {
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
            Config c = Mitoszka.config;
            if (c.shield && clicks > 0 && mc.hitResult instanceof EntityHitResult hit
                    && hit.getEntity() instanceof Player target && target.isBlocking()
                    && !(c.noFriendlyFire && FriendlyFire.isFriend(target))
                    && player.getInventory().getItem(c.axeSlot).is(ItemTags.AXES)) {
                player.getInventory().setSelectedSlot(c.axeSlot);
                back = c.shieldBackSlot;
            }
            return false; // cios idzie normalnie, już siekierą
        });
    }

    static void tick(Minecraft mc) {
        boolean toggled = false;
        while (Mitoszka.shieldKey.consumeClick()) toggled = !toggled;
        if (mc.player == null) {
            back = -1;
            return;
        }
        if (back >= 0) {
            mc.player.getInventory().setSelectedSlot(back);
            back = -1;
        }
        if (toggled) {
            Config c = Mitoszka.config;
            c.shield = !c.shield;
            c.save();
            mc.player.displayClientMessage(Component.literal("Shield Breaker: " + (c.shield ? "ON" : "OFF")), true);
        }
    }
}
