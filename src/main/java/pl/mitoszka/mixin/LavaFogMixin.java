package pl.mitoszka.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.LavaFogEnvironment;
import pl.mitoszka.Mitoszka;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LavaFogEnvironment.class)
public class LavaFogMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private void mitoszka$clearLava(FogData fog, Camera camera, ClientLevel level, float distance,
            DeltaTracker delta, CallbackInfo ci) {
        if (!Mitoszka.config.seeLava) return;
        fog.environmentalStart = 100000f;   // mgła zaczyna się poza zasięgiem widzenia
        fog.environmentalEnd = 100001f;
        fog.skyEnd = distance;
        fog.cloudEnd = distance;
    }
}
