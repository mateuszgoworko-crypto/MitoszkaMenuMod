package pl.mitoszka.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.mitoszka.Skin;

@Mixin(AbstractClientPlayer.class)
public class SkinMixin {
    @Inject(method = "getSkin", at = @At("HEAD"), cancellable = true)
    private void mitoszka$skin(CallbackInfoReturnable<PlayerSkin> cir) {
        if ((Object) this == Minecraft.getInstance().player && Skin.current() != null) {
            cir.setReturnValue(Skin.current());
        }
    }
}
