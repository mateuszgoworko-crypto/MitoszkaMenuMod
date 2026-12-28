package pl.mitoszka;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.Equippable;

public class Swapper {
    private static final int LIMIT = 10;
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static int cooldown;

    static boolean ready(Minecraft mc) {
        return mc.player != null && mc.gameMode != null
                && mc.player.containerMenu == mc.player.inventoryMenu
                && mc.player.inventoryMenu.getCarried().isEmpty();
    }

    private static ItemStack stack(Minecraft mc, int slot) {
        return mc.player.inventoryMenu.getSlot(slot).getItem();
    }

    private static int uses(ItemStack s) {
        return s.isDamageableItem() ? s.getMaxDamage() - s.getDamageValue() : Integer.MAX_VALUE;
    }

    private static boolean fits(ItemStack s, EquipmentSlot where) {
        Equippable e = s.get(DataComponents.EQUIPPABLE);
        return e != null && e.slot() == where;
    }

    private static void click(Minecraft mc, int slot) {
        mc.gameMode.handleInventoryMouseClick(mc.player.inventoryMenu.containerId, slot, 0, ClickType.PICKUP, mc.player);
    }

    static void swap(Minecraft mc, int from, int armorSlot) {
        click(mc, from);
        click(mc, armorSlot);
        click(mc, from);
    }

    static void toggleElytra(Minecraft mc) {
        if (!ready(mc)) return;
        boolean wearingElytra = stack(mc, 6).is(Items.ELYTRA);
        int best = -1;
        for (int i = 9; i < 45; i++) {
            ItemStack s = stack(mc, i);
            boolean wanted = wearingElytra
                    ? fits(s, EquipmentSlot.CHEST) && !s.is(Items.ELYTRA)
                    : s.is(Items.ELYTRA) && uses(s) > 1;
            // najpierw wyższa ochrona (wytrzymałość maks.), potem liczba pozostałych użyć
            if (wanted && (best < 0 || s.getMaxDamage() > stack(mc, best).getMaxDamage()
                    || s.getMaxDamage() == stack(mc, best).getMaxDamage() && uses(s) > uses(stack(mc, best)))) {
                best = i;
            }
        }
        if (best >= 0) swap(mc, best, 6);
    }

    static void tickArmor(Minecraft mc) {
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        Config c = Mitoszka.config;
        if (!c.armor || !ready(mc) || mc.player.isSpectator()) return;
        for (int part = 0; part < 4; part++) {
            ItemStack worn = stack(mc, 5 + part);
            if (worn.isEmpty() || uses(worn) > LIMIT) continue;
            int best = -1;
            for (int i = 9; i < 45; i++) {
                ItemStack s = stack(mc, i);
                if (c.slots[i] != part + 1 || !fits(s, ARMOR[part]) || uses(s) <= LIMIT) continue;
                if (s.is(Items.ELYTRA) != worn.is(Items.ELYTRA)) continue;
                if (best < 0 || uses(s) > uses(stack(mc, best))) best = i;
            }
            if (best >= 0) {
                swap(mc, best, 5 + part);
                cooldown = 10;
                return;
            }
        }
    }
}
