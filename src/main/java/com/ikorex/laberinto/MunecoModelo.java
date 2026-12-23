package com.ikorex.laberinto;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class MunecoModelo extends HierarchicalModel<Muneco> {
    private final ModelPart raiz;
    private final ModelPart base;
    private final ModelPart torso;
    private final ModelPart brazo_der;
    private final ModelPart brazo_izq;
    private final ModelPart mano_der;
    private final ModelPart bufanda;
    private final ModelPart cola_bufanda;
    private final ModelPart cabeza;
    private final ModelPart ceja_der;
    private final ModelPart ceja_izq;
    private final ModelPart copa;

    public MunecoModelo(ModelPart raiz) {
        this.raiz = raiz;
        base = raiz.getChild("base");
        torso = raiz.getChild("torso");
        brazo_der = raiz.getChild("brazo_der");
        brazo_izq = raiz.getChild("brazo_izq");
        mano_der = raiz.getChild("brazo_der").getChild("mano_der");
        bufanda = raiz.getChild("bufanda");
        cola_bufanda = raiz.getChild("bufanda").getChild("cola_bufanda");
        cabeza = raiz.getChild("cabeza");
        ceja_der = raiz.getChild("cabeza").getChild("ceja_der");
        ceja_izq = raiz.getChild("cabeza").getChild("ceja_izq");
        copa = raiz.getChild("cabeza").getChild("copa");
    }

    public static LayerDefinition capa() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition raiz = malla.getRoot();
        PartDefinition base = raiz.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-6F, -9F, -6F, 12, 9, 12), PartPose.offset(0F, 24F, 0F));
        PartDefinition torso = raiz.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(48, 0)
                .addBox(-4.5F, -7F, -4.5F, 9, 7, 9), PartPose.offset(0F, 15F, 0F));
        PartDefinition brazo_der = raiz.addOrReplaceChild("brazo_der", CubeListBuilder.create().texOffs(84, 0)
                .addBox(-6F, -1F, -1F, 6, 2, 2), PartPose.offset(-4F, 11F, 0F));
        PartDefinition brazo_izq = raiz.addOrReplaceChild("brazo_izq", CubeListBuilder.create().texOffs(100, 0)
                .addBox(0F, -1F, -1F, 6, 2, 2), PartPose.offset(4F, 11F, 0F));
        PartDefinition mano_der = brazo_der.addOrReplaceChild("mano_der", CubeListBuilder.create().texOffs(116, 0)
                .addBox(-3F, -2F, -1.5F, 3, 4, 3), PartPose.offset(-6F, 0F, 0F));
        PartDefinition mano_izq = brazo_izq.addOrReplaceChild("mano_izq", CubeListBuilder.create().texOffs(0, 21)
                .addBox(0F, -2F, -1.5F, 3, 4, 3), PartPose.offset(6F, 0F, 0F));
        PartDefinition bufanda = raiz.addOrReplaceChild("bufanda", CubeListBuilder.create().texOffs(12, 21)
                .addBox(-5F, -1F, -5F, 10, 2, 10), PartPose.offset(0F, 9F, 0F));
        PartDefinition cola_bufanda = bufanda.addOrReplaceChild("cola_bufanda", CubeListBuilder.create().texOffs(52, 21)
                .addBox(-1.5F, 0F, -1F, 3, 7, 1), PartPose.offset(3F, 1F, -5F));
        PartDefinition cabeza = raiz.addOrReplaceChild("cabeza", CubeListBuilder.create().texOffs(60, 21)
                .addBox(-4F, -8F, -4F, 8, 8, 8), PartPose.offset(0F, 8F, 0F));
        PartDefinition ceja_der = cabeza.addOrReplaceChild("ceja_der", CubeListBuilder.create().texOffs(92, 21)
                .addBox(-2F, -0.5F, -0.5F, 3, 1, 1), PartPose.offset(-2F, -6.5F, -4F));
        PartDefinition ceja_izq = cabeza.addOrReplaceChild("ceja_izq", CubeListBuilder.create().texOffs(100, 21)
                .addBox(-1F, -0.5F, -0.5F, 3, 1, 1), PartPose.offset(2F, -6.5F, -4F));
        PartDefinition zanahoria = cabeza.addOrReplaceChild("zanahoria", CubeListBuilder.create().texOffs(108, 21)
                .addBox(-1F, -1F, -5F, 2, 2, 5), PartPose.offset(0F, -3.5F, -4F));
        PartDefinition hielo_der = cabeza.addOrReplaceChild("hielo_der", CubeListBuilder.create().texOffs(122, 21)
                .addBox(-0.5F, 0F, 0F, 1, 2, 1), PartPose.offset(-3F, 0F, -4F));
        PartDefinition ala = cabeza.addOrReplaceChild("ala", CubeListBuilder.create().texOffs(0, 37)
                .addBox(-5F, -1F, -5F, 10, 1, 10), PartPose.offset(0F, -8F, 0F));
        PartDefinition copa = cabeza.addOrReplaceChild("copa", CubeListBuilder.create().texOffs(40, 37)
                .addBox(-3F, -5F, -3F, 6, 5, 6), PartPose.offset(0F, -9F, 0F));
        return LayerDefinition.create(malla, 128, 128);
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    @Override
    public void setupAnim(Muneco e, float paso, float fuerza, float edad, float giro, float inclinacion) {
        raiz.getAllParts().forEach(ModelPart::resetPose);
        cabeza.yRot = giro * Mth.DEG_TO_RAD;
        cabeza.xRot = inclinacion * Mth.DEG_TO_RAD;
        float salto = Math.abs(Mth.sin(paso * 0.6F)) * fuerza * 3.0F;
        base.y -= salto;
        torso.y -= salto * 1.2F;
        cabeza.y -= salto * 1.5F;
        bufanda.y -= salto * 1.35F;
        brazo_der.y -= salto * 1.2F;
        brazo_izq.y -= salto * 1.2F;
        torso.zRot = Mth.sin(paso * 0.6F) * fuerza * 0.2F;
        base.yRot = Mth.sin(paso * 0.3F) * fuerza * 0.3F;
        cola_bufanda.xRot = -0.1F - fuerza * 0.8F + Mth.sin(edad * 0.3F) * 0.15F;
        copa.zRot = Mth.sin(edad * 0.12F) * 0.06F;
        if (e.mirado()) {
            // estatua: queda quieto con los brazos a medio levantar
            cola_bufanda.xRot = -0.1F;
            copa.zRot = 0F;
            brazo_der.zRot = 0.35F;
            brazo_izq.zRot = -0.35F;
            cabeza.zRot = 0.25F;
        } else if (e.isAggressive()) {
            brazo_der.zRot = 0.7F + Mth.sin(edad * 0.8F) * 0.4F;
            brazo_izq.zRot = -brazo_der.zRot;
            brazo_der.yRot = 0.9F;
            brazo_izq.yRot = -0.9F;
            ceja_der.zRot = 0.5F;
            ceja_izq.zRot = -0.5F;
            cabeza.x += Mth.sin(edad * 2.0F) * 0.3F;
        } else {
            brazo_der.zRot = -0.2F + Mth.sin(edad * 0.1F) * 0.15F;
            brazo_izq.zRot = -brazo_der.zRot;
            mano_der.xRot = Mth.sin(edad * 0.2F) * 0.3F;
            // cada tanto se quita el sombrero y gira la cabeza para saludar
            float t = (edad + e.getId() * 29) % 140;
            if (t < 30) {
                float s = Mth.sin(t / 30F * Mth.PI);
                copa.y -= s * 3F;
                copa.zRot = s * 0.4F;
                brazo_der.zRot = -0.2F - s * 1.6F;
                cabeza.yRot += Mth.sin(t * 0.4F) * 0.4F;
            }
        }
    }
}
