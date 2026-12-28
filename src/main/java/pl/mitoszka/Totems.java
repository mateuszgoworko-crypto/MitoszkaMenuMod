package pl.mitoszka;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

/** Zbite totemy przeciwników, Twoje totemy i punkt śmierci. */
public class Totems {
    /** nick -> ile totemów mu zbiłeś */
    static final Map<String, Integer> pops = new LinkedHashMap<>();
    private static final Map<UUID, Long> lastHit = new HashMap<>();
    private static boolean wasDead;

    public static void onDamage(int entityId, int causeId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || causeId != mc.player.getId()) return;
        if (mc.level.getEntity(entityId) instanceof Player p && p != mc.player) {
            lastHit.put(p.getUUID(), System.currentTimeMillis());
        }
    }

    public static void onPop(Entity entity) {
        if (!(entity instanceof Player p) || p == Minecraft.getInstance().player) return;
        Long hit = lastHit.get(p.getUUID());
        // liczy tylko, jeśli to Ty zadałeś mu obrażenia w ostatnich 5 sekundach
        if (hit == null || System.currentTimeMillis() - hit > 5000) return;
        String name = p.getGameProfile().name();
        Integer before = pops.remove(name);   // ostatnio zbity ląduje na końcu listy
        pops.put(name, before == null ? 1 : before + 1);
    }

    static int mine(Minecraft mc) {
        if (mc.player == null) return 0;
        int count = 0;
        var inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            var stack = inv.getItem(i);
            if (stack.is(Items.TOTEM_OF_UNDYING)) count += stack.getCount();
        }
        return count;
    }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            pops.clear();
            lastHit.clear();
            wasDead = false;
            return;
        }
        boolean dead = mc.player.isDeadOrDying();
        Config c = Mitoszka.config;
        if (dead && !wasDead && c.deathPoint) {
            c.deathX = mc.player.getBlockX();
            c.deathY = mc.player.getBlockY();
            c.deathZ = mc.player.getBlockZ();
            c.deathDim = mc.level.dimension().identifier().getPath();
            c.save();
            mc.player.displayClientMessage(Component.literal(
                    "Zginąłeś na: " + c.deathX + " " + c.deathY + " " + c.deathZ + " (" + c.deathDim + ")"), false);
        }
        wasDead = dead;
    }
}
