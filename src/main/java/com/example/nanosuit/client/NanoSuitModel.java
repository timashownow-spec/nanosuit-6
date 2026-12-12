package com.example.nanosuit.client;

import com.example.nanosuit.NanoSuit;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Робо-экзоскелет: вся броня - обычная гуманоидная модель, раздутая на 0.5, плюс
 * дополнительные кубы (шлем с гребнем, наплечники, ранец, наколенники, ботинки).
 *
 * ФАЙЛ СГЕНЕРИРОВАН скриптом tools/gen_suit.py - правьте скрипт, а не этот файл.
 */
public class NanoSuitModel extends HumanoidModel<AbstractClientPlayer> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NanoSuit.MODID, "nano_suit"), "main");

    public NanoSuitModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(new CubeDeformation(0.5F), 0.0F);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");
        PartDefinition rightArm = root.getChild("right_arm");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightLeg = root.getChild("right_leg");
        PartDefinition leftLeg = root.getChild("left_leg");

        head.addOrReplaceChild("visor", CubeListBuilder.create().texOffs(0, 32).addBox(-4.0F, -5.5F, -5.1F, 8.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(18, 32).addBox(-0.5F, -10.5F, -3.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(0.05F)), PartPose.ZERO);
        head.addOrReplaceChild("cheek_r", CubeListBuilder.create().texOffs(32, 32).addBox(-5.5F, -4.5F, -2.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.05F)), PartPose.ZERO);
        head.addOrReplaceChild("cheek_l", CubeListBuilder.create().texOffs(32, 32).mirror().addBox(4.5F, -4.5F, -2.0F, 1.0F, 3.0F, 4.0F, new CubeDeformation(0.05F)), PartPose.ZERO);
        head.addOrReplaceChild("antenna", CubeListBuilder.create().texOffs(42, 32).addBox(2.5F, -11.5F, 1.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        head.addOrReplaceChild("chin", CubeListBuilder.create().texOffs(46, 32).addBox(-3.0F, -1.5F, -5.1F, 6.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        body.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(60, 32).addBox(-4.0F, 0.5F, -3.1F, 8.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        body.addOrReplaceChild("core", CubeListBuilder.create().texOffs(78, 32).addBox(-1.5F, 1.5F, -3.6F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        body.addOrReplaceChild("abs", CubeListBuilder.create().texOffs(86, 32).addBox(-3.0F, 6.0F, -2.9F, 6.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        body.addOrReplaceChild("belt", CubeListBuilder.create().texOffs(0, 40).addBox(-5.0F, 10.0F, -3.0F, 10.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        body.addOrReplaceChild("pack", CubeListBuilder.create().texOffs(32, 40).addBox(-4.0F, 1.0F, 2.3F, 8.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        body.addOrReplaceChild("thruster_r", CubeListBuilder.create().texOffs(54, 40).addBox(-3.5F, 8.0F, 4.5F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        body.addOrReplaceChild("thruster_l", CubeListBuilder.create().texOffs(54, 40).mirror().addBox(1.5F, 8.0F, 4.5F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        rightArm.addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(62, 40).addBox(-3.5F, -3.2F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.25F)), PartPose.ZERO);
        leftArm.addOrReplaceChild("pauldron", CubeListBuilder.create().texOffs(62, 40).mirror().addBox(-1.5F, -3.2F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.25F)), PartPose.ZERO);
        rightArm.addOrReplaceChild("sideplate", CubeListBuilder.create().texOffs(82, 40).addBox(-4.3F, -2.6F, -2.0F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        leftArm.addOrReplaceChild("sideplate", CubeListBuilder.create().texOffs(82, 40).mirror().addBox(3.3F, -2.6F, -2.0F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        rightArm.addOrReplaceChild("gauntlet", CubeListBuilder.create().texOffs(92, 40).addBox(-3.5F, 4.5F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.2F)), PartPose.ZERO);
        leftArm.addOrReplaceChild("gauntlet", CubeListBuilder.create().texOffs(92, 40).mirror().addBox(-1.5F, 4.5F, -2.5F, 5.0F, 4.0F, 5.0F, new CubeDeformation(0.2F)), PartPose.ZERO);
        rightArm.addOrReplaceChild("elbow", CubeListBuilder.create().texOffs(112, 40).addBox(-2.5F, 2.6F, 2.1F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        leftArm.addOrReplaceChild("elbow", CubeListBuilder.create().texOffs(112, 40).mirror().addBox(-0.5F, 2.6F, 2.1F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.ZERO);
        rightLeg.addOrReplaceChild("thigh", CubeListBuilder.create().texOffs(0, 51).addBox(-2.5F, 0.5F, -2.8F, 5.0F, 4.0F, 1.0F, new CubeDeformation(0.1F)), PartPose.ZERO);
        leftLeg.addOrReplaceChild("thigh", CubeListBuilder.create().texOffs(0, 51).mirror().addBox(-2.5F, 0.5F, -2.8F, 5.0F, 4.0F, 1.0F, new CubeDeformation(0.1F)), PartPose.ZERO);
        rightLeg.addOrReplaceChild("knee", CubeListBuilder.create().texOffs(12, 51).addBox(-2.5F, 4.8F, -3.3F, 5.0F, 3.0F, 2.0F, new CubeDeformation(0.1F)), PartPose.ZERO);
        leftLeg.addOrReplaceChild("knee", CubeListBuilder.create().texOffs(12, 51).mirror().addBox(-2.5F, 4.8F, -3.3F, 5.0F, 3.0F, 2.0F, new CubeDeformation(0.1F)), PartPose.ZERO);
        rightLeg.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(26, 51).addBox(-2.5F, 8.0F, -2.8F, 5.0F, 3.0F, 1.0F, new CubeDeformation(0.1F)), PartPose.ZERO);
        leftLeg.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(26, 51).mirror().addBox(-2.5F, 8.0F, -2.8F, 5.0F, 3.0F, 1.0F, new CubeDeformation(0.1F)), PartPose.ZERO);
        rightLeg.addOrReplaceChild("boot", CubeListBuilder.create().texOffs(38, 51).addBox(-2.5F, 9.5F, -3.5F, 5.0F, 3.0F, 7.0F, new CubeDeformation(0.15F)), PartPose.ZERO);
        leftLeg.addOrReplaceChild("boot", CubeListBuilder.create().texOffs(38, 51).mirror().addBox(-2.5F, 9.5F, -3.5F, 5.0F, 3.0F, 7.0F, new CubeDeformation(0.15F)), PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    /** Деталь костюма и момент её появления при сборке: 0 - у реактора на груди, 1 - самые дальние. */
    public static final class Piece {
        public final String part;
        /** Имя дополнительного куба; null - сам базовый куб части. */
        public final String cube;
        public final float reveal;

        Piece(String part, String cube, float reveal) {
            this.part = part;
            this.cube = cube;
            this.reveal = reveal;
        }
    }

    public static final Piece[] PIECES = {
        new Piece("head", null, 0.147F),
        new Piece("body", null, 0.0F),
        new Piece("right_arm", null, 0.318F),
        new Piece("left_arm", null, 0.318F),
        new Piece("right_leg", null, 0.535F),
        new Piece("left_leg", null, 0.535F),
        new Piece("head", "visor", 0.376F),
        new Piece("head", "crest", 0.634F),
        new Piece("head", "cheek_r", 0.413F),
        new Piece("head", "cheek_l", 0.413F),
        new Piece("head", "antenna", 0.68F),
        new Piece("head", "chin", 0.187F),
        new Piece("body", "chest", 0.025F),
        new Piece("body", "core", 0.0F),
        new Piece("body", "abs", 0.248F),
        new Piece("body", "belt", 0.422F),
        new Piece("body", "pack", 0.353F),
        new Piece("body", "thruster_r", 0.544F),
        new Piece("body", "thruster_l", 0.544F),
        new Piece("right_arm", "pauldron", 0.358F),
        new Piece("left_arm", "pauldron", 0.358F),
        new Piece("right_arm", "sideplate", 0.466F),
        new Piece("left_arm", "sideplate", 0.466F),
        new Piece("right_arm", "gauntlet", 0.428F),
        new Piece("left_arm", "gauntlet", 0.428F),
        new Piece("right_arm", "elbow", 0.427F),
        new Piece("left_arm", "elbow", 0.427F),
        new Piece("right_leg", "thigh", 0.575F),
        new Piece("left_leg", "thigh", 0.575F),
        new Piece("right_leg", "knee", 0.759F),
        new Piece("left_leg", "knee", 0.759F),
        new Piece("right_leg", "shin", 0.916F),
        new Piece("left_leg", "shin", 0.916F),
        new Piece("right_leg", "boot", 1.0F),
        new Piece("left_leg", "boot", 1.0F),
    };
}
