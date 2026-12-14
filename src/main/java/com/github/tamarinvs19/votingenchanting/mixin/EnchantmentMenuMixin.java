package com.github.tamarinvs19.votingenchanting.mixin;

import com.github.tamarinvs19.votingenchanting.VoteSelector;
import com.google.common.collect.Lists;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantable;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.entity.ChiseledBookShelfBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
	@Shadow
	@Final
	private Container enchantSlots;

	@Shadow
	@Final
	private ContainerLevelAccess access;

	@Shadow
	@Final
	private RandomSource random;

	@Shadow
	@Final
	private DataSlot enchantmentSeed;

	@Unique
	private static final int VOTING_ENCHANTING_MAX_SHELVES = 15;

	@Unique
	private final List<Holder<Enchantment>> votingEnchanting$bookVotes = new ArrayList<>();

	@Inject(method = "slotsChanged", at = @At("HEAD"))
	private void votingEnchanting$refreshBookVotes(final Container container, final CallbackInfo ci) {
		if (container != this.enchantSlots) {
			return;
		}

		this.votingEnchanting$bookVotes.clear();
		this.access.execute((level, pos) -> {
			RandomSource voteRandom = RandomSource.create(this.enchantmentSeed.get() * 31L + 0x9E3779B97F4A7C15L);
			int countedShelves = 0;

			for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
				if (!EnchantingTableBlock.isValidBookShelf(level, pos, offset)) {
					continue;
				}

				if (countedShelves >= VOTING_ENCHANTING_MAX_SHELVES) {
					break;
				}

				countedShelves++;
				BlockPos shelfPos = pos.offset(offset);
				if (!level.getBlockState(shelfPos).is(Blocks.CHISELED_BOOKSHELF)
					|| !(level.getBlockEntity(shelfPos) instanceof ChiseledBookShelfBlockEntity shelf)) {
					continue;
				}

				for (int slot = 0; slot < ChiseledBookShelfBlockEntity.MAX_BOOKS_IN_STORAGE; slot++) {
					ItemStack book = shelf.getItem(slot);
					if (book.isEmpty()) {
						continue;
					}

					ItemEnchantments enchantments = EnchantmentHelper.getEnchantmentsForCrafting(book);
					if (enchantments.isEmpty()) {
						// A book without enchantments still fills a vote slot; it is handled as a random vote later.
						continue;
					}

					List<Holder<Enchantment>> stored = List.copyOf(enchantments.keySet());
					this.votingEnchanting$bookVotes.add(stored.get(voteRandom.nextInt(stored.size())));
				}
			}
		});
	}

	@Inject(method = "getEnchantmentList", at = @At("HEAD"), cancellable = true)
	private void votingEnchanting$getEnchantmentList(
		final RegistryAccess access,
		final ItemStack itemStack,
		final int slot,
		final int enchantmentCost,
		final CallbackInfoReturnable<List<EnchantmentInstance>> cir
	) {
		this.random.setSeed(this.enchantmentSeed.get() + slot);
		Optional<HolderSet.Named<Enchantment>> tag = access.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE);
		if (tag.isEmpty()) {
			cir.setReturnValue(List.of());
			return;
		}

		List<EnchantmentInstance> list = this.votingEnchanting$selectEnchantment(
			this.random, itemStack, enchantmentCost, tag.get().stream()
		);
		if (itemStack.is(Items.BOOK) && list.size() > 1) {
			list.remove(this.random.nextInt(list.size()));
		}

		cir.setReturnValue(list);
	}

	@Unique
	private List<EnchantmentInstance> votingEnchanting$selectEnchantment(
		final RandomSource random,
		final ItemStack itemStack,
		int enchantmentCost,
		final Stream<Holder<Enchantment>> source
	) {
		List<EnchantmentInstance> results = Lists.newArrayList();
		Enchantable enchantable = itemStack.get(DataComponents.ENCHANTABLE);
		if (enchantable == null) {
			return results;
		}

		enchantmentCost += 1 + random.nextInt(enchantable.value() / 4 + 1) + random.nextInt(enchantable.value() / 4 + 1);
		float randomSpan = (random.nextFloat() + random.nextFloat() - 1.0F) * 0.15F;
		enchantmentCost = Mth.clamp(Math.round(enchantmentCost + enchantmentCost * randomSpan), 1, Integer.MAX_VALUE);
		List<EnchantmentInstance> candidates = EnchantmentHelper.getAvailableEnchantmentResults(enchantmentCost, itemStack, source);
		if (!candidates.isEmpty()) {
			this.votingEnchanting$pickVoted(random, candidates).ifPresent(results::add);

			while (random.nextInt(50) <= enchantmentCost) {
				if (!results.isEmpty()) {
					EnchantmentHelper.filterCompatibleEnchantments(candidates, results.getLast());
				}

				if (candidates.isEmpty()) {
					break;
				}

				this.votingEnchanting$pickVoted(random, candidates).ifPresent(results::add);
				enchantmentCost /= 2;
			}
		}

		return results;
	}

	@Unique
	private Optional<EnchantmentInstance> votingEnchanting$pickVoted(
		final RandomSource random,
		final List<EnchantmentInstance> candidates
	) {
		Map<Holder<Enchantment>, EnchantmentInstance> candidatesByEnchantment = new HashMap<>();
		for (EnchantmentInstance candidate : candidates) {
			candidatesByEnchantment.put(candidate.enchantment(), candidate);
		}

		List<EnchantmentInstance> directedVotes = new ArrayList<>();
		for (Holder<Enchantment> vote : this.votingEnchanting$bookVotes) {
			EnchantmentInstance matching = candidatesByEnchantment.get(vote);
			if (matching != null) {
				directedVotes.add(matching);
			}
		}

		return VoteSelector.pick(random, candidates, EnchantmentInstance::weight, directedVotes);
	}
}
