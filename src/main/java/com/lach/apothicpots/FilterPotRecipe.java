package com.lach.apothicpots;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/** Shaped recipe that turns the hopper pot in the grid into a filter pot of the same colour/material. */
public class FilterPotRecipe extends ShapedRecipe {
    final ShapedRecipePattern filterPattern;
    final ItemStack shownResult;

    public FilterPotRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result) {
        super(group, category, pattern, withFilter(result));
        this.filterPattern = pattern;
        this.shownResult = result;
    }

    private static ItemStack withFilter(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.set(PotFilter.COMPONENT.get(), FilterData.EMPTY);
        return copy;
    }

    private static ItemStack findPot(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getItem(i);
            if (PotFilter.isHopperPot(stack)) return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean matches(@NotNull CraftingInput input, @NotNull Level level) {
        if (!super.matches(input, level)) return false;
        ItemStack pot = findPot(input);
        return !pot.isEmpty() && !pot.has(PotFilter.COMPONENT.get());
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull CraftingInput input, @NotNull HolderLookup.Provider registries) {
        ItemStack pot = findPot(input);
        if (pot.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = pot.copyWithCount(1);
        out.set(PotFilter.COMPONENT.get(), FilterData.defaults());
        return out;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return ApothicPots.FILTER_POT.get();
    }

    public static final MapCodec<FilterPotRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(ShapedRecipe::getGroup),
            CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC).forGetter(ShapedRecipe::category),
            ShapedRecipePattern.MAP_CODEC.forGetter(r -> r.filterPattern),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.shownResult)
    ).apply(i, FilterPotRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FilterPotRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, ShapedRecipe::getGroup,
            CraftingBookCategory.STREAM_CODEC, ShapedRecipe::category,
            ShapedRecipePattern.STREAM_CODEC, r -> r.filterPattern,
            ItemStack.STREAM_CODEC, r -> r.shownResult,
            FilterPotRecipe::new);

    public static final RecipeSerializer<FilterPotRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override public @NotNull MapCodec<FilterPotRecipe> codec() { return CODEC; }
        @Override public @NotNull StreamCodec<RegistryFriendlyByteBuf, FilterPotRecipe> streamCodec() { return STREAM_CODEC; }
    };
}
