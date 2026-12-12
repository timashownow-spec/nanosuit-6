package com.example.nanosuit.client;

import com.example.nanosuit.NanoSuit;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Модель меха: отдельная (не гуманоидная) иерархия костей - таз, корпус с наклоном вперёд, голова-кабина,
 * руки с предплечьями, плечевые стволы и «птичьи» ноги (бедро, голень, стопа).
 *
 * ФАЙЛ СГЕНЕРИРОВАН скриптом tools/gen_mech.py - правьте скрипт, а не этот файл.
 */
public final class NanoMechModel {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(NanoSuit.MODID, "nano_mech"), "main");

    private NanoMechModel() {}

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition b_hip = root.addOrReplaceChild("hip", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 7.0F, 0.0F, 0.0F, 0.0F, 0.0F));
        PartDefinition b_torso = b_hip.addOrReplaceChild("torso", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.45F, 0.0F, 0.0F));
        PartDefinition b_head = b_torso.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, -12.0F, -4.0F, -0.45F, 0.0F, 0.0F));
        PartDefinition b_rarm = b_torso.addOrReplaceChild("rarm", CubeListBuilder.create(), PartPose.offsetAndRotation(-11.0F, -10.0F, -1.0F, -0.45F, 0.0F, 0.0F));
        PartDefinition b_larm = b_torso.addOrReplaceChild("larm", CubeListBuilder.create(), PartPose.offsetAndRotation(11.0F, -10.0F, -1.0F, -0.45F, 0.0F, 0.0F));
        PartDefinition b_rfore = b_rarm.addOrReplaceChild("rfore", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition b_lfore = b_larm.addOrReplaceChild("lfore", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition b_rgun = b_torso.addOrReplaceChild("rgun", CubeListBuilder.create(), PartPose.offsetAndRotation(-9.0F, -14.0F, -2.0F, -0.45F, 0.0F, 0.0F));
        PartDefinition b_lgun = b_torso.addOrReplaceChild("lgun", CubeListBuilder.create(), PartPose.offsetAndRotation(9.0F, -14.0F, -2.0F, -0.45F, 0.0F, 0.0F));
        PartDefinition b_rleg = b_hip.addOrReplaceChild("rleg", CubeListBuilder.create(), PartPose.offsetAndRotation(-6.0F, 1.0F, 0.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition b_lleg = b_hip.addOrReplaceChild("lleg", CubeListBuilder.create(), PartPose.offsetAndRotation(6.0F, 1.0F, 0.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition b_rshin = b_rleg.addOrReplaceChild("rshin", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 1.05F, 0.0F, 0.0F));
        PartDefinition b_lshin = b_lleg.addOrReplaceChild("lshin", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 1.05F, 0.0F, 0.0F));
        PartDefinition b_rfoot = b_rshin.addOrReplaceChild("rfoot", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, -0.55F, 0.0F, 0.0F));
        PartDefinition b_lfoot = b_lshin.addOrReplaceChild("lfoot", CubeListBuilder.create(), PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, -0.55F, 0.0F, 0.0F));
        b_hip.addOrReplaceChild("pelvis", CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -3.0F, -5.0F, 14.0F, 5.0F, 10.0F), PartPose.ZERO);
        b_hip.addOrReplaceChild("rear", CubeListBuilder.create().texOffs(48, 0).addBox(-4.0F, -2.0F, 4.5F, 8.0F, 4.0F, 3.0F), PartPose.ZERO);
        b_torso.addOrReplaceChild("carapace", CubeListBuilder.create().texOffs(70, 0).addBox(-9.0F, -12.0F, -8.0F, 18.0F, 10.0F, 14.0F), PartPose.ZERO);
        b_torso.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(134, 0).addBox(-7.0F, -11.0F, -10.5F, 14.0F, 7.0F, 3.0F), PartPose.ZERO);
        b_torso.addOrReplaceChild("core", CubeListBuilder.create().texOffs(168, 0).addBox(-2.0F, -9.5F, -11.4F, 4.0F, 4.0F, 1.0F), PartPose.ZERO);
        b_torso.addOrReplaceChild("belly", CubeListBuilder.create().texOffs(178, 0).addBox(-6.0F, -4.5F, -9.8F, 12.0F, 4.0F, 3.0F), PartPose.ZERO);
        b_torso.addOrReplaceChild("ridge", CubeListBuilder.create().texOffs(208, 0).addBox(-2.0F, -14.0F, -7.0F, 4.0F, 2.0F, 14.0F), PartPose.ZERO);
        b_torso.addOrReplaceChild("pack", CubeListBuilder.create().texOffs(0, 24).addBox(-6.0F, -12.0F, 6.0F, 12.0F, 11.0F, 6.0F), PartPose.ZERO);
        b_torso.addOrReplaceChild("handle", CubeListBuilder.create().texOffs(36, 24).addBox(-2.0F, -13.0F, 9.0F, 4.0F, 1.0F, 1.0F), PartPose.ZERO);
        b_torso.addOrReplaceChild("tank", CubeListBuilder.create().texOffs(46, 24).addBox(-5.0F, -18.5F, 4.5F, 10.0F, 6.0F, 10.0F), PartPose.ZERO);
        b_head.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(86, 24).addBox(-6.0F, 0.5F, -6.0F, 12.0F, 3.0F, 12.0F), PartPose.ZERO);
        b_head.addOrReplaceChild("dome", CubeListBuilder.create().texOffs(134, 24).addBox(-7.0F, -11.0F, -7.0F, 14.0F, 12.0F, 14.0F), PartPose.ZERO);
        b_head.addOrReplaceChild("sensor", CubeListBuilder.create().texOffs(190, 24).addBox(-5.0F, -7.0F, -9.0F, 10.0F, 4.0F, 2.0F), PartPose.ZERO);
        b_head.addOrReplaceChild("brow", CubeListBuilder.create().texOffs(214, 24).addBox(-6.0F, -12.0F, -9.0F, 12.0F, 2.0F, 4.0F), PartPose.ZERO);
        b_head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 50).addBox(-4.0F, 0.0F, -8.5F, 8.0F, 3.0F, 3.0F), PartPose.ZERO);
        b_head.addOrReplaceChild("pod", CubeListBuilder.create().texOffs(22, 50).addBox(-10.0F, -8.0F, -2.5F, 3.0F, 5.0F, 5.0F), PartPose.ZERO);
        b_head.addOrReplaceChild("antenna", CubeListBuilder.create().texOffs(38, 50).addBox(5.0F, -23.0F, 2.0F, 1.0F, 12.0F, 1.0F), PartPose.ZERO);
        b_rarm.addOrReplaceChild("pad", CubeListBuilder.create().texOffs(42, 50).addBox(-4.5F, -4.0F, -5.5F, 9.0F, 6.0F, 11.0F), PartPose.ZERO);
        b_larm.addOrReplaceChild("pad", CubeListBuilder.create().texOffs(42, 50).mirror().addBox(-4.5F, -4.0F, -5.5F, 9.0F, 6.0F, 11.0F), PartPose.ZERO);
        b_rarm.addOrReplaceChild("podfront", CubeListBuilder.create().texOffs(82, 50).addBox(-2.0F, -2.5F, -6.5F, 4.0F, 2.0F, 1.0F), PartPose.ZERO);
        b_larm.addOrReplaceChild("podfront", CubeListBuilder.create().texOffs(82, 50).mirror().addBox(-2.0F, -2.5F, -6.5F, 4.0F, 2.0F, 1.0F), PartPose.ZERO);
        b_rarm.addOrReplaceChild("upper", CubeListBuilder.create().texOffs(92, 50).addBox(-2.5F, 1.0F, -3.0F, 5.0F, 9.0F, 6.0F), PartPose.ZERO);
        b_larm.addOrReplaceChild("upper", CubeListBuilder.create().texOffs(92, 50).mirror().addBox(-2.5F, 1.0F, -3.0F, 5.0F, 9.0F, 6.0F), PartPose.ZERO);
        b_rfore.addOrReplaceChild("elbow", CubeListBuilder.create().texOffs(114, 50).addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F), PartPose.ZERO);
        b_lfore.addOrReplaceChild("elbow", CubeListBuilder.create().texOffs(114, 50).mirror().addBox(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F), PartPose.ZERO);
        b_rfore.addOrReplaceChild("bracer", CubeListBuilder.create().texOffs(138, 50).addBox(-3.5F, 1.0F, -4.0F, 7.0F, 8.0F, 8.0F), PartPose.ZERO);
        b_lfore.addOrReplaceChild("bracer", CubeListBuilder.create().texOffs(138, 50).mirror().addBox(-3.5F, 1.0F, -4.0F, 7.0F, 8.0F, 8.0F), PartPose.ZERO);
        b_rfore.addOrReplaceChild("pouch", CubeListBuilder.create().texOffs(168, 50).addBox(3.0F, 1.5F, -2.0F, 4.0F, 4.0F, 3.0F), PartPose.ZERO);
        b_lfore.addOrReplaceChild("pouch", CubeListBuilder.create().texOffs(168, 50).mirror().addBox(-7.0F, 1.5F, -2.0F, 4.0F, 4.0F, 3.0F), PartPose.ZERO);
        b_rfore.addOrReplaceChild("fist", CubeListBuilder.create().texOffs(182, 50).addBox(-3.0F, 9.0F, -3.5F, 6.0F, 4.0F, 7.0F), PartPose.ZERO);
        b_lfore.addOrReplaceChild("fist", CubeListBuilder.create().texOffs(182, 50).mirror().addBox(-3.0F, 9.0F, -3.5F, 6.0F, 4.0F, 7.0F), PartPose.ZERO);
        b_rfore.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(208, 50).addBox(-2.5F, 13.0F, -3.0F, 2.0F, 4.0F, 2.0F), PartPose.ZERO);
        b_lfore.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(208, 50).mirror().addBox(0.5F, 13.0F, -3.0F, 2.0F, 4.0F, 2.0F), PartPose.ZERO);
        b_rfore.addOrReplaceChild("claw2", CubeListBuilder.create().texOffs(216, 50).addBox(0.5F, 13.0F, -3.0F, 2.0F, 4.0F, 2.0F), PartPose.ZERO);
        b_lfore.addOrReplaceChild("claw2", CubeListBuilder.create().texOffs(216, 50).mirror().addBox(-2.5F, 13.0F, -3.0F, 2.0F, 4.0F, 2.0F), PartPose.ZERO);
        b_rgun.addOrReplaceChild("mount", CubeListBuilder.create().texOffs(224, 50).addBox(-2.5F, -1.0F, -3.0F, 5.0F, 4.0F, 7.0F), PartPose.ZERO);
        b_lgun.addOrReplaceChild("mount", CubeListBuilder.create().texOffs(224, 50).mirror().addBox(-2.5F, -1.0F, -3.0F, 5.0F, 4.0F, 7.0F), PartPose.ZERO);
        b_rgun.addOrReplaceChild("shroud", CubeListBuilder.create().texOffs(0, 67).addBox(-2.0F, -1.5F, -11.0F, 4.0F, 4.0F, 8.0F), PartPose.ZERO);
        b_lgun.addOrReplaceChild("shroud", CubeListBuilder.create().texOffs(0, 67).mirror().addBox(-2.0F, -1.5F, -11.0F, 4.0F, 4.0F, 8.0F), PartPose.ZERO);
        b_rgun.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(24, 67).addBox(-1.0F, -0.5F, -19.0F, 2.0F, 2.0F, 16.0F), PartPose.ZERO);
        b_lgun.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(24, 67).mirror().addBox(-1.0F, -0.5F, -19.0F, 2.0F, 2.0F, 16.0F), PartPose.ZERO);
        b_rgun.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(60, 67).addBox(-1.5F, -1.0F, -21.0F, 3.0F, 3.0F, 2.0F), PartPose.ZERO);
        b_lgun.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(60, 67).mirror().addBox(-1.5F, -1.0F, -21.0F, 3.0F, 3.0F, 2.0F), PartPose.ZERO);
        b_rgun.addOrReplaceChild("ammo", CubeListBuilder.create().texOffs(70, 67).addBox(-5.5F, 0.0F, -1.0F, 3.0F, 5.0F, 4.0F), PartPose.ZERO);
        b_lgun.addOrReplaceChild("ammo", CubeListBuilder.create().texOffs(70, 67).mirror().addBox(2.5F, 0.0F, -1.0F, 3.0F, 5.0F, 4.0F), PartPose.ZERO);
        b_rleg.addOrReplaceChild("thigh", CubeListBuilder.create().texOffs(84, 67).addBox(-3.5F, -1.0F, -4.0F, 7.0F, 9.0F, 8.0F), PartPose.ZERO);
        b_lleg.addOrReplaceChild("thigh", CubeListBuilder.create().texOffs(84, 67).mirror().addBox(-3.5F, -1.0F, -4.0F, 7.0F, 9.0F, 8.0F), PartPose.ZERO);
        b_rleg.addOrReplaceChild("slab", CubeListBuilder.create().texOffs(114, 67).addBox(-6.5F, 0.0F, -4.0F, 3.0F, 8.0F, 8.0F), PartPose.ZERO);
        b_lleg.addOrReplaceChild("slab", CubeListBuilder.create().texOffs(114, 67).mirror().addBox(3.5F, 0.0F, -4.0F, 3.0F, 8.0F, 8.0F), PartPose.ZERO);
        b_rleg.addOrReplaceChild("front", CubeListBuilder.create().texOffs(136, 67).addBox(-3.5F, 0.0F, -6.0F, 7.0F, 6.0F, 2.0F), PartPose.ZERO);
        b_lleg.addOrReplaceChild("front", CubeListBuilder.create().texOffs(136, 67).mirror().addBox(-3.5F, 0.0F, -6.0F, 7.0F, 6.0F, 2.0F), PartPose.ZERO);
        b_rleg.addOrReplaceChild("hipjoint", CubeListBuilder.create().texOffs(154, 67).addBox(-2.5F, -3.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
        b_lleg.addOrReplaceChild("hipjoint", CubeListBuilder.create().texOffs(154, 67).mirror().addBox(-2.5F, -3.5F, -2.5F, 5.0F, 5.0F, 5.0F), PartPose.ZERO);
        b_rshin.addOrReplaceChild("knee", CubeListBuilder.create().texOffs(174, 67).addBox(-4.0F, -3.0F, -4.5F, 8.0F, 6.0F, 7.0F), PartPose.ZERO);
        b_lshin.addOrReplaceChild("knee", CubeListBuilder.create().texOffs(174, 67).mirror().addBox(-4.0F, -3.0F, -4.5F, 8.0F, 6.0F, 7.0F), PartPose.ZERO);
        b_rshin.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(204, 67).addBox(-3.0F, 2.0F, -3.0F, 6.0F, 10.0F, 6.0F), PartPose.ZERO);
        b_lshin.addOrReplaceChild("shin", CubeListBuilder.create().texOffs(204, 67).mirror().addBox(-3.0F, 2.0F, -3.0F, 6.0F, 10.0F, 6.0F), PartPose.ZERO);
        b_rshin.addOrReplaceChild("calf", CubeListBuilder.create().texOffs(228, 67).addBox(-5.0F, 2.0F, -2.5F, 2.0F, 7.0F, 5.0F), PartPose.ZERO);
        b_lshin.addOrReplaceChild("calf", CubeListBuilder.create().texOffs(228, 67).mirror().addBox(3.0F, 2.0F, -2.5F, 2.0F, 7.0F, 5.0F), PartPose.ZERO);
        b_rshin.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(0, 85).addBox(-3.5F, 2.0F, -5.0F, 7.0F, 5.0F, 2.0F), PartPose.ZERO);
        b_lshin.addOrReplaceChild("guard", CubeListBuilder.create().texOffs(0, 85).mirror().addBox(-3.5F, 2.0F, -5.0F, 7.0F, 5.0F, 2.0F), PartPose.ZERO);
        b_rfoot.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(18, 85).addBox(-4.5F, -2.0F, -9.0F, 9.0F, 3.0F, 14.0F), PartPose.ZERO);
        b_lfoot.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(18, 85).mirror().addBox(-4.5F, -2.0F, -9.0F, 9.0F, 3.0F, 14.0F), PartPose.ZERO);
        b_rfoot.addOrReplaceChild("toe", CubeListBuilder.create().texOffs(64, 85).addBox(-3.5F, -1.5F, -11.5F, 7.0F, 2.0F, 3.0F), PartPose.ZERO);
        b_lfoot.addOrReplaceChild("toe", CubeListBuilder.create().texOffs(64, 85).mirror().addBox(-3.5F, -1.5F, -11.5F, 7.0F, 2.0F, 3.0F), PartPose.ZERO);
        b_rfoot.addOrReplaceChild("heel", CubeListBuilder.create().texOffs(84, 85).addBox(-3.5F, -3.5F, 2.0F, 7.0F, 3.0F, 3.0F), PartPose.ZERO);
        b_lfoot.addOrReplaceChild("heel", CubeListBuilder.create().texOffs(84, 85).mirror().addBox(-3.5F, -3.5F, 2.0F, 7.0F, 3.0F, 3.0F), PartPose.ZERO);

        return LayerDefinition.create(mesh, 256, 256);
    }

    /** Деталь меха: путь костей от корня, имя куба, момент появления при сборке (0 - у реактора, 1 - самые дальние). */
    public static final class Piece {
        public final String[] path;
        public final String cube;
        public final float reveal;
        /** Деталь маски: растворяется, когда маска снята. */
        public final boolean mask;

        Piece(String[] path, String cube, float reveal, boolean mask) {
            this.path = path;
            this.cube = cube;
            this.reveal = reveal;
            this.mask = mask;
        }
    }

    public static final Piece[] PIECES = {
        new Piece(new String[]{"hip"}, "pelvis", 0.535F, false),
        new Piece(new String[]{"hip"}, "rear", 0.773F, false),
        new Piece(new String[]{"hip", "torso"}, "carapace", 0.397F, false),
        new Piece(new String[]{"hip", "torso"}, "chest", 0.082F, false),
        new Piece(new String[]{"hip", "torso"}, "core", 0.02F, false),
        new Piece(new String[]{"hip", "torso"}, "belly", 0.242F, false),
        new Piece(new String[]{"hip", "torso"}, "ridge", 0.478F, false),
        new Piece(new String[]{"hip", "torso"}, "pack", 0.793F, false),
        new Piece(new String[]{"hip", "torso"}, "handle", 0.83F, false),
        new Piece(new String[]{"hip", "torso"}, "tank", 0.863F, false),
        new Piece(new String[]{"hip", "torso", "head"}, "collar", 0.258F, false),
        new Piece(new String[]{"hip", "torso", "head"}, "dome", 0.495F, true),
        new Piece(new String[]{"hip", "torso", "head"}, "sensor", 0.48F, true),
        new Piece(new String[]{"hip", "torso", "head"}, "brow", 0.705F, true),
        new Piece(new String[]{"hip", "torso", "head"}, "jaw", 0.225F, true),
        new Piece(new String[]{"hip", "torso", "head"}, "pod", 0.613F, false),
        new Piece(new String[]{"hip", "torso", "head"}, "antenna", 1.0F, false),
        new Piece(new String[]{"hip", "torso", "rarm"}, "pad", 0.611F, false),
        new Piece(new String[]{"hip", "torso", "larm"}, "pad", 0.611F, false),
        new Piece(new String[]{"hip", "torso", "rarm"}, "podfront", 0.537F, false),
        new Piece(new String[]{"hip", "torso", "larm"}, "podfront", 0.537F, false),
        new Piece(new String[]{"hip", "torso", "rarm"}, "upper", 0.542F, false),
        new Piece(new String[]{"hip", "torso", "larm"}, "upper", 0.542F, false),
        new Piece(new String[]{"hip", "torso", "rarm", "rfore"}, "elbow", 0.553F, false),
        new Piece(new String[]{"hip", "torso", "larm", "lfore"}, "elbow", 0.553F, false),
        new Piece(new String[]{"hip", "torso", "rarm", "rfore"}, "bracer", 0.591F, false),
        new Piece(new String[]{"hip", "torso", "larm", "lfore"}, "bracer", 0.591F, false),
        new Piece(new String[]{"hip", "torso", "rarm", "rfore"}, "pouch", 0.427F, false),
        new Piece(new String[]{"hip", "torso", "larm", "lfore"}, "pouch", 0.427F, false),
        new Piece(new String[]{"hip", "torso", "rarm", "rfore"}, "fist", 0.711F, false),
        new Piece(new String[]{"hip", "torso", "larm", "lfore"}, "fist", 0.711F, false),
        new Piece(new String[]{"hip", "torso", "rarm", "rfore"}, "claw", 0.825F, false),
        new Piece(new String[]{"hip", "torso", "larm", "lfore"}, "claw", 0.825F, false),
        new Piece(new String[]{"hip", "torso", "rarm", "rfore"}, "claw2", 0.759F, false),
        new Piece(new String[]{"hip", "torso", "larm", "lfore"}, "claw2", 0.759F, false),
        new Piece(new String[]{"hip", "torso", "rgun"}, "mount", 0.54F, false),
        new Piece(new String[]{"hip", "torso", "lgun"}, "mount", 0.54F, false),
        new Piece(new String[]{"hip", "torso", "rgun"}, "shroud", 0.502F, false),
        new Piece(new String[]{"hip", "torso", "lgun"}, "shroud", 0.502F, false),
        new Piece(new String[]{"hip", "torso", "rgun"}, "barrel", 0.544F, false),
        new Piece(new String[]{"hip", "torso", "lgun"}, "barrel", 0.544F, false),
        new Piece(new String[]{"hip", "torso", "rgun"}, "muzzle", 0.76F, false),
        new Piece(new String[]{"hip", "torso", "lgun"}, "muzzle", 0.76F, false),
        new Piece(new String[]{"hip", "torso", "rgun"}, "ammo", 0.635F, false),
        new Piece(new String[]{"hip", "torso", "lgun"}, "ammo", 0.635F, false),
        new Piece(new String[]{"hip", "rleg"}, "thigh", 0.58F, false),
        new Piece(new String[]{"hip", "lleg"}, "thigh", 0.58F, false),
        new Piece(new String[]{"hip", "rleg"}, "slab", 0.686F, false),
        new Piece(new String[]{"hip", "lleg"}, "slab", 0.686F, false),
        new Piece(new String[]{"hip", "rleg"}, "front", 0.408F, false),
        new Piece(new String[]{"hip", "lleg"}, "front", 0.408F, false),
        new Piece(new String[]{"hip", "rleg"}, "hipjoint", 0.606F, false),
        new Piece(new String[]{"hip", "lleg"}, "hipjoint", 0.606F, false),
        new Piece(new String[]{"hip", "rleg", "rshin"}, "knee", 0.602F, false),
        new Piece(new String[]{"hip", "lleg", "lshin"}, "knee", 0.602F, false),
        new Piece(new String[]{"hip", "rleg", "rshin"}, "shin", 0.866F, false),
        new Piece(new String[]{"hip", "lleg", "lshin"}, "shin", 0.866F, false),
        new Piece(new String[]{"hip", "rleg", "rshin"}, "calf", 0.869F, false),
        new Piece(new String[]{"hip", "lleg", "lshin"}, "calf", 0.869F, false),
        new Piece(new String[]{"hip", "rleg", "rshin"}, "guard", 0.767F, false),
        new Piece(new String[]{"hip", "lleg", "lshin"}, "guard", 0.767F, false),
        new Piece(new String[]{"hip", "rleg", "rshin", "rfoot"}, "foot", 0.9F, false),
        new Piece(new String[]{"hip", "lleg", "lshin", "lfoot"}, "foot", 0.9F, false),
        new Piece(new String[]{"hip", "rleg", "rshin", "rfoot"}, "toe", 0.773F, false),
        new Piece(new String[]{"hip", "lleg", "lshin", "lfoot"}, "toe", 0.773F, false),
        new Piece(new String[]{"hip", "rleg", "rshin", "rfoot"}, "heel", 0.996F, false),
        new Piece(new String[]{"hip", "lleg", "lshin", "lfoot"}, "heel", 0.996F, false),
    };
}
