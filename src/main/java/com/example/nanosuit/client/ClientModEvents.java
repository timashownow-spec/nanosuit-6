package com.example.nanosuit.client;

import com.example.nanosuit.NanoSuit;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = NanoSuit.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    private ClientModEvents() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent e) {
        e.enqueueWork(() -> MenuScreens.register(NanoSuit.NANO_MENU.get(), NanoSuitScreen::new));
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(KeyMappings.TOGGLE);
        e.register(KeyMappings.OPEN);
        e.register(KeyMappings.CANNON);
        e.register(KeyMappings.FLIGHT);
        e.register(KeyMappings.MECH);
        e.register(KeyMappings.MASK);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("nano_hud", NanoHud.OVERLAY);
    }

    /** Внешний вид частицы наночастиц (текстура берётся из assets/nanosuit/particles/nano.json). */
    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent e) {
        e.registerSpriteSet(NanoSuit.NANO_PARTICLE.get(), NanoParticle.Provider::new);
        e.registerSpriteSet(NanoSuit.MECH_PARTICLE.get(), NanoParticle.BlueProvider::new);
    }

    /** Регистрируем геометрию робо-костюма (срабатывает раньше AddLayers). */
    @SubscribeEvent
    public static void layerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions e) {
        e.registerLayerDefinition(NanoSuitModel.LAYER, NanoSuitModel::createLayer);
        e.registerLayerDefinition(NanoMechModel.LAYER, NanoMechModel::createLayer);
        e.registerLayerDefinition(NanoCannonModel.LAYER, NanoCannonModel::createLayer);
        e.registerLayerDefinition(NanoImplantModel.LAYER, NanoImplantModel::createLayer);
    }

    /** Добавляем слой с моделью костюма на обоих типах скинов (обычный и slim). */
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.AddLayers e) {
        NanoMechRenderer.init(e.getEntityModels());
        for (String skin : e.getSkins()) {
            PlayerRenderer renderer = e.getSkin(skin);
            if (renderer != null) {
                // порядок важен: имплант на коже, поверх него броня, затем выдвижная пушка
                renderer.addLayer(new NanoImplantLayer(renderer, e.getEntityModels()));
                renderer.addLayer(new NanoSuitLayer(renderer, e.getEntityModels()));
                renderer.addLayer(new NanoCannonLayer(renderer, e.getEntityModels()));
            }
        }
    }
}
