package com.lach.apothicpots.client;

import com.lach.apothicpots.ApothicPots;
import com.lach.apothicpots.FilterData;
import com.lach.apothicpots.Net;
import com.lach.apothicpots.PotFilter;
import java.util.ArrayList;
import java.util.List;
import net.darkhax.botanypots.common.impl.block.entity.AbstractBotanyPotBlockEntity;
import net.darkhax.botanypots.common.impl.block.menu.BotanyPotScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Filter tab on the right of a filter pot's screen: 9 ghost slots and a deny/allow switch. */
@EventBusSubscriber(modid = ApothicPots.MODID, value = Dist.CLIENT)
public final class FilterPanel {
    public static final int W = 68, H = 97;
    private static final int BTN_X = 7, BTN_Y = 18, BTN_W = 54, BTN_H = 14;
    private static final int GRID_X = 7, GRID_Y = 36;

    private FilterPanel() {}

    @Nullable
    public static AbstractBotanyPotBlockEntity pot(BotanyPotScreen screen) {
        try {
            var ctx = screen.getMenu().getContext();
            return ctx == null ? null : ctx.pot();
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    public static FilterData filter(BotanyPotScreen screen) {
        AbstractBotanyPotBlockEntity pot = pot(screen);
        return pot == null ? null : PotFilter.get(pot);
    }

    public static int left(BotanyPotScreen s) { return s.getGuiLeft() + s.getXSize() - 1; }
    public static int top(BotanyPotScreen s) { return s.getGuiTop() + 4; }

    /** Screen area the panel covers, for JEI. */
    public static List<Rect2i> areas(BotanyPotScreen s) {
        return filter(s) == null ? List.of() : List.of(new Rect2i(left(s), top(s), W, H));
    }

    /** Ghost slot under the mouse, or -1. */
    public static int slotAt(BotanyPotScreen s, double mx, double my) {
        int gx = left(s) + GRID_X, gy = top(s) + GRID_Y;
        if (mx < gx || my < gy || mx >= gx + 54 || my >= gy + 54) return -1;
        return (int) ((my - gy) / 18) * 3 + (int) ((mx - gx) / 18);
    }

    /** Ghost slot rectangle in screen space (16x16 item area). */
    public static Rect2i slotRect(BotanyPotScreen s, int slot) {
        return new Rect2i(left(s) + GRID_X + (slot % 3) * 18 + 1, top(s) + GRID_Y + (slot / 3) * 18 + 1, 16, 16);
    }

    private static boolean onButton(BotanyPotScreen s, double mx, double my) {
        int x = left(s) + BTN_X, y = top(s) + BTN_Y;
        return mx >= x && my >= y && mx < x + BTN_W && my < y + BTN_H;
    }

    public static void setSlot(BotanyPotScreen s, int slot, Item item) {
        AbstractBotanyPotBlockEntity pot = pot(s);
        if (pot == null) return;
        PacketDistributor.sendToServer(new Net.SetFilterSlot(pot.getBlockPos(), slot, item));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), item == Items.AIR ? 0.8f : 1.2f, 0.4f));
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof BotanyPotScreen screen)) return;
        FilterData filter = filter(screen);
        if (filter == null) return;
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        int x = left(screen), y = top(screen), mx = event.getMouseX(), my = event.getMouseY();

        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        // Panel, vanilla container style, joined to the main window on the left.
        g.fill(x, y, x + W, y + H, 0xFF000000);
        g.fill(x, y + 1, x + W - 1, y + H - 1, 0xFFC6C6C6);
        g.fill(x, y + 1, x + W - 2, y + 2, 0xFFFFFFFF);
        g.fill(x + W - 3, y + 2, x + W - 2, y + H - 2, 0xFF555555);
        g.fill(x, y + H - 3, x + W - 2, y + H - 2, 0xFF555555);
        g.drawString(font, Component.translatable("gui.apothicpots.filter"), x + 7, y + 6, 0xFF404040, false);

        // Mode switch.
        int bx = x + BTN_X, by = y + BTN_Y;
        boolean hot = onButton(screen, mx, my);
        g.fill(bx, by, bx + BTN_W, by + BTN_H, 0xFF000000);
        g.fill(bx + 1, by + 1, bx + BTN_W - 1, by + BTN_H - 1, hot ? 0xFF8A8AB0 : 0xFF6F6F6F);
        g.fill(bx + 1, by + 1, bx + BTN_W - 1, by + 2, hot ? 0xFFBCBCE0 : 0xFFA8A8A8);
        g.fill(bx + 1, by + BTN_H - 2, bx + BTN_W - 1, by + BTN_H - 1, 0xFF3A3A3A);
        int lamp = filter.allow() ? 0xFF4CD84C : 0xFFE04040;
        g.fill(bx + 4, by + 4, bx + 10, by + 10, 0xFF202020);
        g.fill(bx + 5, by + 5, bx + 9, by + 9, lamp);
        Component mode = Component.translatable(filter.allow() ? "gui.apothicpots.filter_allow" : "gui.apothicpots.filter_deny");
        g.drawString(font, mode, bx + 13 + (BTN_W - 15 - font.width(mode)) / 2, by + 3, 0xFFFFFFFF, true);

        // Ghost slots.
        int gx = x + GRID_X, gy = y + GRID_Y;
        int hover = slotAt(screen, mx, my);
        for (int s = 0; s < FilterData.SIZE; s++) {
            int sx = gx + (s % 3) * 18, sy = gy + (s / 3) * 18;
            g.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
            g.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
            g.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
            g.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
            g.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            Item item = filter.get(s);
            if (item != Items.AIR) {
                g.renderItem(new ItemStack(item), sx + 1, sy + 1);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                // Washed out so it reads as a ghost, tinted by mode.
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, filter.allow() ? 0x3040FF40 : 0x40FF3030);
                g.pose().popPose();
            }
            if (s == hover) {
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0x80FFFFFF);
                g.pose().popPose();
            }
        }
        g.pose().popPose();

        List<Component> tip = new ArrayList<>();
        if (hot) {
            tip.add(mode.copy().withStyle(filter.allow() ? ChatFormatting.GREEN : ChatFormatting.RED));
            tip.add(Component.translatable(filter.allow() ? "gui.apothicpots.filter_allow_desc" : "gui.apothicpots.filter_deny_desc").withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("gui.apothicpots.filter_toggle").withStyle(ChatFormatting.DARK_GRAY));
        } else if (hover >= 0) {
            Item item = filter.get(hover);
            if (item != Items.AIR) {
                tip.add(new ItemStack(item).getHoverName());
                tip.add(Component.translatable("gui.apothicpots.filter_clear").withStyle(ChatFormatting.GRAY));
            } else {
                tip.add(Component.translatable("gui.apothicpots.filter_add").withStyle(ChatFormatting.GRAY));
            }
        }
        if (!tip.isEmpty() && screen.getMenu().getCarried().isEmpty()) {
            List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
            for (Component c : tip) lines.addAll(font.split(c, 170));
            g.renderTooltip(font, lines, mx, my);
        }
    }

    @SubscribeEvent
    public static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof BotanyPotScreen screen)) return;
        FilterData filter = filter(screen);
        if (filter == null) return;
        double mx = event.getMouseX(), my = event.getMouseY();
        if (onButton(screen, mx, my)) {
            event.setCanceled(true);
            AbstractBotanyPotBlockEntity pot = pot(screen);
            if (pot == null) return;
            PacketDistributor.sendToServer(new Net.ToggleFilter(pot.getBlockPos()));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1f));
            return;
        }
        int slot = slotAt(screen, mx, my);
        if (slot >= 0) {
            event.setCanceled(true);
            ItemStack carried = screen.getMenu().getCarried();
            Item item = event.getButton() == 0 && !carried.isEmpty() ? carried.getItem() : Items.AIR;
            if (item != filter.get(slot)) setSlot(screen, slot, item);
            return;
        }
        // Clicks on the panel background shouldn't drop the carried item.
        int x = left(screen), y = top(screen);
        if (mx >= x && my >= y && mx < x + W && my < y + H) event.setCanceled(true);
    }

    /** The screen treats a release outside its window as "throw the carried item"; not over the panel. */
    @SubscribeEvent
    public static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (!(event.getScreen() instanceof BotanyPotScreen screen) || filter(screen) == null) return;
        int x = left(screen), y = top(screen);
        double mx = event.getMouseX(), my = event.getMouseY();
        if (mx >= x && my >= y && mx < x + W && my < y + H) event.setCanceled(true);
    }

    /** Reaper Core badge in the top-right corner of an upgraded pot's screen. */
    @SubscribeEvent
    public static void renderBadge(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof BotanyPotScreen screen)) return;
        AbstractBotanyPotBlockEntity pot = pot(screen);
        if (pot == null || !com.lach.apothicpots.TrueKill.has(pot)) return;
        GuiGraphics g = event.getGuiGraphics();
        int x = screen.getGuiLeft() + screen.getXSize() - 22, y = screen.getGuiTop() + 2;
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.renderItem(new ItemStack(ApothicPots.REAPER_CORE.get()), x, y);
        g.pose().popPose();
        int mx = event.getMouseX(), my = event.getMouseY();
        if (mx >= x && my >= y && mx < x + 16 && my < y + 16 && screen.getMenu().getCarried().isEmpty()) {
            Font font = Minecraft.getInstance().font;
            List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
            lines.add(Component.translatable("item.apothicpots.reaper_core").withStyle(ChatFormatting.DARK_PURPLE).getVisualOrderText());
            lines.addAll(font.split(Component.translatable("gui.apothicpots.true_kill_desc").withStyle(ChatFormatting.GRAY), 170));
            g.renderTooltip(font, lines, mx, my);
        }
    }
}
