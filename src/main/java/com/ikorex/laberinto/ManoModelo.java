package com.ikorex.laberinto;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

public class ManoModelo extends HierarchicalModel<ManoSombra> {
    private final ModelPart raiz;
    private final ModelPart[] dedos = new ModelPart[4];
    private final ModelPart[] puntas = new ModelPart[4];
    private final ModelPart pulgar;

    public ManoModelo(ModelPart raiz) {
        this.raiz = raiz;
        for (int i = 0; i < 4; i++) {
            dedos[i] = raiz.getChild("dedo" + i);
            puntas[i] = dedos[i].getChild("punta");
        }
        pulgar = raiz.getChild("pulgar");
    }

    public static LayerDefinition capa() {
        MeshDefinition malla = new MeshDefinition();
        PartDefinition raiz = malla.getRoot();
        raiz.addOrReplaceChild("brazo", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3F, 12F, 4F, 6, 22, 5), PartPose.ZERO);
        raiz.addOrReplaceChild("palma", CubeListBuilder.create().texOffs(22, 0)
                .addBox(-6F, 4F, 4F, 12, 9, 4), PartPose.ZERO);
        // puño blanco de Santa con pompones y cascabel
        raiz.addOrReplaceChild("muneca", CubeListBuilder.create().texOffs(0, 40)
                .addBox(-5F, 12F, 2F, 10, 5, 9), PartPose.ZERO);
        for (int i = 0; i < 3; i++) {
            raiz.addOrReplaceChild("pompon" + i, CubeListBuilder.create().texOffs(40, 40)
                    .addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3),
                    PartPose.offsetAndRotation(-4F + i * 4F, 17F, 2F, 0.6F, 0.6F, 0F));
        }
        raiz.addOrReplaceChild("cascabel", CubeListBuilder.create().texOffs(40, 48)
                .addBox(-1F, -1F, -1F, 2, 2, 2), PartPose.offsetAndRotation(0F, 19F, 2F, 0F, 0.7F, 0.7F));
        // mechones verdes a los lados de la palma
        for (int i = 0; i < 6; i++) {
            float lado = i < 3 ? -1F : 1F;
            raiz.addOrReplaceChild("mechon" + i, CubeListBuilder.create().texOffs(52, 40)
                    .addBox(-1F, -3F, -0.5F, 2, 3, 1),
                    PartPose.offsetAndRotation(lado * 5.5F, 7F + (i % 3) * 2.5F, 6F, 0F, 0F, lado * 1.0F));
        }
        for (int i = 0; i < 4; i++) {
            PartDefinition dedo = raiz.addOrReplaceChild("dedo" + i, CubeListBuilder.create().texOffs(0, 28)
                    .addBox(-1F, -7F, -1.5F, 2, 7, 3), PartPose.offset(-4.5F + i * 3F, 4F, 6F));
            PartDefinition punta = dedo.addOrReplaceChild("punta", CubeListBuilder.create().texOffs(12, 28)
                    .addBox(-1F, -5F, -1F, 2, 5, 2), PartPose.offset(0F, -7F, 0F));
            punta.addOrReplaceChild("garra", CubeListBuilder.create().texOffs(22, 28)
                    .addBox(-0.5F, -3F, -0.5F, 1, 3, 1), PartPose.offset(0F, -5F, 0F));
        }
        raiz.addOrReplaceChild("pulgar", CubeListBuilder.create().texOffs(28, 28)
                .addBox(-2F, -7F, -1F, 2, 7, 2), PartPose.offset(-6F, 11F, 6F));
        return LayerDefinition.create(malla, 64, 64);
    }

    /** Solo el brazo, para alargarlo cuando la mano sube. */
    public ModelPart brazo() {
        return raiz.getChild("brazo");
    }

    @Override
    public ModelPart root() {
        return raiz;
    }

    /** t = edad de la mano en ticks. */
    public void animar(float t) {
        raiz.getAllParts().forEach(ModelPart::resetPose);
        float c = ManoSombra.cierre(t);
        for (int i = 0; i < 4; i++) {
            // dedos que se retuercen antes de agarrar y aprietan durante el forcejeo
            float tiembla = Mth.sin(t * 1.1F + i * 1.7F) * 0.28F * (1F - c)
                    + Mth.sin(t * 2.2F + i) * 0.07F * ManoSombra.forcejeo(t);
            dedos[i].xRot = Mth.lerp(c, -0.45F, 1.15F) + tiembla;
            puntas[i].xRot = Mth.lerp(c, -0.1F, 0.95F) + tiembla;
            dedos[i].zRot = (i - 1.5F) * 0.18F * (1F - c);
        }
        pulgar.zRot = Mth.lerp(c, -1.0F, -0.25F);
        pulgar.xRot = Mth.lerp(c, -0.2F, 1.3F);
    }

    @Override
    public void setupAnim(ManoSombra e, float paso, float fuerza, float edad, float giro, float inclinacion) {
        animar(edad);
    }
}
