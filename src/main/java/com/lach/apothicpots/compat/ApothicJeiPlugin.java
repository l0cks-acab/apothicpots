package com.lach.apothicpots.compat;

import com.lach.apothicpots.ApothicPots;
import com.lach.apothicpots.DropTable;
import com.lach.apothicpots.DropTable.MobDrops;
import java.util.ArrayList;
import java.util.List;
import com.lach.apothicpots.FilterData;
import com.lach.apothicpots.PotFilter;
import com.lach.apothicpots.client.FilterPanel;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.darkhax.botanypots.common.impl.block.menu.BotanyPotScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

@JeiPlugin
public class ApothicJeiPlugin implements IModPlugin {
    public static final RecipeType<MobDrops> TYPE = RecipeType.create(ApothicPots.MODID, "spawner_pot", MobDrops.class);
    private static IJeiRuntime runtime;
    private static List<MobDrops> shown = List.of();

    @Override
    public ResourceLocation getPluginUid() {
        return ApothicPots.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new SpawnerPotCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(Items.SPAWNER, TYPE);
        for (String pot : new String[]{"terracotta_botany_pot", "terracotta_hopper_botany_pot"}) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("botanypots", pot));
            if (item != Items.AIR) registration.addRecipeCatalyst(item, TYPE);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(BotanyPotScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(BotanyPotScreen screen) {
                return FilterPanel.areas(screen);
            }
        });
        registration.addGhostIngredientHandler(BotanyPotScreen.class, new IGhostIngredientHandler<>() {
            @Override
            public <I> List<Target<I>> getTargetsTyped(BotanyPotScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
                if (FilterPanel.filter(screen) == null) return List.of();
                var stack = ingredient.getItemStack().orElse(ItemStack.EMPTY);
                if (stack.isEmpty()) return List.of();
                List<Target<I>> targets = new ArrayList<>();
                for (int s = 0; s < FilterData.SIZE; s++) {
                    int slot = s;
                    Rect2i area = FilterPanel.slotRect(screen, slot);
                    targets.add(new Target<>() {
                        @Override public Rect2i getArea() { return area; }
                        @Override public void accept(I ignored) { FilterPanel.setSlot(screen, slot, stack.getItem()); }
                    });
                }
                return targets;
            }

            @Override
            public void onComplete() {}
        });
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<ItemStack> pots = new ArrayList<>();
        for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(PotFilter.HOPPER_POTS)) pots.add(new ItemStack(holder));
        if (!pots.isEmpty()) registration.addIngredientInfo(pots, VanillaTypes.ITEM_STACK, Component.translatable("jei.apothicpots.filter_pot"));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
        runtime = jeiRuntime;
        shown = List.of();
        DropTable.onClientUpdate = () -> Minecraft.getInstance().execute(ApothicJeiPlugin::refresh);
        refresh();
    }

    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
        shown = List.of();
    }

    private static void refresh() {
        if (runtime == null) return;
        List<MobDrops> next = DropTable.client;
        if (next == shown) return;
        var manager = runtime.getRecipeManager();
        if (!shown.isEmpty()) manager.hideRecipes(TYPE, shown);
        if (!next.isEmpty()) manager.addRecipes(TYPE, new ArrayList<>(next));
        shown = next;
    }
}
