package com.ikorex.laberinto;

import com.mojang.math.Axis;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Hace que el jugador agarrado se hunda en el suelo y se vea a si mismo. */
@Mod.EventBusSubscriber(modid = LaberintoMod.ID, value = Dist.CLIENT)
public class EfectosCliente {
    private static CameraType camaraAntes;
    private static boolean desplazado;

    private static ManoSombra manoDe(Entity jugador) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || jugador == null) return null;
        for (Entity en : mc.level.entitiesForRendering())
            if (en instanceof ManoSombra m && m.victima() == jugador.getId()) return m;
        return null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void antes(RenderPlayerEvent.Pre e) {
        ManoSombra m = manoDe(e.getEntity());
        if (m == null) return;
        float t = m.tickCount + e.getPartialTick();
        float fuerza = ManoSombra.forcejeo(t);
        e.getPoseStack().pushPose();
        e.getPoseStack().translate(Mth.sin(t * 2.6F) * 0.06F * fuerza, ManoSombra.altura(t),
                Mth.cos(t * 3.1F) * 0.04F * fuerza);
        e.getPoseStack().mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 1.4F) * 11F * fuerza));
        e.getPoseStack().mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 1.9F) * 7F * fuerza));
        desplazado = true;
    }

    @SubscribeEvent
    public static void despues(RenderPlayerEvent.Post e) {
        if (!desplazado) return;
        desplazado = false;
        e.getPoseStack().popPose();
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        boolean agarrado = mc.player != null && manoDe(mc.player) != null;
        if (agarrado && camaraAntes == null) {
            camaraAntes = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (!agarrado && camaraAntes != null) {
            mc.options.setCameraType(camaraAntes);
            camaraAntes = null;
        }
    }

    /** La camara se acerca lentamente mientras sube la mano y se abre de golpe al agarrar. */
    @SubscribeEvent
    public static void acercar(ViewportEvent.ComputeFov e) {
        ManoSombra m = manoDe(Minecraft.getInstance().player);
        if (m == null) return;
        float t = m.tickCount + (float) e.getPartialTick();
        float cerca = Mth.clamp(t / ManoSombra.AGARRE, 0F, 1F);
        float soltar = Mth.clamp((t - ManoSombra.AGARRE) / 4F, 0F, 1F);
        e.setFOV(e.getFOV() * (1.0 - 0.28 * cerca * (1F - soltar)));
    }

    @SubscribeEvent
    public static void temblor(ViewportEvent.ComputeCameraAngles e) {
        ManoSombra m = manoDe(Minecraft.getInstance().player);
        if (m == null) return;
        float t = m.tickCount + (float) e.getPartialTick();
        // sacudida fuerte al agarrar y en cada tiron
        float golpe = Math.max(0F, 1F - Math.abs(t - ManoSombra.CERRADA) / 5F);
        float fuerza = 0.8F + ManoSombra.forcejeo(t) * 2F + golpe * 7F;
        e.setRoll(e.getRoll() + Mth.sin(t * 2.3F) * fuerza);
        e.setPitch(e.getPitch() + Mth.sin(t * 3.7F) * golpe * 4F);
    }
}
