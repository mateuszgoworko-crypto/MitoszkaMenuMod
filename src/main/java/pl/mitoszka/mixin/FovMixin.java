package pl.mitoszka.mixin;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.mitoszka.Mitoszka;

@Mixin(GameRenderer.class)
public class FovMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void mitoszka$fov(Camera camera, float partial, boolean useSetting, CallbackInfoReturnable<Float> cir) {
        if (!useSetting || !Mitoszka.config.customFov) return;
        int vanilla = Minecraft.getInstance().options.fov().get();
        cir.setReturnValue(cir.getReturnValueF() * Mitoszka.config.fov / vanilla);
    }
}
