package com.ikorex.laberinto.mixin;

import com.ikorex.laberinto.EfectosCliente;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
public class PlayerRendererMixin {
    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"))
    private void laberinto$antes(AbstractClientPlayer jugador, float yaw, float parcial, PoseStack pila,
                                 MultiBufferSource buffer, int luz, CallbackInfo info) {
        EfectosCliente.antes(jugador, pila, parcial);
    }

    @Inject(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("RETURN"))
    private void laberinto$despues(AbstractClientPlayer jugador, float yaw, float parcial, PoseStack pila,
                                   MultiBufferSource buffer, int luz, CallbackInfo info) {
        EfectosCliente.despues(pila);
    }
}
