package pl.mitoszka.mixin;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.mitoszka.Freecam;

@Mixin(KeyboardInput.class)
public abstract class InputMixin extends ClientInput {
    @Inject(method = "tick", at = @At("TAIL"))
    private void mitoszka$stand(CallbackInfo ci) {
        if (!Freecam.active()) return;
        keyPresses = Input.EMPTY;
        moveVector = Vec2.ZERO;
    }
}
