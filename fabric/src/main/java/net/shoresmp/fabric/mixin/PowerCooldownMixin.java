package net.shoresmp.fabric.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.CooldownUpdateS2CPacket;
import net.shoresmp.fabric.ShorePowerHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class PowerCooldownMixin {
    @Inject(method="onCooldownUpdate",at=@At("TAIL"))
    private void shore$capturePowerTimer(CooldownUpdateS2CPacket packet,CallbackInfo info) {
        ShorePowerHud.packet(MinecraftClient.getInstance(),packet.cooldownGroup(),packet.cooldown());
    }
}
