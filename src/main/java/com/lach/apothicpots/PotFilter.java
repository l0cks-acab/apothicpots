package com.lach.apothicpots;

import java.util.function.Supplier;
import net.darkhax.botanypots.common.impl.block.BotanyPotBlock;
import net.darkhax.botanypots.common.impl.block.PotType;
import net.darkhax.botanypots.common.impl.block.entity.AbstractBotanyPotBlockEntity;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/** Filter pots: a hopper pot crafted with an eye of ender and TNT. The filter lives on the pot and on its item. */
public final class PotFilter {
    public static final TagKey<Item> HOPPER_POTS = TagKey.create(Registries.ITEM, ApothicPots.id("hopper_pots"));

    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ApothicPots.MODID);
    public static final Supplier<DataComponentType<FilterData>> COMPONENT = COMPONENTS.registerComponentType("filter",
            b -> b.persistent(FilterData.CODEC).networkSynchronized(FilterData.STREAM_CODEC));

    public static final Supplier<AttachmentType<FilterData>> ATTACHMENT = PotXp.ATTACHMENTS.register("filter",
            () -> AttachmentType.builder(() -> FilterData.EMPTY).serialize(FilterData.CODEC).build());

    private PotFilter() {}

    public static void init(IEventBus modBus) {
        COMPONENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(PotFilter::onDrops);
    }

    /** Hopper pot item, any colour or material. */
    public static boolean isHopperPot(ItemStack stack) {
        if (stack.is(HOPPER_POTS)) return true;
        return stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof BotanyPotBlock pot && pot.type == PotType.HOPPER;
    }

    @Nullable
    public static FilterData get(BlockEntity be) {
        return be.getExistingData(ATTACHMENT).orElse(null);
    }

    public static void set(BlockEntity be, FilterData data) {
        be.setData(ATTACHMENT, data);
        be.setChanged();
        if (be.getLevel() != null && !be.getLevel().isClientSide) {
            be.getLevel().sendBlockUpdated(be.getBlockPos(), be.getBlockState(), be.getBlockState(), 3);
        }
    }

    /** Broken filter pots keep their filter on the dropped item. */
    private static void onDrops(BlockDropsEvent event) {
        if (!(event.getBlockEntity() instanceof AbstractBotanyPotBlockEntity pot)) return;
        FilterData data = get(pot);
        if (data == null) return;
        Item potItem = event.getState().getBlock().asItem();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.is(potItem) && !stack.has(COMPONENT.get())) {
                stack.set(COMPONENT.get(), data);
                drop.setItem(stack);
                return;
            }
        }
    }
}
