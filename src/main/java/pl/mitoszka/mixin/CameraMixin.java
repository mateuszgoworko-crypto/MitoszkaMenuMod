package pl.mitoszka.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.Shadow;
import pl.mitoszka.Freecam;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setup", at = @At("TAIL"))
    private void mitoszka$freecam(CallbackInfo ci) {
        if (!Freecam.active()) return;
        setRotation(Freecam.yaw(), Freecam.pitch());
        setPosition(Freecam.position(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)));
    }
}
