package pl.mitoszka;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Kamera lata sama, postać stoi w miejscu. */
public class Freecam {
    private static boolean active;
    private static Vec3 pos = Vec3.ZERO, previous = Vec3.ZERO;
    private static float yaw, pitch;
    private static CameraType oldView;

    public static boolean active() {
        return active;
    }

    public static float yaw() {
        return yaw;
    }

    public static float pitch() {
        return pitch;
    }

    public static Vec3 position(float partial) {
        return previous.lerp(pos, partial);
    }

    public static void turn(double dx, double dy) {
        yaw += (float) dx * 0.15f;
        pitch = Math.max(-90f, Math.min(90f, pitch + (float) dy * 0.15f));
    }

    static void toggle(Minecraft mc) {
        if (active) {
            stop(mc);
        } else if (mc.player != null) {
            pos = previous = mc.player.getEyePosition();
            yaw = mc.player.getYRot();
            pitch = mc.player.getXRot();
            oldView = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            active = true;
        }
    }

    static void stop(Minecraft mc) {
        if (!active) return;
        active = false;
        mc.options.setCameraType(oldView);
    }

    static void tick(Minecraft mc) {
        if (!active) return;
        if (mc.player == null || mc.level == null) {
            stop(mc);
            return;
        }
        previous = pos;
        if (mc.screen != null) return;
        double forward = (mc.options.keyUp.isDown() ? 1 : 0) - (mc.options.keyDown.isDown() ? 1 : 0);
        double side = (mc.options.keyLeft.isDown() ? 1 : 0) - (mc.options.keyRight.isDown() ? 1 : 0);
        double up = (mc.options.keyJump.isDown() ? 1 : 0) - (mc.options.keyShift.isDown() ? 1 : 0);
        double speed = mc.options.keySprint.isDown() ? 1.5 : 0.6;
        double r = Math.toRadians(yaw);
        pos = pos.add((-Math.sin(r) * forward + Math.cos(r) * side) * speed, up * speed,
                (Math.cos(r) * forward + Math.sin(r) * side) * speed);
    }
}
