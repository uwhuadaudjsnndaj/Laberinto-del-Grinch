package com.ikorex.laberinto;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Uniforme del staff: textura fija (ligera) con bufanda y cascabel que se mueven. */
final class StaffRender implements ArmorRenderer {
    private static final ResourceLocation FUERA = ruta("staff_layer_1"), DENTRO = ruta("staff_layer_2"),
            EXTRAS = ruta("staff/extras");

    private HumanoidModel<LivingEntity> fuera, dentro;
    private ModelPart cuello, cola, punta, cascabel;

    private static ResourceLocation ruta(String nombre) {
        return ResourceLocation.fromNamespaceAndPath(Navidad.ID, "textures/models/armor/" + nombre + ".png");
    }

    static void registrar() {
        ArmorRenderer.register(new StaffRender(), Staff.PIEZAS.toArray(new Item[0]));
    }

    private static HumanoidModel<LivingEntity> cuerpo(float grosor) {
        MeshDefinition malla = HumanoidModel.createMesh(new CubeDeformation(grosor), 0F);
        return new HumanoidModel<>(LayerDefinition.create(malla, 64, 32).bakeRoot());
    }

    private void crear() {
        fuera = cuerpo(0.6F);
        dentro = cuerpo(0.35F);
        MeshDefinition malla = new MeshDefinition();
        var raiz = malla.getRoot();
        raiz.addOrReplaceChild("cuello", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -0.9F, -3F, 9, 1.4F, 6), PartPose.ZERO);
        var c = raiz.addOrReplaceChild("cola", CubeListBuilder.create().texOffs(0, 9).addBox(-1.5F, 0F, 0F, 3, 5, 1),
                PartPose.offset(2.5F, 1F, 2.8F));
        c.addOrReplaceChild("punta", CubeListBuilder.create().texOffs(10, 9).addBox(-1.5F, 0F, 0F, 3, 4, 1),
                PartPose.offset(0F, 5F, 0F));
        raiz.addOrReplaceChild("cascabel", CubeListBuilder.create().texOffs(44, 0).addBox(-0.8F, 0F, -0.8F, 1.6F, 1.8F, 1.6F),
                PartPose.ZERO);
        ModelPart p = LayerDefinition.create(malla, 64, 32).bakeRoot();
        cuello = p.getChild("cuello");
        cola = p.getChild("cola");
        punta = cola.getChild("punta");
        cascabel = p.getChild("cascabel");
    }

    @Override
    public void render(PoseStack pila, MultiBufferSource buffers, ItemStack item, LivingEntity quien,
                       EquipmentSlot hueco, int luz, HumanoidModel<LivingEntity> original) {
        if (fuera == null) crear();
        boolean pantalon = hueco == EquipmentSlot.LEGS;
        HumanoidModel<LivingEntity> m = pantalon ? dentro : fuera;
        original.copyPropertiesTo(m);
        m.setAllVisible(false);
        if (hueco == EquipmentSlot.CHEST) m.body.visible = m.rightArm.visible = m.leftArm.visible = true;
        else if (pantalon) m.body.visible = m.rightLeg.visible = m.leftLeg.visible = true;
        else if (hueco == EquipmentSlot.FEET) m.rightLeg.visible = m.leftLeg.visible = true;

        float edad = quien.tickCount + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        m.renderToBuffer(pila, buffers.getBuffer(RenderType.armorCutoutNoCull(pantalon ? DENTRO : FUERA)),
                luz, OverlayTexture.NO_OVERLAY);
        if (hueco != EquipmentSlot.CHEST) return;
        // a mas de 24 bloques no se dibujan la bufanda ni el cascabel
        var yo = Minecraft.getInstance().player;
        if (yo != null && quien.distanceToSqr(yo) > 576) return;

        float andar = Math.min(1F, quien.walkAnimation.speed());
        var vc = buffers.getBuffer(RenderType.armorCutoutNoCull(EXTRAS));
        cuello.copyFrom(m.body);
        cuello.render(pila, vc, luz, OverlayTexture.NO_OVERLAY);

        pila.pushPose();
        m.body.translateAndRotate(pila);
        cola.xRot = 0.1F + andar * 0.9F + Mth.sin(edad * 0.15F) * 0.08F;
        cola.zRot = Mth.sin(edad * 0.11F) * 0.12F;
        punta.xRot = andar * 0.3F + Mth.sin(edad * 0.15F - 1F) * 0.15F;
        cola.render(pila, vc, luz, OverlayTexture.NO_OVERLAY);
        cascabel.setPos(0F, 11F, -3.3F);
        cascabel.zRot = Mth.sin(edad * 0.3F) * (0.15F + andar * 0.6F);
        cascabel.render(pila, vc, luz, OverlayTexture.NO_OVERLAY);
        pila.popPose();
    }
}
