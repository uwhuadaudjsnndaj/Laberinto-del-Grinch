package com.ikorex.laberinto.mixin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bloquea el salto mientras el jugador esta clavado por el evento. */
@Mixin(LivingEntity.class)
public class LivingEntityMixin {
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void laberinto$sinSalto(CallbackInfo ci) {
        if (!((Object) this instanceof Player p)) return;
        var salto = p.getAttribute(Attributes.JUMP_STRENGTH);
        if (salto != null && salto.hasModifier(ResourceLocation.fromNamespaceAndPath("laberinto_navidad", "quieto"))) ci.cancel();
    }
}
