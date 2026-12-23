package com.ikorex.laberinto;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class PrisioneroModelo extends HierarchicalModel<Prisionero> {
    private final ModelPart raiz;
    private final ModelPart cuerpo;
    private final ModelPart brazo_der;
    private final ModelPart brazo_izq;
    private final ModelPart grillete_der;
    private final ModelPart cabeza;
    private final ModelPart bigote;
    private final ModelPart barba;
    private final ModelPart cono;
    private final ModelPart punta;

    public PrisioneroModelo(ModelPart raiz) {
        this.raiz = raiz;
        cuerpo = raiz.getChild("cuerpo");
        brazo_der = raiz.getChild("brazo_der");
        brazo_izq = raiz.getChild("brazo_izq");
        grillete_der = raiz.getChild("brazo_der").getChild("grillete_der");
        cabeza = raiz.getChild("cabeza");
        bigote = raiz.getChild("cabeza").getChild("bigote");
        barba = raiz.getChild("cabeza").getChild("barba");
        cono = raiz.getChild("cabeza").getChild("gorro").getChild("cono");
        punta = raiz.getChild("cabeza").getChild("gorro").getChild("cono").getChild("punta");
    }

    public static LayerDefinition capa() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition raiz = malla.getRoot();
        PartDefinition pierna_der = raiz.addOrReplaceChild("pierna_der", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, 0F, -1.5F, 3, 8, 3), PartPose.offset(-2F, 16F, 0F));
        PartDefinition pierna_izq = raiz.addOrReplaceChild("pierna_izq", CubeListBuilder.create().texOffs(12, 0)
                .addBox(-1.5F, 0F, -1.5F, 3, 8, 3), PartPose.offset(2F, 16F, 0F));
        PartDefinition bota_der = pierna_der.addOrReplaceChild("bota_der", CubeListBuilder.create().texOffs(24, 0)
                .addBox(-2F, -2F, -2.5F, 4, 2, 4), PartPose.offset(0F, 8F, 0F));
        PartDefinition bota_izq = pierna_izq.addOrReplaceChild("bota_izq", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-2F, -2F, -2.5F, 4, 2, 4), PartPose.offset(0F, 8F, 0F));
        PartDefinition cuerpo = raiz.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(56, 0)
                .addBox(-4F, 0F, -2F, 8, 9, 4), PartPose.offset(0F, 7F, 0F));
        PartDefinition brazo_der = raiz.addOrReplaceChild("brazo_der", CubeListBuilder.create().texOffs(80, 0)
                .addBox(-2F, -1F, -1.5F, 3, 9, 3), PartPose.offset(-5F, 8F, 0F));
        PartDefinition brazo_izq = raiz.addOrReplaceChild("brazo_izq", CubeListBuilder.create().texOffs(92, 0)
                .addBox(-1F, -1F, -1.5F, 3, 9, 3), PartPose.offset(5F, 8F, 0F));
        PartDefinition grillete_der = brazo_der.addOrReplaceChild("grillete_der", CubeListBuilder.create().texOffs(104, 0)
                .addBox(-2F, 0F, -2F, 4, 2, 4), PartPose.offset(-0.5F, 6F, 0F));
        PartDefinition grillete_izq = brazo_izq.addOrReplaceChild("grillete_izq", CubeListBuilder.create().texOffs(0, 13)
                .addBox(-2F, 0F, -2F, 4, 2, 4), PartPose.offset(0.5F, 6F, 0F));
        PartDefinition cabeza = raiz.addOrReplaceChild("cabeza", CubeListBuilder.create().texOffs(16, 13)
                .addBox(-4F, -8F, -4F, 8, 8, 8), PartPose.offset(0F, 7F, 0F));
        PartDefinition nariz = cabeza.addOrReplaceChild("nariz", CubeListBuilder.create().texOffs(48, 13)
                .addBox(-1F, -1F, -1.5F, 2, 2, 2), PartPose.offset(0F, -3.5F, -4F));
        PartDefinition bigote = cabeza.addOrReplaceChild("bigote", CubeListBuilder.create().texOffs(56, 13)
                .addBox(-3F, -0.5F, -1F, 6, 1, 1), PartPose.offset(0F, -2F, -4F));
        PartDefinition barba = cabeza.addOrReplaceChild("barba", CubeListBuilder.create().texOffs(70, 13)
                .addBox(-3F, 0F, -1F, 6, 5, 1), PartPose.offset(0F, -1F, -4F));
        PartDefinition gorro = cabeza.addOrReplaceChild("gorro", CubeListBuilder.create().texOffs(84, 13)
                .addBox(-4.5F, -2F, -4.5F, 9, 3, 9), PartPose.offset(0F, -8F, 0F));
        PartDefinition cono = gorro.addOrReplaceChild("cono", CubeListBuilder.create().texOffs(0, 29)
                .addBox(-3F, -3F, -3F, 6, 3, 6), PartPose.offset(0F, -2F, 0F));
        PartDefinition punta = cono.addOrReplaceChild("punta", CubeListBuilder.create().texOffs(24, 29)
                .addBox(-1.5F, -3F, -1.5F, 3, 3, 3), PartPose.offset(0F, -3F, 0F));
        PartDefinition pompon = punta.addOrReplaceChild("pompon", CubeListBuilder.create().texOffs(36, 29)
                .addBox(-1.5F, -2F, -1.5F, 3, 3, 3), PartPose.offset(0F, -3F, 0F));
        PartDefinition cadena = raiz.addOrReplaceChild("cadena", CubeListBuilder.create().texOffs(48, 29)
                .addBox(0F, 0F, -0.5F, 4, 1, 1), PartPose.offset(3F, 22F, 0F));
        PartDefinition bola = raiz.addOrReplaceChild("bola", CubeListBuilder.create().texOffs(58, 29)
                .addBox(-2F, 0F, -2F, 4, 4, 4), PartPose.offset(9F, 20F, 0F));
        return LayerDefinition.create(malla, 128, 128);
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    @Override
    public void setupAnim(Prisionero e, float paso, float fuerza, float edad, float giro, float inclinacion) {
        raiz.getAllParts().forEach(ModelPart::resetPose);
        cabeza.yRot = giro * Mth.DEG_TO_RAD;
        cabeza.xRot = inclinacion * Mth.DEG_TO_RAD;
        float aire = Mth.sin(edad * 0.1F) * 0.25F;
        cabeza.y += aire;
        cono.zRot = 0.35F + Mth.sin(edad * 0.15F) * 0.15F;
        punta.zRot = 0.5F + Mth.sin(edad * 0.15F - 0.8F) * 0.25F;
        barba.xRot = -0.05F + Mth.sin(edad * 0.1F) * 0.08F;
        bigote.zRot = Mth.sin(edad * 0.4F) * 0.04F;
        cuerpo.zRot = Mth.sin(edad * 0.08F) * 0.04F;
        // de vez en cuando mira a los lados pidiendo ayuda
        if (edad % 120 < 30) cabeza.yRot += Mth.sin(edad * 0.5F) * 0.6F;
        if (attackTime > 0) {
            float salto = Mth.sin(attackTime * Mth.PI) * 3.0F;
            cabeza.y -= salto;
            cuerpo.y -= salto;
            brazo_der.y -= salto;
            brazo_izq.y -= salto;
            brazo_der.zRot = 2.7F;
            brazo_izq.zRot = -2.7F;
        } else {
            brazo_der.zRot = 2.5F + Mth.sin(edad * 0.35F) * 0.35F;
            grillete_der.zRot = Mth.sin(edad * 0.35F + 1.0F) * 0.2F;
            brazo_izq.zRot = -0.15F - Mth.sin(edad * 0.1F) * 0.08F;
        }
    }
}
