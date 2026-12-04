package com.lach.apothicpots.mixin;

import com.lach.apothicpots.FilterData;
import com.lach.apothicpots.PotFilter;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import net.darkhax.botanypots.common.api.context.BlockEntityContext;
import net.darkhax.botanypots.common.api.context.BotanyPotContext;
import net.darkhax.botanypots.common.api.data.recipes.crop.Crop;
import net.darkhax.botanypots.common.impl.block.entity.BotanyPotBlockEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Filter pots: harvest drops pass the filter before they reach the pot's output slots. */
@Mixin(value = BotanyPotBlockEntity.class, remap = false)
public abstract class HopperHarvestMixin {
    @WrapOperation(method = "tickPot", at = @At(value = "INVOKE",
            target = "Lnet/darkhax/botanypots/common/api/data/recipes/crop/Crop;onHarvest(Lnet/darkhax/botanypots/common/api/context/BotanyPotContext;Lnet/minecraft/world/level/Level;Ljava/util/function/Consumer;)V"))
    private static void apothicpots$filter(Crop crop, BotanyPotContext ctx, Level level, Consumer<ItemStack> out, Operation<Void> original) {
        FilterData filter = ctx instanceof BlockEntityContext be ? PotFilter.get(be.pot()) : null;
        if (filter == null) {
            original.call(crop, ctx, level, out);
            return;
        }
        original.call(crop, ctx, level, (Consumer<ItemStack>) stack -> {
            if (filter.keeps(stack)) out.accept(stack);
        });
    }
}
