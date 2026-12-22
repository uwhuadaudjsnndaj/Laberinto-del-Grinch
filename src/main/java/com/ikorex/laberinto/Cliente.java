package com.ikorex.laberinto;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;

@Mod.EventBusSubscriber(modid = LaberintoMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class Cliente {
    private static ModelLayerLocation capaDe(String nombre) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, nombre), "main");
    }

    private static final ModelLayerLocation CAPA_MUNECO = capaDe("muneco");
    private static final ModelLayerLocation CAPA_PRISIONERO = capaDe("prisionero");

    private static class Simple<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
        private final ResourceLocation textura;

        Simple(EntityRendererProvider.Context c, M modelo, String nombre) {
            super(c, modelo, 0.5F);
            textura = ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/" + nombre + ".png");
        }

        @Override
        public ResourceLocation getTextureLocation(T entidad) {
            return textura;
        }
    }

    private static final ModelLayerLocation CAPA_MANO = capaDe("mano");

    private static class MunecoRender extends Simple<Muneco, MunecoModelo> {
        private static final RenderType OJOS = RenderType.eyes(
                ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/muneco_ojos.png"));

        MunecoRender(EntityRendererProvider.Context c) {
            super(c, new MunecoModelo(c.bakeLayer(CAPA_MUNECO)), "muneco");
            addLayer(new EyesLayer<Muneco, MunecoModelo>(this) {
                @Override
                public RenderType renderType() {
                    return OJOS;
                }
            });
        }
    }

    private static final ModelLayerLocation CAPA_DUENDE = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "duende"), "main");

    private static class DuendeRender extends MobRenderer<Duende, DuendeModelo> {
        private static final ResourceLocation PIEL =
                ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/duende.png");
        private static final RenderType OJOS = RenderType.eyes(
                ResourceLocation.fromNamespaceAndPath(LaberintoMod.ID, "textures/entity/duende_ojos.png"));

        DuendeRender(EntityRendererProvider.Context c) {
            super(c, new DuendeModelo(c.bakeLayer(CAPA_DUENDE)), 0.5F);
            addLayer(new EyesLayer<Duende, DuendeModelo>(this) {
                @Override
                public RenderType renderType() {
                    return OJOS;
                }
            });
        }

        @Override
        public ResourceLocation getTextureLocation(Duende d) {
            return PIEL;
        }

        @Override
        protected void scale(Duende d, com.mojang.blaze3d.vertex.PoseStack pila, float parcial) {
            pila.scale(1.15F, 1.15F, 1.15F);
        }
    }

    @SubscribeEvent
    public static void capas(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(CAPA_MUNECO, MunecoModelo::capa);
        e.registerLayerDefinition(CAPA_PRISIONERO, PrisioneroModelo::capa);
        e.registerLayerDefinition(CAPA_DUENDE, DuendeModelo::capa);
        e.registerLayerDefinition(CAPA_MANO, ManoModelo::capa);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(LaberintoMod.DUENDE.get(), DuendeRender::new);
        e.registerEntityRenderer(LaberintoMod.PRISIONERO.get(),
                c -> new Simple<Prisionero, PrisioneroModelo>(c, new PrisioneroModelo(c.bakeLayer(CAPA_PRISIONERO)), "prisionero") {
                    @Override
                    protected void scale(Prisionero p, com.mojang.blaze3d.vertex.PoseStack pila, float parcial) {
                        pila.scale(1.4F, 1.4F, 1.4F);
                    }
                });
        e.registerEntityRenderer(LaberintoMod.LLAVE_FLOTANTE.get(), LlaveRender::new);
        e.registerEntityRenderer(LaberintoMod.MUNECO.get(), MunecoRender::new);
        e.registerEntityRenderer(LaberintoMod.MANO.get(),
                c -> new ManoRender(c, new ManoModelo(c.bakeLayer(CAPA_MANO))));
    }

    @SubscribeEvent
    public static void pestana(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            e.accept(LaberintoMod.LLAVE_ROJA.get());
            e.accept(LaberintoMod.LLAVE_VERDE.get());
            e.accept(LaberintoMod.LLAVE_DORADA.get());
        }
    }
}
