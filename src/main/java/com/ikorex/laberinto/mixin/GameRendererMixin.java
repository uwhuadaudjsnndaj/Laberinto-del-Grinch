package com.ikorex.laberinto.mixin;

import com.ikorex.laberinto.EfectosCliente;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void laberinto$acercar(Camera camara, float parcial, boolean usarAjuste,
                                   CallbackInfoReturnable<Double> info) {
        info.setReturnValue(EfectosCliente.acercar(info.getReturnValue(), parcial));
    }

    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void laberinto$temblor(PoseStack pila, float parcial, CallbackInfo info) {
        EfectosCliente.temblor(pila, parcial);
    }
}
