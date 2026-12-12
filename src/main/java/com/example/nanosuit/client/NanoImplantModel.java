package com.example.nanosuit.client;

import com.example.nanosuit.NanoSuit;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Геометрия подкожного импланта: тонкая «кожа» вокруг торса, на которой нарисована только задняя грань.
 * Куб в 4 раза больше обычного тела (32x48x16), поэтому текстура задней грани имеет разрешение
 * 32x48 вместо 8x12; при рендере слой уменьшает его обратно в 4 раза (scale 0.25).
 * Раздувание 1.2 после уменьшения даёт 0.3 пикселя модели - чуть выше слоя куртки (0.25).
 */
public final class NanoImplantModel {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NanoSuit.MODID, "nano_implant"), "main");

    /** Во сколько раз куб увеличен относительно настоящего тела. */
    public static final float SCALE = 0.25F;

    private NanoImplantModel() {}

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("skin", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-16.0F, 0.0F, -8.0F, 32.0F, 48.0F, 16.0F, new CubeDeformation(1.2F)), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }
}
