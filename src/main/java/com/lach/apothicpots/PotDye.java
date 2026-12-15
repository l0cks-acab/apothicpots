package com.lach.apothicpots;

import java.util.Arrays;
import java.util.Comparator;
import net.darkhax.botanypots.common.impl.block.BotanyPotBlock;
import net.darkhax.botanypots.common.impl.block.entity.AbstractBotanyPotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Right-click a pot with a dye to recolour it in place. The pot becomes the same kind of pot (terracotta, concrete,
 * glazed terracotta; plain, hopper or waxed; any addon tier) in the dye's colour, and keeps everything in it.
 */
@EventBusSubscriber(modid = ApothicPots.MODID)
public final class PotDye {
    /** Longest names first so light_blue isn't read as blue. */
    private static final DyeColor[] COLORS = Arrays.stream(DyeColor.values())
            .sorted(Comparator.comparingInt((DyeColor c) -> c.getName().length()).reversed()).toArray(DyeColor[]::new);
    private static final String[] MATERIALS = {"glazed_terracotta_", "terracotta_", "concrete_"};

    private PotDye() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof DyeItem dye) || !Config.POT_DYEING.get()) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof BotanyPotBlock)) return;
        Block target = recoloured(state.getBlock(), dye.getDyeColor());
        if (target == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;

        if (!(level.getBlockEntity(pos) instanceof AbstractBotanyPotBlockEntity pot)) return;
        CompoundTag tag = pot.saveWithoutMetadata(level.registryAccess());
        DataComponentMap components = pot.components();
        // Empty the old pot first so replacing the block doesn't spill its soil, seed and tool.
        if (pot instanceof Container c) c.clearContent();
        level.setBlock(pos, copyProperties(state, target.defaultBlockState()), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof AbstractBotanyPotBlockEntity fresh) {
            fresh.loadWithComponents(tag, level.registryAccess());
            fresh.setComponents(components);
            fresh.setChanged();
            BlockState now = level.getBlockState(pos);
            level.sendBlockUpdated(pos, now, now, Block.UPDATE_ALL);
        }
        if (!event.getEntity().getAbilities().instabuild) stack.shrink(1);
        level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1f, 1f);
    }

    /** The same pot in another colour, or null if it has no colour variant or already has that colour. */
    static @Nullable Block recoloured(Block block, DyeColor color) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        String path = id.getPath();
        String next = null;
        for (String material : MATERIALS) {
            int at = path.indexOf(material);
            if (at < 0) continue;
            String before = path.substring(0, at);
            String rest = path.substring(at);
            // Strip a colour right before the material, if any; what's left in front is a tier prefix like "elite_".
            for (DyeColor c : COLORS) {
                String token = c.getName() + "_";
                if (before.endsWith(token) && (before.length() == token.length() || before.charAt(before.length() - token.length() - 1) == '_')) {
                    before = before.substring(0, before.length() - token.length());
                    break;
                }
            }
            next = before + color.getName() + "_" + rest;
            break;
        }
        if (next == null || next.equals(path)) return null;
        ResourceLocation nextId = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), next);
        Block out = BuiltInRegistries.BLOCK.getOptional(nextId).orElse(null);
        return out instanceof BotanyPotBlock ? out : null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState copyProperties(BlockState from, BlockState to) {
        for (Property p : from.getProperties()) {
            if (to.hasProperty(p)) to = to.setValue(p, from.getValue(p));
        }
        return to;
    }
}
