package com.example.nanosuit.client;

import com.example.nanosuit.ClientState;
import com.example.nanosuit.NanoSuit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Выдвижная рука-пушка из наночастиц на правой руке.
 *
 * Пушка телескопически выезжает из предплечья (масштаб вдоль руки от запястья), а её детали по
 * очереди «рождаются» от запястья к дулу: яркий зелёный нано-силуэт гаснет, пока из него
 * «твердеет» графитовая броня, затем вспыхивают светящиеся линии. При убирании - наоборот.
 * Поза поднятой руки задаётся в ClientForgeEvents (RenderLivingEvent.Pre), поэтому и кожа, и
 * броня, и пушка следуют за одной и той же костью руки.
 */
public class NanoCannonLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_cannon.png");
    private static final ResourceLocation GLOW =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_cannon_glow.png");
    private static final ResourceLocation FORM =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_cannon_form.png");

    /** На какую долю прогресса растянуты моменты рождения деталей. */
    private static final float SPREAD = 0.6F;
    /** Сколько прогресса длится «рождение» одной детали. */
    private static final float WINDOW = 0.4F;

    private final ModelPart[] pieces;
    private final float[] aForm;
    private final float[] aArmor;
    private final float[] aGlow;
    private final float[] aFlash;

    public NanoCannonLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                           EntityModelSet models) {
        super(parent);
        ModelPart root = models.bakeLayer(NanoCannonModel.LAYER);
        int n = NanoCannonModel.PIECES.length;
        this.pieces = new ModelPart[n];
        this.aForm = new float[n];
        this.aArmor = new float[n];
        this.aGlow = new float[n];
        this.aFlash = new float[n];
        for (int i = 0; i < n; i++) {
            this.pieces[i] = root.getChild(NanoCannonModel.PIECES[i].name);
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        float prog = ClientState.cannonProgress(player.getUUID());
        if (prog <= 0.0F) return;

        boolean building = prog < 1.0F;
        for (int i = 0; i < pieces.length; i++) {
            float start = NanoCannonModel.PIECES[i].reveal * SPREAD;
            float q = building ? Mth.clamp((prog - start) / WINDOW, 0.0F, 1.0F) : 1.0F;
            aForm[i] = q >= 1.0F ? 0.0F : Mth.clamp(q * 8.0F, 0.0F, 1.0F) * (1.0F - q);
            aArmor[i] = building ? Mth.clamp((q - 0.25F) / 0.75F, 0.0F, 1.0F) : 1.0F;
            aGlow[i] = building ? Mth.clamp(q * 1.5F - 0.3F, 0.0F, 1.0F) : 1.0F;
            aFlash[i] = q < 1.0F ? aGlow[i] : 0.0F;
        }

        // телескопическое выдвижение: масштаб вдоль руки от запястья, с замедлением к концу
        float s = 1.0F;
        if (building) {
            float t = Mth.clamp(prog * 1.2F, 0.0F, 1.0F);
            s = Math.max(0.06F, 1.0F - (1.0F - t) * (1.0F - t));
        }
        float wrist = NanoCannonModel.WRIST_Y / 16.0F;

        pose.pushPose();
        getParentModel().rightArm.translateAndRotate(pose);
        pose.translate(0.0F, wrist, 0.0F);
        pose.scale(1.0F, s, 1.0F);
        pose.translate(0.0F, -wrist, 0.0F);

        float pulse = building ? 1.0F : 0.8F + 0.2F * (float) Math.sin((player.tickCount + partialTick) * 0.15F);
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);

        if (building) {
            draw(pose, buffers.getBuffer(RenderType.eyes(FORM)), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 1.0F, aForm);
        }

        RenderType armorType = building
                ? RenderType.entityTranslucent(TEXTURE)
                : RenderType.entityCutoutNoCull(TEXTURE);
        draw(pose, buffers.getBuffer(armorType), light, overlay, 1.0F, aArmor);

        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW));
        draw(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pulse, aGlow);
        if (building) {
            draw(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pulse, aFlash);
        }

        pose.popPose();
    }

    /** Рисует каждую деталь со своей прозрачностью alpha[i] (0 - деталь пропускается). */
    private void draw(PoseStack pose, VertexConsumer vc, int light, int overlay, float rgb, float[] alpha) {
        for (int i = 0; i < pieces.length; i++) {
            if (alpha[i] > 0.0F) {
                pieces[i].render(pose, vc, light, overlay, rgb, rgb, rgb, alpha[i]);
            }
        }
    }
}
