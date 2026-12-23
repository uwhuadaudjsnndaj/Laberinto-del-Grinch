package com.ikorex.laberinto;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class LlaveRender extends EntityRenderer<LlaveFlotante> {
    public LlaveRender(EntityRendererProvider.Context c) {
        super(c);
    }

    @Override
    public void render(LlaveFlotante e, float yaw, float parcial, PoseStack pila, MultiBufferSource buffer, int luz) {
        float t = e.tickCount + parcial;
        ItemStack llave = new ItemStack(e.llave());
        if (e.esPremio()) {
            // aparece girando rapido, crece, rebota y se encoge hacia el inventario
            float avance = Math.min(1F, t / LlaveFlotante.DURACION);
            float tam = avance < 0.25F ? Mth.sin(avance / 0.25F * Mth.HALF_PI) * 1.1F
                    : avance > 0.75F ? (1F - avance) / 0.25F * 0.9F
                    : 0.9F + Mth.sin(t * 0.5F) * 0.07F;
            float giro = avance < 0.5F ? Mth.sin(avance / 0.5F * Mth.HALF_PI) * 720F : 720F;
            pila.pushPose();
            pila.translate(0, 0.4F - (avance > 0.75F ? (avance - 0.75F) * 2.0F : 0F), 0);
            pila.mulPose(Axis.YP.rotationDegrees(-Minecraft.getInstance().gameRenderer.getMainCamera().getYRot() + giro));
            pila.scale(tam, tam, tam);
            dibujar(llave, e, pila, buffer);
            pila.popPose();
            return;
        }
        // llave grande que sube, baja, gira y late
        pila.pushPose();
        pila.translate(0, 0.4F + Mth.sin(t * 0.08F) * 0.18F, 0);
        pila.mulPose(Axis.YP.rotationDegrees(t * 3.0F));
        float escala = 1.5F + Mth.sin(t * 0.15F) * 0.08F;
        pila.scale(escala, escala, escala);
        dibujar(llave, e, pila, buffer);
        pila.popPose();
        ItemStack copo = new ItemStack(Items.SNOWBALL);
        for (int i = 0; i < 4; i++) {
            float ang = t * 0.09F + i * Mth.HALF_PI;
            pila.pushPose();
            pila.translate(Mth.cos(ang) * 0.8F, 0.4F + Mth.sin(ang * 2F) * 0.25F, Mth.sin(ang) * 0.8F);
            pila.mulPose(Axis.YP.rotationDegrees(t * 9F));
            pila.scale(0.25F, 0.25F, 0.25F);
            dibujar(copo, e, pila, buffer);
            pila.popPose();
        }
        super.render(e, yaw, parcial, pila, buffer, luz);
    }

    private void dibujar(ItemStack llave, LlaveFlotante e, PoseStack pila, MultiBufferSource buffer) {
        Minecraft.getInstance().getItemRenderer().renderStatic(llave, ItemDisplayContext.FIXED,
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pila, buffer, e.level(), e.getId());
    }

    @Override
    public ResourceLocation getTextureLocation(LlaveFlotante e) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
