package com.lach.apothicpots;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Filter on a filter pot: up to 9 ghost items. Deny mode voids the listed items, allow mode keeps only them.
 * Matches by item only, so one rotten flesh entry catches every rotten flesh.
 */
public record FilterData(boolean allow, List<Item> items) {
    public static final int SIZE = 9;

    public static final Codec<FilterData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("allow", false).forGetter(FilterData::allow),
            BuiltInRegistries.ITEM.byNameCodec().listOf().optionalFieldOf("items", List.of()).forGetter(FilterData::items)
    ).apply(i, FilterData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FilterData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, FilterData::allow,
            ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list(SIZE)), FilterData::items,
            FilterData::new);

    public static final FilterData EMPTY = new FilterData(false, List.of());

    public FilterData {
        List<Item> fixed = new ArrayList<>(SIZE);
        for (int s = 0; s < SIZE; s++) fixed.add(s < items.size() && items.get(s) != null ? items.get(s) : Items.AIR);
        items = List.copyOf(fixed);
    }

    /** New filter pots start in deny mode with the config's default list. */
    public static FilterData defaults() {
        List<Item> list = new ArrayList<>();
        for (String id : Config.FILTER_DEFAULTS.get()) {
            ResourceLocation rl = ResourceLocation.tryParse(id.trim());
            if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl)) continue;
            Item item = BuiltInRegistries.ITEM.get(rl);
            if (item != Items.AIR && !list.contains(item)) list.add(item);
            if (list.size() == SIZE) break;
        }
        return new FilterData(false, list);
    }

    public Item get(int slot) {
        return slot >= 0 && slot < SIZE ? items.get(slot) : Items.AIR;
    }

    public FilterData with(int slot, Item item) {
        if (slot < 0 || slot >= SIZE) return this;
        List<Item> copy = new ArrayList<>(items);
        // No duplicates: putting an item that's already listed just moves it.
        if (item != Items.AIR) for (int s = 0; s < SIZE; s++) if (copy.get(s) == item) copy.set(s, Items.AIR);
        copy.set(slot, item);
        return new FilterData(allow, copy);
    }

    public FilterData toggled() {
        return new FilterData(!allow, items);
    }

    public int count() {
        int n = 0;
        for (Item item : items) if (item != Items.AIR) n++;
        return n;
    }

    /** True if the item should leave the pot, false if it gets voided. */
    public boolean keeps(ItemStack stack) {
        if (stack.isEmpty()) return true;
        boolean listed = items.contains(stack.getItem());
        return allow == listed;
    }

}
