package com.lach.apothicpots;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Codec;
import java.util.UUID;
import java.util.function.Supplier;
import net.darkhax.botanypots.common.impl.block.entity.BotanyPotBlockEntity;
import net.minecraft.core.UUIDUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Who a pot works for. The pot's kills are made by a fake player with the owner's UUID, so mods that look up the
 * killer's player data (Apotheosis world tier for gems and affixed gear) see the owner.
 */
public final class PotOwner {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ApothicPots.MODID);
    public static final Supplier<AttachmentType<UUID>> OWNER = ATTACHMENTS.register("owner",
            () -> AttachmentType.builder(() -> new UUID(0, 0)).serialize(UUIDUtil.CODEC).build());
    /** Owner's last seen Apotheosis world tier, used while the owner is offline. */
    public static final Supplier<AttachmentType<String>> TIER = ATTACHMENTS.register("owner_tier",
            () -> AttachmentType.builder(() -> "").serialize(Codec.STRING).build());

    private static final ResourceLocation APOTH_TIER = ResourceLocation.fromNamespaceAndPath("apotheosis", "world_tier");

    private PotOwner() {}

    public static void init(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(PotOwner::onPlace);
        NeoForge.EVENT_BUS.addListener(PotOwner::onUse);
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp && !(sp instanceof FakePlayer)
                && event.getLevel().getBlockEntity(event.getPos()) instanceof BotanyPotBlockEntity pot) {
            set(pot, sp);
        }
    }

    /** Pots placed before owners were tracked are claimed by the first player to use them. */
    private static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity() instanceof ServerPlayer sp && !(sp instanceof FakePlayer)
                && event.getLevel().getBlockEntity(event.getPos()) instanceof BotanyPotBlockEntity pot) {
            if (!pot.hasData(OWNER)) set(pot, sp);
            else if (pot.getData(OWNER).equals(sp.getUUID())) remember(pot, sp);
        }
    }

    private static void set(BlockEntity pot, ServerPlayer sp) {
        pot.setData(OWNER, sp.getUUID());
        remember(pot, sp);
        pot.setChanged();
    }

    private static void remember(BlockEntity pot, ServerPlayer sp) {
        String tier = tierName(sp);
        if (tier != null && !tier.equals(pot.getExistingData(TIER).orElse(""))) {
            pot.setData(TIER, tier);
            pot.setChanged();
        }
    }

    /** The killer for a pot: a fake player carrying the owner's UUID and world tier, or the shared fake player. */
    public static FakePlayer killer(ServerLevel level, @Nullable BlockEntity pot) {
        if (pot == null || !pot.hasData(OWNER)) return FakePlayerFactory.getMinecraft(level);
        UUID id = pot.getData(OWNER);
        FakePlayer fake = FakePlayerFactory.get(level, new GameProfile(id, "[ApothicPots]"));
        ServerPlayer real = level.getServer().getPlayerList().getPlayer(id);
        if (real != null) {
            remember(pot, real);
            copyTier(real, fake);
        } else {
            applyTier(fake, pot.getExistingData(TIER).orElse(""));
        }
        return fake;
    }

    @SuppressWarnings("unchecked")
    private static @Nullable AttachmentType<Object> tierType() {
        return (AttachmentType<Object>) NeoForgeRegistries.ATTACHMENT_TYPES.get(APOTH_TIER);
    }

    private static @Nullable String tierName(ServerPlayer sp) {
        AttachmentType<Object> type = tierType();
        return type != null && sp.getData(type) instanceof Enum<?> e ? e.name() : null;
    }

    private static void copyTier(ServerPlayer from, FakePlayer to) {
        AttachmentType<Object> type = tierType();
        if (type != null) to.setData(type, from.getData(type));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void applyTier(FakePlayer fake, String name) {
        AttachmentType<Object> type = tierType();
        if (type == null || name.isEmpty() || !(fake.getData(type) instanceof Enum<?> current)) return;
        try {
            fake.setData(type, Enum.valueOf((Class) current.getDeclaringClass(), name));
        } catch (IllegalArgumentException ignored) {
        }
    }
}
