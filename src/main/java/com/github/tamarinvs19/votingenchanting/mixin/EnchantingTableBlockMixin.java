package com.github.tamarinvs19.votingenchanting.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantingTableBlock.class)
public abstract class EnchantingTableBlockMixin {
	@Inject(method = "isValidBookShelf", at = @At("HEAD"), cancellable = true)
	private static void votingEnchanting$allowChiseledBookshelf(
		final Level level,
		final BlockPos pos,
		final BlockPos offset,
		final CallbackInfoReturnable<Boolean> cir
	) {
		BlockState state = level.getBlockState(pos.offset(offset));
		if (state.is(Blocks.CHISELED_BOOKSHELF)
			&& level.getBlockState(pos.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2)).is(BlockTags.ENCHANTMENT_POWER_TRANSMITTER)) {
			cir.setReturnValue(true);
		}
	}
}
