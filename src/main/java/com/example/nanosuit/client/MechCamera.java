package com.example.nanosuit.client;

import com.example.nanosuit.ClientState;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.util.Mth;

import java.util.UUID;

/**
 * Кинематографичная камера на время сборки меха-брони (5 секунд): вид от третьего лица, медленный
 * оборот вокруг игрока (поворачивается сам игрок, камера следует за ним), расширение поля зрения,
 * блокировка управления. По окончании возвращается прежний вид.
 */
public final class MechCamera {
    /** Оборот на 360 градусов за 100 тиков. */
    private static final float TURN_PER_TICK = 3.6F;

    private static boolean active;
    private static CameraType saved = CameraType.FIRST_PERSON;

    private MechCamera() {}

    /** Идёт ли сборка меха у локального игрока (тогда управление заблокировано). */
    public static boolean locked() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && ClientState.isMechAssembling(mc.player.getUUID());
    }

    public static void tick(Minecraft mc) {
        if (mc.player == null) {
            reset(mc);
            return;
        }
        boolean asm = locked();
        if (asm && !active) {
            active = true;
            saved = mc.options.getCameraType();
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (asm) {
            mc.player.setYRot(mc.player.getYRot() + TURN_PER_TICK);
            mc.player.setXRot(Mth.lerp(0.15F, mc.player.getXRot(), 14.0F));
        } else if (active) {
            reset(mc);
        }
    }

    public static void reset(Minecraft mc) {
        if (active) {
            active = false;
            mc.options.setCameraType(saved);
        }
    }

    /** Обнуляет ввод игрока на время сборки. */
    public static void freeze(Input in) {
        in.forwardImpulse = 0.0F;
        in.leftImpulse = 0.0F;
        in.up = false;
        in.down = false;
        in.left = false;
        in.right = false;
        in.jumping = false;
        in.shiftKeyDown = false;
    }

    /** Множитель поля зрения: плавно расширяется к середине сборки и возвращается назад. */
    public static float fovScale() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return 1.0F;
        UUID id = mc.player.getUUID();
        if (!ClientState.isMechAssembling(id)) return 1.0F;
        float t = ClientState.mechProgress(id);
        return 1.0F + 0.22F * Mth.sin(t * (float) Math.PI);
    }
}
