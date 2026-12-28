package pl.mitoszka;

import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public class FriendlyFire {
    static void register() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
                level.isClientSide() && entity instanceof Player other && isFriend(other)
                        && active(player.getItemInHand(hand))
                        ? InteractionResult.FAIL : InteractionResult.PASS);

        // włócznia nie wybiera celu po stronie klienta, więc blokujemy sam cios
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> {
            ItemStack s = player.getMainHandItem();
            if (clicks == 0 || mc.level == null || !s.has(DataComponents.PIERCING_WEAPON) || !active(s)) return false;
            Vec3 eye = player.getEyePosition();
            Vec3 end = eye.add(player.getViewVector(1f).scale(5.5));
            for (Player other : mc.level.players()) {
                if (other != player && isFriend(other)
                        && other.getBoundingBox().inflate(0.3).clip(eye, end).isPresent()) return true;
            }
            return false;
        });
    }

    static boolean isFriend(Player p) {
        return Mitoszka.config.friends.stream().anyMatch(n -> n.equalsIgnoreCase(p.getScoreboardName()));
    }

    private static boolean active(ItemStack s) {
        Config c = Mitoszka.config;
        if (!c.noFriendlyFire) return false;
        return !c.weaponsOnly || s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES)
                || s.is(Items.MACE) || s.has(DataComponents.PIERCING_WEAPON);
    }
}
