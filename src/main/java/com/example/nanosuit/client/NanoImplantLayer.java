package com.example.nanosuit.client;

import com.example.nanosuit.ClientState;
import com.example.nanosuit.NanoSuit;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Подкожный имплант-чип на спине: шестигранный порт с синим светодиодом, ромбовидные порты и
 * вдавленные борозды вдоль позвоночника, по которым пробегают нанолинии.
 *
 * Виден, пока чип лежит в слоте, а костюм не собран (под собранной бронёй чип скрыт), и скрыт под
 * надетым нагрудником. В первые секунды после вживления борозды «проступают», а светодиод мигает.
 */
public class NanoImplantLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final ResourceLocation SKIN =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_implant.png");
    private static final ResourceLocation GLOW =
            new ResourceLocation(NanoSuit.MODID, "textures/models/nano_implant_glow.png");

    /** Сколько мс борозды «проступают» после вживления. */
    private static final float EMERGE_MS = 1800.0F;
    /** Сколько мс после вживления светодиод мигает часто. */
    private static final long FAST_BLINK_MS = 3500L;

    private final ModelPart implant;

    public NanoImplantLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent,
                            EntityModelSet models) {
        super(parent);
        this.implant = models.bakeLayer(NanoImplantModel.LAYER);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !ClientState.isImplanted(player.getUUID())) return;
        if (!player.getItemBySlot(EquipmentSlot.CHEST).isEmpty()) return;

        float prog = ClientState.progress(player.getUUID());
        if (prog >= 1.0F) return;

        long age = ClientState.implantAgeMs(player.getUUID());
        float emerge = age == Long.MAX_VALUE ? 1.0F : Mth.clamp(age / EMERGE_MS, 0.0F, 1.0F);
        // по мере сборки брони чип «закрывается» ею
        float cover = 1.0F - Mth.clamp(prog * 3.0F, 0.0F, 1.0F);
        float alpha = emerge * cover;
        if (alpha <= 0.01F) return;

        // светодиод: часто мигает при вживлении и сборке, иначе медленно пульсирует
        float led;
        boolean fast = prog > 0.0F || (age != Long.MAX_VALUE && age < FAST_BLINK_MS);
        if (fast) {
            led = ((System.currentTimeMillis() / 120L) % 2L == 0L) ? 1.0F : 0.25F;
        } else {
            led = 0.55F + 0.45F * (float) Math.sin((player.tickCount + partialTick) * 0.12F);
        }

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        pose.scale(NanoImplantModel.SCALE, NanoImplantModel.SCALE, NanoImplantModel.SCALE);

        implant.render(pose, buffers.getBuffer(RenderType.entityTranslucent(SKIN)), light,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, alpha);
        implant.render(pose, buffers.getBuffer(RenderType.eyes(GLOW)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, led, led, led, alpha);

        pose.popPose();
    }
}
