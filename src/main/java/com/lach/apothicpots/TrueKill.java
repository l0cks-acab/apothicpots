package com.lach.apothicpots;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.darkhax.botanypots.common.impl.block.entity.AbstractBotanyPotBlockEntity;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * True kill upgrade: right-click a spawner pot with a nether star (item tag {@code apothicpots:true_kill_items}).
 * Each kill in that pot then fires the mob drops event like a real death, so mods that add drops there
 * (Mystical Agriculture essence and Mystical Enlightenment, Apothic Scavenger, capturing eggs...) work.
 */
public final class TrueKill {
    public static final TagKey<Item> ITEMS = TagKey.create(Registries.ITEM, ApothicPots.id("true_kill_items"));

    public static final Supplier<DataComponentType<Boolean>> COMPONENT = PotFilter.COMPONENTS.registerComponentType("true_kill",
            b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));
    public static final Supplier<AttachmentType<Boolean>> ATTACHMENT = PotXp.ATTACHMENTS.register("true_kill",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).build());

    private TrueKill() {}

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, TrueKill::onUse);
        NeoForge.EVENT_BUS.addListener(TrueKill::onDrops);
    }

    public static boolean has(BlockEntity be) {
        return be.getExistingData(ATTACHMENT).orElse(false);
    }

    public static boolean active(BlockEntity be) {
        return Config.TRUE_KILL.get() && has(be);
    }

    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        ItemStack held = event.getItemStack();
        if (!held.is(ITEMS) || !Config.TRUE_KILL.get()) return;
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof AbstractBotanyPotBlockEntity pot)) return;
        if (SpawnerInfo.of(pot.getSeedItem()) == null) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getLevel().isClientSide) return;
        Player player = event.getEntity();
        if (has(pot)) {
            player.displayClientMessage(Component.translatable("message.apothicpots.true_kill_already"), true);
            return;
        }
        pot.setData(ATTACHMENT, true);
        pot.setChanged();
        event.getLevel().sendBlockUpdated(pot.getBlockPos(), pot.getBlockState(), pot.getBlockState(), 3);
        if (!player.getAbilities().instabuild) held.shrink(1);
        player.displayClientMessage(Component.translatable("message.apothicpots.true_kill_applied"), true);
        event.getLevel().playSound(null, pot.getBlockPos(), SoundEvents.WITHER_SPAWN, SoundSource.BLOCKS, 0.3f, 1.6f);
    }

    /** Broken pots keep the upgrade on the dropped item. */
    private static void onDrops(BlockDropsEvent event) {
        if (!(event.getBlockEntity() instanceof AbstractBotanyPotBlockEntity pot) || !has(pot)) return;
        Item potItem = event.getState().getBlock().asItem();
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.is(potItem)) {
                stack.set(COMPONENT.get(), true);
                drop.setItem(stack);
                return;
            }
        }
    }

    /** One kill's loot through the mob drops event, as if the mob had died in the world. */
    public static void fireDrops(ServerLevel level, LivingEntity mob, DamageSource source, List<ItemStack> loot, Consumer<ItemStack> out) {
        List<ItemEntity> entities = new ArrayList<>(loot.size());
        for (ItemStack stack : loot) {
            if (!stack.isEmpty()) entities.add(new ItemEntity(level, mob.getX(), mob.getY(), mob.getZ(), stack));
        }
        if (CommonHooks.onLivingDrops(mob, source, entities, true)) return;
        for (ItemEntity e : entities) {
            ItemStack stack = e.getItem();
            if (!stack.isEmpty()) out.accept(stack);
        }
    }
}
