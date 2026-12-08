package com.lach.apothicpots;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ApothicPots.MODID)
public class ApothicPots {
    public static final String MODID = "apothicpots";

    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SpawnerCrop>> SPAWNER_CROP =
            SERIALIZERS.register("spawner_crop", () -> SpawnerCrop.SERIALIZER);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FilterPotRecipe>> FILTER_POT =
            SERIALIZERS.register("filter_pot", () -> FilterPotRecipe.SERIALIZER);

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredItem<Item> REAPER_CORE = ITEMS.registerSimpleItem("reaper_core",
            new Item.Properties().rarity(Rarity.EPIC).stacksTo(16).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

    public ApothicPots(IEventBus modBus, ModContainer container) {
        SERIALIZERS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) e.accept(REAPER_CORE);
        });
        TrueKill.init(modBus);
        PotFilter.init(modBus);
        PotXp.init(modBus);
        PotOwner.init(modBus);
        Net.init(modBus);
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
