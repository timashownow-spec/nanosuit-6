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
 * Рука-пушка: набор кубов в системе правой руки (дуло вдоль +y руки). Рисуется слоем NanoCannonLayer
 * на правой руке; каждая деталь - отдельная часть, чтобы собираться из наночастиц по очереди.
 *
 * ФАЙЛ СГЕНЕРИРОВАН скриптом tools/gen_cannon.py - правьте скрипт, а не этот файл.
 */
public final class NanoCannonModel {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NanoSuit.MODID, "nano_cannon"), "main");

    /** Где пушка выезжает из предплечья (единицы модели вдоль руки). */
    public static final float WRIST_Y = 11.0F;

    private NanoCannonModel() {}

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("bracer", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, 4.0F, -3.0F, 6.0F, 8.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("cell", CubeListBuilder.create().texOffs(24, 0).addBox(-2.5F, 5.0F, -5.0F, 3.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("receiver", CubeListBuilder.create().texOffs(34, 0).addBox(-3.5F, 12.0F, -3.0F, 5.0F, 7.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("rail", CubeListBuilder.create().texOffs(54, 0).addBox(-1.5F, 13.0F, -4.0F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("drum", CubeListBuilder.create().texOffs(58, 0).addBox(-3.0F, 13.0F, 2.0F, 4.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(76, 0).addBox(-3.0F, 19.0F, -2.5F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("vent_r", CubeListBuilder.create().texOffs(92, 0).addBox(-4.0F, 20.0F, -1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("vent_l", CubeListBuilder.create().texOffs(92, 0).mirror().addBox(1.0F, 20.0F, -1.5F, 1.0F, 5.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("blade_r", CubeListBuilder.create().texOffs(100, 0).addBox(-5.5F, 14.0F, -0.5F, 1.0F, 14.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("blade_l", CubeListBuilder.create().texOffs(100, 0).mirror().addBox(2.5F, 14.0F, -0.5F, 1.0F, 14.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("bladetip_r", CubeListBuilder.create().texOffs(106, 0).addBox(-5.5F, 28.0F, 0.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("bladetip_l", CubeListBuilder.create().texOffs(106, 0).mirror().addBox(2.5F, 28.0F, 0.0F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        root.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(0, 16).addBox(-3.5F, 26.0F, -3.0F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 64);
    }

    /** Деталь и момент её появления при выдвижении: 0 - у запястья, 1 - у дула. */
    public static final class Piece {
        public final String name;
        public final float reveal;

        Piece(String name, float reveal) {
            this.name = name;
            this.reveal = reveal;
        }
    }

    public static final Piece[] PIECES = {
        new Piece("bracer", 0.16F),
        new Piece("cell", 0.12F),
        new Piece("receiver", 0.46F),
        new Piece("rail", 0.54F),
        new Piece("drum", 0.46F),
        new Piece("barrel", 0.74F),
        new Piece("vent_r", 0.74F),
        new Piece("vent_l", 0.74F),
        new Piece("blade_r", 0.68F),
        new Piece("blade_l", 0.68F),
        new Piece("bladetip_r", 1.0F),
        new Piece("bladetip_l", 1.0F),
        new Piece("muzzle", 0.94F),
    };
}
