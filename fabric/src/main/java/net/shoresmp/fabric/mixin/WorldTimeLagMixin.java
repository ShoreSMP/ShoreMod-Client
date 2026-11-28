package net.shoresmp.fabric.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.shoresmp.fabric.ShoreLag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class WorldTimeLagMixin {
    @Inject(method = "onWorldTimeUpdate", at = @At("TAIL"))
    private void shore$worldTime(WorldTimeUpdateS2CPacket packet, CallbackInfo ci) {
        var client = MinecraftClient.getInstance();
        if ((Object) this == client.getNetworkHandler()) ShoreLag.observeWorldTime(client, packet.time());
    }
}
