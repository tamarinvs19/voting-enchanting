package com.github.tamarinvs19.votingenchanting;

import java.util.List;
import java.util.Optional;
import java.util.function.ToIntFunction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedRandom;

public final class VoteSelector {
	public static final int TOTAL_VOTES = 100;

	private VoteSelector() {
	}

	/**
	 * Picks one candidate using 100 equally likely votes.
	 * Each directed vote fills one vote slot; every remaining slot is random and weighted like vanilla.
	 * If directedVotes is empty this consumes random numbers exactly like vanilla WeightedRandom.getRandomItem.
	 */
	public static <T> Optional<T> pick(
		final RandomSource random,
		final List<T> candidates,
		final ToIntFunction<T> weight,
		final List<T> directedVotes
	) {
		int directedCount = Math.min(directedVotes.size(), TOTAL_VOTES);
		if (directedCount > 0 && random.nextInt(TOTAL_VOTES) < directedCount) {
			return Optional.of(directedVotes.get(random.nextInt(directedCount)));
		}

		return WeightedRandom.getRandomItem(random, candidates, weight);
	}
}
