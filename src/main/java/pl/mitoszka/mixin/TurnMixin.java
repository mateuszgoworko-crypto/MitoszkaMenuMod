package pl.mitoszka.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.mitoszka.Freecam;

@Mixin(Entity.class)
public class TurnMixin {
    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void mitoszka$turn(double dx, double dy, CallbackInfo ci) {
        if (Freecam.active() && (Object) this == Minecraft.getInstance().player) {
            Freecam.turn(dx, dy);
            ci.cancel();
        }
    }
}
