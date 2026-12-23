package com.ikorex.laberinto;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class DuendeModelo extends HierarchicalModel<Duende> {
    private final ModelPart raiz;
    private final ModelPart pierna_der;
    private final ModelPart pierna_izq;
    private final ModelPart pie_der;
    private final ModelPart pie_izq;
    private final ModelPart cuerpo;
    private final ModelPart brazo_der;
    private final ModelPart brazo_izq;
    private final ModelPart mano_der;
    private final ModelPart mano_izq;
    private final ModelPart cabeza;
    private final ModelPart parpado_der;
    private final ModelPart parpado_izq;
    private final ModelPart ceja_der;
    private final ModelPart ceja_izq;
    private final ModelPart mandibula;
    private final ModelPart oreja_der;
    private final ModelPart oreja_izq;
    private final ModelPart cono;
    private final ModelPart punta;
    private final ModelPart cascabel;

    public DuendeModelo(ModelPart raiz) {
        this.raiz = raiz;
        pierna_der = raiz.getChild("pierna_der");
        pierna_izq = raiz.getChild("pierna_izq");
        pie_der = raiz.getChild("pierna_der").getChild("pie_der");
        pie_izq = raiz.getChild("pierna_izq").getChild("pie_izq");
        cuerpo = raiz.getChild("cuerpo");
        brazo_der = raiz.getChild("brazo_der");
        brazo_izq = raiz.getChild("brazo_izq");
        mano_der = raiz.getChild("brazo_der").getChild("mano_der");
        mano_izq = raiz.getChild("brazo_izq").getChild("mano_izq");
        cabeza = raiz.getChild("cabeza");
        parpado_der = raiz.getChild("cabeza").getChild("parpado_der");
        parpado_izq = raiz.getChild("cabeza").getChild("parpado_izq");
        ceja_der = raiz.getChild("cabeza").getChild("ceja_der");
        ceja_izq = raiz.getChild("cabeza").getChild("ceja_izq");
        mandibula = raiz.getChild("cabeza").getChild("mandibula");
        oreja_der = raiz.getChild("cabeza").getChild("oreja_der");
        oreja_izq = raiz.getChild("cabeza").getChild("oreja_izq");
        cono = raiz.getChild("cabeza").getChild("gorro").getChild("cono");
        punta = raiz.getChild("cabeza").getChild("gorro").getChild("cono").getChild("punta");
        cascabel = raiz.getChild("cabeza").getChild("gorro").getChild("cono").getChild("punta").getChild("cascabel");
    }

    public static LayerDefinition capa() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition raiz = malla.getRoot();
        PartDefinition pierna_der = raiz.addOrReplaceChild("pierna_der", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-1.5F, 0F, -1.5F, 3, 6, 3), PartPose.offset(-2F, 17F, 0F));
        PartDefinition pierna_izq = raiz.addOrReplaceChild("pierna_izq", CubeListBuilder.create().texOffs(12, 0)
                .addBox(-1.5F, 0F, -1.5F, 3, 6, 3), PartPose.offset(2F, 17F, 0F));
        PartDefinition pie_der = pierna_der.addOrReplaceChild("pie_der", CubeListBuilder.create().texOffs(24, 0)
                .addBox(-2F, -1F, -4F, 4, 2, 5), PartPose.offset(0F, 6F, 0F));
        PartDefinition pie_izq = pierna_izq.addOrReplaceChild("pie_izq", CubeListBuilder.create().texOffs(42, 0)
                .addBox(-2F, -1F, -4F, 4, 2, 5), PartPose.offset(0F, 6F, 0F));
        PartDefinition cuerpo = raiz.addOrReplaceChild("cuerpo", CubeListBuilder.create().texOffs(60, 0)
                .addBox(-4F, 0F, -2.5F, 8, 9, 5), PartPose.offset(0F, 9F, 0F));
        PartDefinition cuello = cuerpo.addOrReplaceChild("cuello", CubeListBuilder.create().texOffs(86, 0)
                .addBox(-4.5F, -0.5F, -3F, 9, 2, 6), PartPose.offset(0F, 0F, 0F));
        PartDefinition brazo_der = raiz.addOrReplaceChild("brazo_der", CubeListBuilder.create().texOffs(116, 0)
                .addBox(-2F, -1F, -1.5F, 3, 7, 3), PartPose.offset(-5F, 10F, 0F));
        PartDefinition brazo_izq = raiz.addOrReplaceChild("brazo_izq", CubeListBuilder.create().texOffs(0, 14)
                .addBox(-1F, -1F, -1.5F, 3, 7, 3), PartPose.offset(5F, 10F, 0F));
        PartDefinition mano_der = brazo_der.addOrReplaceChild("mano_der", CubeListBuilder.create().texOffs(12, 14)
                .addBox(-2F, 0F, -2F, 4, 3, 4), PartPose.offset(-0.5F, 6F, 0F));
        PartDefinition mano_izq = brazo_izq.addOrReplaceChild("mano_izq", CubeListBuilder.create().texOffs(28, 14)
                .addBox(-2F, 0F, -2F, 4, 3, 4), PartPose.offset(0.5F, 6F, 0F));
        PartDefinition garra_der = mano_der.addOrReplaceChild("garra_der", CubeListBuilder.create().texOffs(44, 14)
                .addBox(-2F, 0F, -2F, 4, 2, 1), PartPose.offset(0F, 3F, 0F));
        PartDefinition garra_izq = mano_izq.addOrReplaceChild("garra_izq", CubeListBuilder.create().texOffs(54, 14)
                .addBox(-2F, 0F, -2F, 4, 2, 1), PartPose.offset(0F, 3F, 0F));
        PartDefinition cabeza = raiz.addOrReplaceChild("cabeza", CubeListBuilder.create().texOffs(64, 14)
                .addBox(-5F, -8F, -4F, 10, 8, 8), PartPose.offset(0F, 9F, 0F));
        PartDefinition parpado_der = cabeza.addOrReplaceChild("parpado_der", CubeListBuilder.create().texOffs(100, 14)
                .addBox(-1.5F, -1F, -0.25F, 3, 2, 1), PartPose.offset(-2.5F, -5F, -4F));
        PartDefinition parpado_izq = cabeza.addOrReplaceChild("parpado_izq", CubeListBuilder.create().texOffs(108, 14)
                .addBox(-1.5F, -1F, -0.25F, 3, 2, 1), PartPose.offset(2.5F, -5F, -4F));
        PartDefinition ceja_der = cabeza.addOrReplaceChild("ceja_der", CubeListBuilder.create().texOffs(116, 14)
                .addBox(-2F, -1F, -1F, 4, 1, 1), PartPose.offset(-2.5F, -6.5F, -4F));
        PartDefinition ceja_izq = cabeza.addOrReplaceChild("ceja_izq", CubeListBuilder.create().texOffs(0, 30)
                .addBox(-2F, -1F, -1F, 4, 1, 1), PartPose.offset(2.5F, -6.5F, -4F));
        PartDefinition nariz = cabeza.addOrReplaceChild("nariz", CubeListBuilder.create().texOffs(10, 30)
                .addBox(-1F, -1F, -4F, 2, 2, 4), PartPose.offset(0F, -3.5F, -4F));
        PartDefinition mandibula = cabeza.addOrReplaceChild("mandibula", CubeListBuilder.create().texOffs(22, 30)
                .addBox(-3.5F, 0F, -1.5F, 7, 2, 3), PartPose.offset(0F, -1F, -3F));
        PartDefinition colmillo_der = mandibula.addOrReplaceChild("colmillo_der", CubeListBuilder.create().texOffs(42, 30)
                .addBox(-0.5F, -2F, -0.2F, 1, 2, 1), PartPose.offset(-2.5F, 0F, -1.5F));
        PartDefinition colmillo_izq = mandibula.addOrReplaceChild("colmillo_izq", CubeListBuilder.create().texOffs(46, 30)
                .addBox(-0.5F, -2F, -0.2F, 1, 2, 1), PartPose.offset(2.5F, 0F, -1.5F));
        PartDefinition oreja_der = cabeza.addOrReplaceChild("oreja_der", CubeListBuilder.create().texOffs(50, 30)
                .addBox(-6F, -2F, -0.5F, 6, 3, 1), PartPose.offset(-5F, -4F, 0F));
        PartDefinition oreja_izq = cabeza.addOrReplaceChild("oreja_izq", CubeListBuilder.create().texOffs(64, 30)
                .addBox(0F, -2F, -0.5F, 6, 3, 1), PartPose.offset(5F, -4F, 0F));
        PartDefinition arete = oreja_izq.addOrReplaceChild("arete", CubeListBuilder.create().texOffs(78, 30)
                .addBox(-1F, 0F, -1F, 2, 2, 1), PartPose.offset(4F, 1F, 0F));
        PartDefinition gorro = cabeza.addOrReplaceChild("gorro", CubeListBuilder.create().texOffs(84, 30)
                .addBox(-4.5F, -2F, -4.5F, 9, 3, 9), PartPose.offset(0F, -8F, 0F));
        PartDefinition cono = gorro.addOrReplaceChild("cono", CubeListBuilder.create().texOffs(0, 42)
                .addBox(-3F, -3F, -3F, 6, 3, 6), PartPose.offset(0F, -2F, 0F));
        PartDefinition punta = cono.addOrReplaceChild("punta", CubeListBuilder.create().texOffs(24, 42)
                .addBox(-1.5F, -3F, -1.5F, 3, 3, 3), PartPose.offset(0F, -3F, 0F));
        PartDefinition cascabel = punta.addOrReplaceChild("cascabel", CubeListBuilder.create().texOffs(36, 42)
                .addBox(-1.5F, -2F, -1.5F, 3, 2, 3), PartPose.offset(0F, -3F, 0F));
        return LayerDefinition.create(malla, 128, 128);
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    @Override
    public void setupAnim(Duende e, float paso, float fuerza, float edad, float giro, float inclinacion) {
        raiz.getAllParts().forEach(ModelPart::resetPose);
        float parpadeo = (edad + e.getId() * 13) % 70;
        parpado_der.visible = parpadeo < 4;
        parpado_izq.visible = parpadeo < 4;
        cabeza.yRot = giro * Mth.DEG_TO_RAD;
        cabeza.xRot = inclinacion * Mth.DEG_TO_RAD;
        pierna_der.xRot = Mth.cos(paso * 0.8F) * 1.3F * fuerza;
        pierna_izq.xRot = -pierna_der.xRot;
        pie_der.xRot = Math.max(0, -pierna_der.xRot) * 0.6F;
        pie_izq.xRot = Math.max(0, -pierna_izq.xRot) * 0.6F;
        float rebote = Math.abs(Mth.sin(paso * 0.8F)) * fuerza * 1.5F;
        float aire = Mth.sin(edad * 0.1F) * 0.3F;
        cabeza.y += aire - rebote;
        cuerpo.y += aire * 0.5F - rebote;
        brazo_der.y -= rebote;
        brazo_izq.y -= rebote;
        oreja_der.zRot = 0.35F + Mth.sin(edad * 0.2F) * 0.12F + rebote * 0.2F;
        oreja_izq.zRot = -oreja_der.zRot;
        cono.zRot = 0.3F + Mth.sin(edad * 0.15F) * 0.15F;
        punta.zRot = 0.5F + Mth.sin(edad * 0.15F - 0.8F) * 0.3F;
        cascabel.zRot = Mth.sin(edad * 0.5F) * 0.4F;
        // golpe con los dos brazos
        float golpe = attackTime > 0 ? Mth.sin(attackTime * Mth.PI) : 0F;
        if (e.isAggressive()) {
            oreja_der.zRot += Mth.sin(edad * 1.4F) * 0.25F;
            oreja_izq.zRot = -oreja_der.zRot;
            cabeza.zRot = Mth.sin(edad * 0.9F) * 0.15F;
            cuerpo.xRot = 0.3F;
            cabeza.z -= 2;
            brazo_der.xRot = -1.5F + Mth.sin(edad * 0.8F) * 0.6F;
            brazo_izq.xRot = -1.5F - Mth.sin(edad * 0.8F) * 0.6F;
            mano_der.xRot = -0.4F;
            mano_izq.xRot = -0.4F;
            mandibula.xRot = 0.3F + Math.abs(Mth.sin(edad * 0.6F)) * 0.4F;
            ceja_der.zRot = 0.45F;
            ceja_izq.zRot = -0.45F;
        } else {
            brazo_der.xRot = -pierna_der.xRot * 0.8F;
            brazo_izq.xRot = pierna_der.xRot * 0.8F;
            brazo_der.zRot = 0.15F + Mth.sin(edad * 0.07F) * 0.08F;
            brazo_izq.zRot = -brazo_der.zRot;
            cabeza.zRot = Mth.sin(edad * 0.05F) * 0.12F;
            ceja_der.zRot = 0.2F;
            ceja_izq.zRot = -0.2F;
            // cada cierto tiempo se rie frotandose las manos
            if ((edad + e.getId() * 31) % 160 < 30 && fuerza < 0.1F) {
                brazo_der.xRot = -1.0F;
                brazo_izq.xRot = -1.0F;
                brazo_der.zRot = -0.5F + Mth.sin(edad * 1.2F) * 0.1F;
                brazo_izq.zRot = -brazo_der.zRot;
                mandibula.xRot = Math.abs(Mth.sin(edad * 0.9F)) * 0.5F;
            } else if ((edad + e.getId() * 47) % 220 < 40 && fuerza < 0.1F) {
                // mira a los lados como buscando
                cabeza.yRot += Mth.sin(edad * 0.3F) * 0.9F;
                brazo_der.xRot = -2.2F;
                mano_der.xRot = -0.6F;
            }
        }
        brazo_der.xRot -= golpe * 1.4F;
        brazo_izq.xRot -= golpe * 1.4F;
        if (e.preparando()) {
            // agachado y con los brazos atras antes de saltar
            cabeza.y += 2.5F;
            cuerpo.y += 2F;
            brazo_der.y += 2F;
            brazo_izq.y += 2F;
            cuerpo.xRot = 0.5F;
            brazo_der.xRot = 1.1F;
            brazo_izq.xRot = 1.1F;
        }
    }
}
