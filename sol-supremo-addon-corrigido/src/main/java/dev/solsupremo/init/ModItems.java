package dev.solsupremo.init;

import dev.solsupremo.SolSupremo;
import dev.solsupremo.item.RhittaItem;
import dev.solsupremo.item.SolarEssenceItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SolSupremo.MOD_ID);

    public static final RegistryObject<Item> SOLAR_ESSENCE =
            ITEMS.register("solar_essence",
                    () -> new SolarEssenceItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    /** Machado Divino: Rhitta. Dano 10, fogo em todo acerto, ataques mais fortes ao empunhar. */
    public static final RegistryObject<Item> RHITTA =
            ITEMS.register("rhitta",
                    () -> new RhittaItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));

    private ModItems() {}
}
