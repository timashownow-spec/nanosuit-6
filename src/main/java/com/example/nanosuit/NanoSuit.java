package com.example.nanosuit;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(NanoSuit.MODID)
public class NanoSuit {
    public static final String MODID = "nanosuit";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, MODID);

    /** Зелёная частица-«пиксель» наночастиц (вид и поведение задаёт клиентский класс NanoParticle). */
    public static final RegistryObject<SimpleParticleType> NANO_PARTICLE =
            PARTICLES.register("nano", () -> new SimpleParticleType(false));

    /** Синяя частица сборки меха-брони. */
    public static final RegistryObject<SimpleParticleType> MECH_PARTICLE =
            PARTICLES.register("nano_blue", () -> new SimpleParticleType(false));

    public static final RegistryObject<Item> NANO_SUIT = ITEMS.register("nano_suit",
            () -> new NanoSuitItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    public static final RegistryObject<MenuType<NanoSuitMenu>> NANO_MENU = MENUS.register("nano_menu",
            () -> IForgeMenuType.create((id, inv, buf) -> new NanoSuitMenu(id, inv)));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nanosuit"))
                    .icon(() -> new ItemStack(NANO_SUIT.get()))
                    .displayItems((params, out) -> out.accept(NANO_SUIT.get()))
                    .build());

    public NanoSuit() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        PARTICLES.register(bus);
        bus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(new SuitEffects());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        NetworkHandler.init();
    }
}
