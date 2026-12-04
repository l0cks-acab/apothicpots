package com.lach.apothicpots.mixin;

import com.lach.apothicpots.FilterData;
import com.lach.apothicpots.PotFilter;
import net.darkhax.botanypots.common.impl.block.entity.AbstractBotanyPotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;

/** Filter pot item -> placed pot, and back for pick-block / copy_components. */
@Mixin(value = AbstractBotanyPotBlockEntity.class, remap = false)
public abstract class PotBlockEntityMixin extends RandomizableContainerBlockEntity {
    protected PotBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        FilterData data = input.get(PotFilter.COMPONENT.get());
        if (data != null) this.setData(PotFilter.ATTACHMENT, data);
        if (Boolean.TRUE.equals(input.get(com.lach.apothicpots.TrueKill.COMPONENT.get()))) this.setData(com.lach.apothicpots.TrueKill.ATTACHMENT, true);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        FilterData data = PotFilter.get(this);
        if (data != null) components.set(PotFilter.COMPONENT.get(), data);
        if (com.lach.apothicpots.TrueKill.has(this)) components.set(com.lach.apothicpots.TrueKill.COMPONENT.get(), true);
    }
}
