package com.lach.apothicpots.mixin;

import com.lach.apothicpots.MekBox;
import net.darkhax.botanypots.common.impl.block.BotanyPotBlock;
import net.darkhax.botanypots.common.impl.block.entity.AbstractBotanyPotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The spawner cage drawn in a pot sits above the pot's own half-block shape; make it clickable. */
@Mixin(value = BotanyPotBlock.class, remap = false)
public abstract class BotanyPotBlockMixin {
    private static final VoxelShape WITH_CAGE = Shapes.or(BotanyPotBlock.SHAPE, Block.box(3, 8, 3, 13, 16, 13));

    @Inject(method = "getShape", at = @At("RETURN"), cancellable = true)
    private void apothicpots$cageShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx, CallbackInfoReturnable<VoxelShape> cir) {
        // Empty context = collision; only the outline/raytrace (player context) grows, so nothing bumps into the cage.
        if (level == null || pos == null || ctx == CollisionContext.empty()) return;
        if (!(level.getBlockEntity(pos) instanceof AbstractBotanyPotBlockEntity pot)) return;
        ItemStack seed = pot.getSeedItem();
        if (seed.is(Items.SPAWNER) || MekBox.isBoxedSpawner(seed)) cir.setReturnValue(WITH_CAGE);
    }
}
