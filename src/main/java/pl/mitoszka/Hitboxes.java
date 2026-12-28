package pl.mitoszka;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;

/** Grube hitboxy graczy: szary, czerwony, gdy celujesz i możesz uderzyć; dla wpisanych nicków zielony, w tej sytuacji żółty. */
public class Hitboxes {
    private static final float WIDTH = 7f;

    public static void draw() {
        Minecraft mc = Minecraft.getInstance();
        Config c = Mitoszka.config;
        if (!c.hitboxes || mc.level == null || mc.player == null) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        for (AbstractClientPlayer p : mc.level.players()) {   // tylko gracze, bez mobów
            if (p == mc.player || p.isSpectator() || p.isInvisible() || !p.isAlive()) continue;
            AABB box = p.getBoundingBox().move(p.getPosition(partial).subtract(p.position()));
            String name = p.getGameProfile().name();
            boolean friend = c.hitboxFriends.stream().anyMatch(name::equalsIgnoreCase);
            // gra sama sprawdza zasięg, ściany i celownik
            boolean aimed = mc.hitResult instanceof EntityHitResult hit && hit.getEntity() == p;
            int color = friend ? (aimed ? 0xFFFFE020 : 0xFF20FF40) : (aimed ? 0xFFFF2020 : 0xFFA0A0A0);
            GizmoProperties drawn = Gizmos.cuboid(box, GizmoStyle.stroke(color, WIDTH));
            if (c.hitboxWalls) drawn.setAlwaysOnTop();
        }
    }
}
