package pl.mitoszka.mixin;

import net.minecraft.client.renderer.ScreenEffectRenderer;
import pl.mitoszka.Mitoszka;
import org.spongepowered.asm.mixin.Mixin;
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
}
