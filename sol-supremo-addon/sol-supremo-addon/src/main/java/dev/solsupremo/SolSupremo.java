package dev.solsupremo;

import dev.solsupremo.config.SolConfig;
import dev.solsupremo.init.ModItems;
import dev.solsupremo.init.ModParticles;
import dev.solsupremo.network.SolNetwork;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(SolSupremo.MOD_ID)
public class SolSupremo {
    public static final String MOD_ID = "solsupremo";

    public SolSupremo() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(bus);
        ModParticles.PARTICLES.register(bus);
        bus.addListener(this::commonSetup);
        bus.addListener(this::buildTabs);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, SolConfig.SPEC);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(SolNetwork::init);
    }

    private void buildTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ModItems.SOLAR_ESSENCE);
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(ModItems.RHITTA);
        }
    }
}
