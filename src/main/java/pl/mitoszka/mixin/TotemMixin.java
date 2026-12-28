package pl.mitoszka.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import pl.mitoszka.Totems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class TotemMixin {
    @Inject(method = "handleDamageEvent", at = @At("TAIL"))
    private void mitoszka$damage(ClientboundDamageEventPacket packet, CallbackInfo ci) {
        Totems.onDamage(packet.entityId(), packet.sourceCauseId());
    }

    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void mitoszka$pop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        var level = Minecraft.getInstance().level;
        if (level != null && packet.getEventId() == 35) Totems.onPop(packet.getEntity(level));   // 35 = totem
    }
}
