package com.ikorex.laberinto;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class ManoRender extends EntityRenderer<ManoSombra> {
    private static final ResourceLocation PIEL =
            ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/mano.png");
    private static final RenderType BRILLO = RenderType.eyes(
            ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/mano_brillo.png"));
    private static final ResourceLocation CHARCO =
            ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/mano_charco.png");
    private static final ResourceLocation OJOS =
            ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/mano_ojos.png");
    private final ManoModelo modelo;

    public ManoRender(EntityRendererProvider.Context c, ManoModelo modelo) {
        super(c);
        this.modelo = modelo;
    }

    @Override
    public void render(ManoSombra e, float yaw, float parcial, PoseStack pila, MultiBufferSource buffer, int luz) {
        float t = e.tickCount + parcial;
        float frente = 180F - e.getYRot();
        charco(pila, buffer, t, luz);
        ojos(pila, buffer, t, frente);

        // mano grande: se echa atras para tomar impulso y se lanza al agarrar
        if (t > ManoSombra.AVISO) {
            float acecho = Mth.clamp((t - ManoSombra.FUERA) / 6F, 0F, 1F) * (1F - ManoSombra.cierre(t));
            float temblor = Mth.sin(t * 2.6F) * 0.04F * ManoSombra.forcejeo(t);
            pila.pushPose();
            pila.translate(temblor,
                    ManoSombra.altura(t) - (1F - ManoSombra.subida(t)) * 2.4F - 0.2F, 0);
            pila.mulPose(Axis.YP.rotationDegrees(frente));
            pila.mulPose(Axis.XP.rotationDegrees(acecho * 22F));
            dibujar(pila, buffer, t, 1.25F, luz);
            if (ManoSombra.altura(t) > 0F) {
                // tramos extra de brazo para que no quede flotando
                for (int i = 0; i < 2; i++) {
                    pila.translate(0, 20F / 16F, 0);
                    modelo.brazo().render(pila, buffer.getBuffer(modelo.renderType(PIEL)), luz, OverlayTexture.NO_OVERLAY);
                }
            }
            pila.popPose();
        }

        // seis manos pequenas alrededor que le jalan las piernas
        // de lejos no se dibujan las manos pequenas (ahorra FPS en la purga)
        boolean cerca = entityRenderDispatcher.distanceToSqr(e) < 24 * 24;
        for (int i = 0; cerca && i < 6; i++) {
            float local = t - i * 2F;
            if (local <= ManoSombra.AVISO + 4) continue;
            float sale = ManoSombra.subida(local - 4F);
            float agarre = ManoSombra.cierre(local - 2F);
            float baja = Math.min(0F, ManoSombra.altura(t));
            pila.pushPose();
            pila.mulPose(Axis.YP.rotationDegrees(frente + 30F + i * 60F));
            pila.translate(0, baja * 0.8F - (1F - sale) * 1.4F - 0.55F, 0.85F - agarre * 0.4F);
            pila.mulPose(Axis.XP.rotationDegrees(-10F - agarre * 18F + Mth.sin(t * 0.7F + i * 2F) * 8F));
            dibujar(pila, buffer, local, 0.6F, luz);
            pila.popPose();
        }
        super.render(e, yaw, parcial, pila, buffer, luz);
    }

    private void dibujar(PoseStack pila, MultiBufferSource buffer, float t, float escala, int luz) {
        pila.scale(-escala, -escala, escala);
        pila.translate(0, -1.501F, 0);
        modelo.animar(t);
        modelo.renderToBuffer(pila, buffer.getBuffer(modelo.renderType(PIEL)), luz, OverlayTexture.NO_OVERLAY);
        modelo.renderToBuffer(pila, buffer.getBuffer(BRILLO), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
    }

    /** Circulo de bastones de caramelo que gira y late sobre el suelo. */
    private void charco(PoseStack pila, MultiBufferSource buffer, float t, int luz) {
        float radio = ManoSombra.charco(t) * (1.75F + Mth.sin(t * 0.45F) * 0.08F);
        if (radio <= 0.01F) return;
        radio *= 1F + ManoSombra.impacto(t, ManoSombra.GOLPE + 3, 10F) * 0.8F;
        // segundo circulo, mas grande y girando al reves
        pila.pushPose();
        pila.translate(0, 0.012F, 0);
        pila.mulPose(Axis.YP.rotationDegrees(-t * 3F));
        plano(pila, buffer.getBuffer(RenderType.entityTranslucent(CHARCO)), radio * 1.6F, radio * 1.6F, luz);
        pila.popPose();
        pila.pushPose();
        pila.translate(0, 0.02F, 0);
        pila.mulPose(Axis.YP.rotationDegrees(t * 5F));
        plano(pila, buffer.getBuffer(RenderType.entityTranslucent(CHARCO)), radio, radio, luz);
        pila.popPose();
    }

    /** Dos ojos rojos que se abren en la sombra, delante del jugador. */
    private void ojos(PoseStack pila, MultiBufferSource buffer, float t, float frente) {
        float abiertos = ManoSombra.ojos(t);
        if (abiertos <= 0.01F) return;
        pila.pushPose();
        pila.mulPose(Axis.YP.rotationDegrees(frente));
        pila.translate(0, 0.04F, -0.75F);
        plano(pila, buffer.getBuffer(RenderType.eyes(OJOS)), 0.75F, 0.75F * abiertos, LightTexture.FULL_BRIGHT);
        pila.popPose();
    }

    private static void plano(PoseStack pila, VertexConsumer v, float ancho, float largo, int luz) {
        PoseStack.Pose pose = pila.last();
        float[][] esquinas = {{-1, -1, 0, 0}, {-1, 1, 0, 1}, {1, 1, 1, 1}, {1, -1, 1, 0}};
        for (float[] c : esquinas)
            v.addVertex(pose, c[0] * ancho, 0F, c[1] * largo)
                    .setColor(255, 255, 255, 255)
                    .setUv(c[2], c[3])
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(luz)
                    .setNormal(pose, 0F, 1F, 0F);
    }

    @Override
    public ResourceLocation getTextureLocation(ManoSombra e) {
        return PIEL;
    }
}
