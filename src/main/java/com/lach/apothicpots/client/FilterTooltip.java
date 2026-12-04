package com.lach.apothicpots.client;

import com.lach.apothicpots.ApothicPots;
import com.lach.apothicpots.FilterData;
import com.lach.apothicpots.PotFilter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Filter pot items say they're filter pots and list what they filter. */
@EventBusSubscriber(modid = ApothicPots.MODID, value = Dist.CLIENT)
public final class FilterTooltip {
    private FilterTooltip() {}

    @SubscribeEvent
    public static void tooltip(ItemTooltipEvent event) {
        var lines = event.getToolTip();
        int at = Math.min(1, lines.size());
        if (Boolean.TRUE.equals(event.getItemStack().get(com.lach.apothicpots.TrueKill.COMPONENT.get()))) {
            lines.add(at++, Component.translatable("tooltip.apothicpots.true_kill").withStyle(ChatFormatting.DARK_PURPLE));
        }
        if (event.getItemStack().is(com.lach.apothicpots.ApothicPots.REAPER_CORE.get())) {
            lines.add(at++, Component.translatable("tooltip.apothicpots.reaper_core").withStyle(ChatFormatting.GRAY));
        }
        FilterData data = event.getItemStack().get(PotFilter.COMPONENT.get());
        if (data == null) return;
        lines.add(at++, Component.translatable("tooltip.apothicpots.filter_pot").withStyle(ChatFormatting.GOLD));
        if (data.count() == 0) {
            lines.add(at, Component.translatable("tooltip.apothicpots.filter_empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        lines.add(at++, Component.translatable(data.allow() ? "tooltip.apothicpots.filter_allow" : "tooltip.apothicpots.filter_deny")
                .withStyle(data.allow() ? ChatFormatting.GREEN : ChatFormatting.RED));
        for (Item item : data.items()) {
            if (item == Items.AIR) continue;
            lines.add(at++, Component.literal("  ").append(new ItemStack(item).getHoverName()).withStyle(ChatFormatting.GRAY));
        }
    }
}
