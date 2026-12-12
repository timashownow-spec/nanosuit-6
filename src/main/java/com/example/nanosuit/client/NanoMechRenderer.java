package com.example.nanosuit.client;

import com.example.nanosuit.ClientState;
import com.example.nanosuit.NanoSuit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Рисует МЕХА - отдельную модель, а не скин. Пока мех собирается (или разбирается), детали растут
 * от реактора поверх обычного тела игрока (как у костюма); когда сборка завершена, обычная модель игрока
 * не рисуется вообще - событие отменяется, и остаётся только мех. Мех анимирован кодом: шаг «птичьими»
 * ногами, покачивание корпуса, поворот головы-кабины, плечевые стволы (сложены / взведены, отдача).
 * Когда маска снята, купол кабины растворяется и виден настоящий скин головы игрока.
 */
public final class NanoMechRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_mech.png");
    private static final ResourceLocation GLOW =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_mech_glow.png");
    private static final ResourceLocation FORM =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_mech_form.png");

    private static final float SPREAD = 0.7F;
    private static final float WINDOW = 0.3F;
    /** Насколько ствол поднят в сложенном положении, рад. */
    private static final float GUN_FOLD = 1.55F;

    private static ModelPart root;
    private static final Map<String, ModelPart> BONES = new HashMap<>();
    private static ModelPart[][] chains;
    private static ModelPart[] cubes;
    private static boolean[] mask;
    private static float[] aForm, aArmor, aGlow, aFlash;

    private NanoMechRenderer() {}

    /** Запекает модель меха (вызывается один раз при создании слоёв рендера). */
    public static void init(EntityModelSet models) {
        root = models.bakeLayer(NanoMechModel.LAYER);
        int n = NanoMechModel.PIECES.length;
        chains = new ModelPart[n][];
        cubes = new ModelPart[n];
        mask = new boolean[n];
        aForm = new float[n];
        aArmor = new float[n];
        aGlow = new float[n];
        aFlash = new float[n];
        BONES.clear();
        for (int i = 0; i < n; i++) {
            NanoMechModel.Piece p = NanoMechModel.PIECES[i];
            ModelPart cur = root;
            chains[i] = new ModelPart[p.path.length];
            for (int k = 0; k < p.path.length; k++) {
                cur = cur.getChild(p.path[k]);
                chains[i][k] = cur;
                BONES.put(p.path[k], cur);
            }
            cubes[i] = cur.getChild(p.cube);
            mask[i] = p.mask;
        }
    }

    private static ModelPart bone(String name) {
        return BONES.get(name);
    }

    /**
     * @return true, если мех собран полностью и обычную модель игрока рисовать не нужно (событие отменить)
     */
    public static boolean render(PoseStack ps, MultiBufferSource buffers, int light, AbstractClientPlayer pl,
                                 PlayerModel<?> pm, float pt) {
        if (root == null) return false;
        UUID id = pl.getUUID();
        float progress = ClientState.mechProgress(id);
        if (progress <= 0.0F) return false;
        boolean complete = progress >= 1.0F && ClientState.isMech(id);
        boolean assembling = !complete;
        float maskOff = ClientState.maskProgress(id);

        float swing = pl.walkAnimation.position(pt);
        float amount = Math.min(1.0F, pl.walkAnimation.speed(pt));
        float netYaw = Mth.rotLerp(pt, pl.yHeadRotO, pl.yHeadRot) - Mth.rotLerp(pt, pl.yBodyRotO, pl.yBodyRot);
        float pitch = Mth.lerp(pt, pl.xRotO, pl.getXRot());
        float deploy = ClientState.cannonProgress(id);
        float recoilR = 0.0F, recoilL = 0.0F;
        if (pl == Minecraft.getInstance().player) {
            float r = Math.max(0.0F, 1.0F - (System.currentTimeMillis() - NanoStatus.lastShotMs) / 170.0F);
            if ((NanoStatus.shotCount & 1) == 1) recoilR = r;
            else recoilL = r;
        }
        animate(pl, swing, amount, pl.tickCount + pt, netYaw, pitch, deploy, recoilR, recoilL);

        for (int i = 0; i < cubes.length; i++) {
            float start = NanoMechModel.PIECES[i].reveal * SPREAD;
            float q = assembling ? Mth.clamp((progress - start) / WINDOW, 0.0F, 1.0F) : 1.0F;
            float f = 1.0F;
            if (mask[i]) f = 1.0F - maskOff;
            aForm[i] = (q >= 1.0F ? 0.0F : Mth.clamp(q * 8.0F, 0.0F, 1.0F) * (1.0F - q)) * f;
            aArmor[i] = (assembling ? Mth.clamp((q - 0.25F) / 0.75F, 0.0F, 1.0F) : 1.0F) * f;
            aGlow[i] = (assembling ? Mth.clamp(q * 1.5F - 0.3F, 0.0F, 1.0F) : 1.0F) * f;
            aFlash[i] = q < 1.0F ? aGlow[i] : 0.0F;
        }
        float pulse = assembling ? 1.0F : 0.85F + 0.15F * (float) Math.sin((pl.tickCount + pt) * 0.12F);
        int overlay = LivingEntityRenderer.getOverlayCoords(pl, 0.0F);

        ps.pushPose();
        float yaw = Mth.rotLerp(pt, pl.yBodyRotO, pl.yBodyRot);
        ps.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
        ps.scale(-1.0F, -1.0F, 1.0F);
        ps.translate(0.0F, -1.501F, 0.0F);

        if (assembling) {
            draw(ps, buffers.getBuffer(RenderType.eyes(FORM)), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 1.0F, aForm);
        }
        boolean fading = maskOff > 0.0F && maskOff < 1.0F;
        RenderType armorType = (assembling || fading)
                ? RenderType.entityTranslucent(TEXTURE) : RenderType.entityCutoutNoCull(TEXTURE);
        draw(ps, buffers.getBuffer(armorType), light, overlay, 1.0F, aArmor);
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW));
        draw(ps, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pulse, aGlow);
        if (assembling) {
            draw(ps, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pulse, aFlash);
        }

        // маска снята: в кабине видна настоящая голова игрока (проявляется по мере растворения купола)
        if (complete && maskOff > 0.0F) {
            ps.pushPose();
            bone("hip").translateAndRotate(ps);
            bone("torso").translateAndRotate(ps);
            bone("head").translateAndRotate(ps);
            pm.head.setPos(0.0F, 0.0F, 0.0F);
            pm.head.setRotation(0.0F, 0.0F, 0.0F);
            pm.hat.copyFrom(pm.head);
            VertexConsumer skin = buffers.getBuffer(RenderType.entityTranslucent(pl.getSkinTextureLocation()));
            pm.head.render(ps, skin, light, overlay, 1.0F, 1.0F, 1.0F, maskOff);
            pm.hat.render(ps, skin, light, overlay, 1.0F, 1.0F, 1.0F, maskOff);
            ps.popPose();
        }
        ps.popPose();
        return complete;
    }

    /** Поза меха: покой + шаг, покачивание, голова, стволы. */
    private static void animate(AbstractClientPlayer pl, float limbSwing, float amt, float age,
                                float netYaw, float pitch, float deploy, float recoilR, float recoilL) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float s = limbSwing * 0.6662F;
        float pi = (float) Math.PI;

        ModelPart hip = bone("hip"), torso = bone("torso"), head = bone("head");
        hip.y -= Math.abs(Mth.cos(s)) * 1.3F * amt;
        torso.xRot += Mth.sin(age * 0.07F) * 0.015F;
        torso.yRot += Mth.cos(s) * 0.07F * amt;
        if (pl.isCrouching()) {
            hip.y += 3.0F;
            torso.xRot += 0.18F;
        }

        legs(bone("rleg"), bone("rshin"), bone("rfoot"), s, amt);
        legs(bone("lleg"), bone("lshin"), bone("lfoot"), s + pi, amt);
        bone("rarm").xRot += Mth.cos(s + pi) * 0.4F * amt;
        bone("larm").xRot += Mth.cos(s) * 0.4F * amt;
        bone("rfore").xRot -= Math.max(0.0F, Mth.cos(s + pi)) * 0.25F * amt;
        bone("lfore").xRot -= Math.max(0.0F, Mth.cos(s)) * 0.25F * amt;

        head.yRot += Mth.clamp(netYaw, -70.0F, 70.0F) * Mth.DEG_TO_RAD;
        head.xRot += pitch * Mth.DEG_TO_RAD * 0.8F;

        gun(bone("rgun"), deploy, pitch, recoilR);
        gun(bone("lgun"), deploy, pitch, recoilL);
    }

    private static void legs(ModelPart leg, ModelPart shin, ModelPart foot, float phase, float amt) {
        float hipSwing = Mth.cos(phase) * 0.75F * amt;
        float bend = Math.max(0.0F, -Mth.cos(phase)) * 0.65F * amt; // колено сгибается, пока нога идёт вперёд
        leg.xRot += hipSwing;
        shin.xRot += bend;
        foot.xRot -= (hipSwing + bend) * 0.85F;
    }

    private static void gun(ModelPart gun, float deploy, float pitch, float recoil) {
        gun.xRot -= (1.0F - deploy) * GUN_FOLD;      // сложен: стволы смотрят вверх
        gun.xRot += pitch * Mth.DEG_TO_RAD * deploy;  // взведён: следит за прицелом
        gun.z += recoil * 3.0F;
        gun.xRot -= recoil * 0.06F;
    }

    /** Рисует каждую деталь со своей прозрачностью alpha[i] (0 - деталь пропускается). */
    private static void draw(PoseStack ps, VertexConsumer vc, int light, int overlay, float rgb, float[] alpha) {
        for (int i = 0; i < cubes.length; i++) {
            if (alpha[i] <= 0.0F) continue;
            ps.pushPose();
            for (ModelPart b : chains[i]) b.translateAndRotate(ps);
            cubes[i].render(ps, vc, light, overlay, rgb, rgb, rgb, alpha[i]);
            ps.popPose();
        }
    }
}
