package pl.mitoszka.mixin;

import net.minecraft.client.renderer.debug.DebugRenderer;
import pl.mitoszka.Hitboxes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugRenderer.class)
public class HitboxMixin {
    @Inject(method = "emitGizmos", at = @At("TAIL"))
    private void mitoszka$hitboxes(CallbackInfo ci) {
        Hitboxes.draw();
    }
}
