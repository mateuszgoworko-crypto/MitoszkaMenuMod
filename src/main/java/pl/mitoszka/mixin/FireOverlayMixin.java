package pl.mitoszka.mixin;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import pl.mitoszka.Mitoszka;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class FireOverlayMixin {
    // ogień na ekranie też zasłania widok w lawie; require = 0, żeby brak metody nie wywalał gry
    @Inject(method = "renderFire", at = @At("HEAD"), cancellable = true, require = 0)
    private static void mitoszka$noFire(CallbackInfo ci) {
        if (Mitoszka.config.seeLava) ci.cancel();
    }

    // Low Fire: ogień rysowany niżej; osobny PoseStack, żeby nie przesunąć np. animacji totemu
    @ModifyVariable(method = "renderFire", at = @At("HEAD"), argsOnly = true, require = 0)
    private static PoseStack mitoszka$lowFire(PoseStack pose) {
        if (!Mitoszka.config.lowFire) return pose;
        PoseStack lower = new PoseStack();
        lower.mulPose(pose.last().pose());
        lower.translate(0f, -0.3f, 0f);
        return lower;
    }
}
