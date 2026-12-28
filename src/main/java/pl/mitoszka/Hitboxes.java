package pl.mitoszka;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.gizmos.GizmoProperties;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Grube hitboxy graczy: szary/czerwony, a dla wpisanych nicków zielony/żółty. */
public class Hitboxes {
    private static final float WIDTH = 7f;

    public static void draw() {
        Minecraft mc = Minecraft.getInstance();
        Config c = Mitoszka.config;
        if (!c.hitboxes || mc.level == null || mc.player == null) return;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 eyes = mc.player.getEyePosition(partial);
        double range = mc.player.entityInteractionRange();
        Vec3 lookEnd = eyes.add(mc.player.getViewVector(partial).scale(128));
        for (AbstractClientPlayer p : mc.level.players()) {   // tylko gracze, bez mobów
            if (p == mc.player || p.isSpectator() || p.isInvisible() || !p.isAlive()) continue;
            AABB box = p.getBoundingBox().move(p.getPosition(partial).subtract(p.position()));
            boolean hittable = distanceSqr(box, eyes) <= range * range && mc.player.hasLineOfSight(p);
            String name = p.getGameProfile().name();
            boolean friend = c.hitboxFriends.stream().anyMatch(name::equalsIgnoreCase);
            int color = friend ? (hittable ? 0xFFFFE020 : 0xFF20FF40) : (hittable ? 0xFFFF2020 : 0xFFA0A0A0);
            // celownik na graczu: hitbox dostaje półprzezroczyste wypełnienie w swoim kolorze
            boolean aimed = box.clip(eyes, lookEnd).isPresent() && (c.hitboxWalls || mc.player.hasLineOfSight(p));
            GizmoStyle style = aimed
                    ? GizmoStyle.strokeAndFill(0xFFFFFFFF, WIDTH, (color & 0x00FFFFFF) | 0x70000000)
                    : GizmoStyle.stroke(color, WIDTH);
            GizmoProperties drawn = Gizmos.cuboid(box, style);
            if (c.hitboxWalls) drawn.setAlwaysOnTop();
        }
    }

    /** Odległość (do kwadratu) od oczu do najbliższego punktu hitboxa. */
    private static double distanceSqr(AABB b, Vec3 v) {
        double x = Math.max(0, Math.max(b.minX - v.x, v.x - b.maxX));
        double y = Math.max(0, Math.max(b.minY - v.y, v.y - b.maxY));
        double z = Math.max(0, Math.max(b.minZ - v.z, v.z - b.maxZ));
        return x * x + y * y + z * z;
    }
}
