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
 * Слой робо-костюма поверх модели игрока.
 *
 * Обычный вид - два прохода: графитовая броня (освещается как всё вокруг) и светящиеся линии
 * (полная яркость, пульсация).
 *
 * Сборка в стиле Mark 85 (progress 0..1; при снятии идёт в обратную сторону): костюм не влетает
 * из воздуха, а «растекается» наночастицами от дугового реактора на груди. У каждой детали есть
 * момент рождения (чем дальше от реактора, тем позже). Деталь рождается как яркий зелёный
 * нано-силуэт, который гаснет, пока из него «твердеет» графитовая броня, а затем вспыхивают
 * светящиеся линии. При снятии - наоборот: броня рассыпается и уходит обратно в реактор.
 */
public class NanoSuitLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_suit.png");
    private static final ResourceLocation GLOW =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_suit_glow.png");
    private static final ResourceLocation FORM =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_suit_form.png");

    /** На какую долю прогресса растянуты моменты рождения деталей. */
    private static final float SPREAD = 0.7F;
    /** Сколько прогресса длится «рождение» одной детали. */
    private static final float WINDOW = 0.3F;

    private final NanoSuitModel model;
    /** Для каждой детали: часть-родитель и (для доп. кубов) сам куб; у базового куба cube == null. */
    private final ModelPart[] parents;
    private final ModelPart[] cubes;
    private final float[] qs;
    private final float[] aForm;
    private final float[] aArmor;
    private final float[] aGlow;
    private final float[] aFlash;

    public NanoSuitLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                         EntityModelSet models) {
        super(parent);
        this.model = new NanoSuitModel(models.bakeLayer(NanoSuitModel.LAYER));

        int n = NanoSuitModel.PIECES.length;
        this.parents = new ModelPart[n];
        this.cubes = new ModelPart[n];
        this.qs = new float[n];
        this.aForm = new float[n];
        this.aArmor = new float[n];
        this.aGlow = new float[n];
        this.aFlash = new float[n];
        for (int i = 0; i < n; i++) {
            NanoSuitModel.Piece piece = NanoSuitModel.PIECES[i];
            this.parents[i] = part(piece.part);
            this.cubes[i] = piece.cube == null ? null : this.parents[i].getChild(piece.cube);
        }
    }

    private ModelPart part(String name) {
        return switch (name) {
            case "head" -> model.head;
            case "body" -> model.body;
            case "right_arm" -> model.rightArm;
            case "left_arm" -> model.leftArm;
            case "right_leg" -> model.rightLeg;
            default -> model.leftLeg;
        };
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;
        float progress = ClientState.progress(player.getUUID());
        if (progress <= 0.0F) return;
        // под полностью собранным мехом костюм не виден (и не торчит сквозь броню)
        if (ClientState.isMech(player.getUUID()) && ClientState.mechProgress(player.getUUID()) >= 1.0F) return;

        getParentModel().copyPropertiesTo(model);
        model.prepareMobModel(player, limbSwing, limbSwingAmount, partialTick);
        model.setupAnim(player, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        model.hat.visible = false;

        boolean assembling = progress < 1.0F;
        for (int i = 0; i < qs.length; i++) {
            float start = NanoSuitModel.PIECES[i].reveal * SPREAD;
            float q = assembling ? Mth.clamp((progress - start) / WINDOW, 0.0F, 1.0F) : 1.0F;
            qs[i] = q;
            // нано-силуэт: резкая вспышка при рождении, затем гаснет
            aForm[i] = q >= 1.0F ? 0.0F : Mth.clamp(q * 8.0F, 0.0F, 1.0F) * (1.0F - q);
            // броня «твердеет» во второй половине рождения
            aArmor[i] = assembling ? Mth.clamp((q - 0.25F) / 0.75F, 0.0F, 1.0F) : 1.0F;
            // светящиеся линии загораются следом, с двойной вспышкой, пока деталь не встала на место
            aGlow[i] = assembling ? Mth.clamp(q * 1.5F - 0.3F, 0.0F, 1.0F) : 1.0F;
            aFlash[i] = q < 1.0F ? aGlow[i] : 0.0F;
        }

        boolean flying = ClientState.isFlying(player.getUUID());
        // маска снята: шлем растворяется (антенна остаётся)
        float mk = ClientState.maskProgress(player.getUUID());
        if (mk > 0.0F) {
            for (int i = 0; i < qs.length; i++) {
                NanoSuitModel.Piece pc = NanoSuitModel.PIECES[i];
                if ("head".equals(pc.part) && !"antenna".equals(pc.cube)) {
                    float keep = 1.0F - mk;
                    aForm[i] *= keep;
                    aArmor[i] *= keep;
                    aGlow[i] *= keep;
                    aFlash[i] *= keep;
                }
            }
        }
        boolean maskFading = mk > 0.0F && mk < 1.0F;

        float pulse = assembling ? 1.0F
                : flying ? 0.9F + 0.1F * (float) Math.sin((player.tickCount + partialTick) * 0.6F)
                : 0.8F + 0.2F * (float) Math.sin((player.tickCount + partialTick) * 0.15F);
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0.0F);

        if (assembling) {
            draw(pose, buffers.getBuffer(RenderType.eyes(FORM)), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 1.0F, aForm);
        }

        RenderType armorType = (assembling || maskFading)
                ? RenderType.entityTranslucent(TEXTURE)
                : RenderType.entityCutoutNoCull(TEXTURE);
        draw(pose, buffers.getBuffer(armorType), light, overlay, 1.0F, aArmor);

        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW));
        draw(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pulse, aGlow);
        if (assembling) {
            draw(pose, glow, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pulse, aFlash);
        }
    }

    /** Рисует каждую деталь со своей прозрачностью alpha[i] (0 - деталь пропускается). */
    private void draw(PoseStack pose, VertexConsumer vc, int light, int overlay, float rgb, float[] alpha) {
        // 1) базовые кубы частей; доп. кубы на это время скрыты, их рисуем отдельно
        for (ModelPart cube : cubes) {
            if (cube != null) cube.visible = false;
        }
        for (int i = 0; i < alpha.length; i++) {
            if (cubes[i] == null && alpha[i] > 0.0F) {
                parents[i].render(pose, vc, light, overlay, rgb, rgb, rgb, alpha[i]);
            }
        }
        for (ModelPart cube : cubes) {
            if (cube != null) cube.visible = true;
        }

        // 2) дополнительные кубы: сначала поза родителя, затем сам куб
        for (int i = 0; i < alpha.length; i++) {
            if (cubes[i] != null && alpha[i] > 0.0F) {
                pose.pushPose();
                parents[i].translateAndRotate(pose);
                cubes[i].render(pose, vc, light, overlay, rgb, rgb, rgb, alpha[i]);
                pose.popPose();
            }
        }
    }
}
