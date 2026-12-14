package com.github.tamarinvs19.votingenchanting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class VoteSelectorTest {
	private record Candidate(String name, int weight) {
	}

	@Test
	void noDirectedVotesMatchesVanillaWeightedRandom() {
		List<Candidate> candidates = List.of(new Candidate("A", 10), new Candidate("B", 5), new Candidate("C", 1));
		for (long seed = 0; seed < 200; seed++) {
			RandomSource votedRandom = RandomSource.create(seed);
			RandomSource vanillaRandom = RandomSource.create(seed);
			Optional<Candidate> voted = VoteSelector.pick(votedRandom, candidates, Candidate::weight, List.of());
			Optional<Candidate> vanilla = net.minecraft.util.random.WeightedRandom.getRandomItem(vanillaRandom, candidates, Candidate::weight);
			assertEquals(vanilla, voted, "seed " + seed);
		}
	}

	@Test
	void ninetyDirectedVotesLeaveAtLeastTenPercentRandom() {
		List<Candidate> candidates = List.of(new Candidate("A", 1), new Candidate("B", 1));
		List<Candidate> directedVotes = new ArrayList<>();
		for (int i = 0; i < 90; i++) {
			directedVotes.add(candidates.get(0));
		}

		int trials = 20_000;
		int aWins = 0;
		RandomSource seeds = RandomSource.create(1001L);
		for (int i = 0; i < trials; i++) {
			Optional<Candidate> picked = VoteSelector.pick(RandomSource.create(seeds.nextLong()), candidates, Candidate::weight, directedVotes);
			assertTrue(picked.isPresent());
			if (picked.get().equals(candidates.get(0))) {
				aWins++;
			}
		}

		// A wins 90% from directed votes plus half of the remaining 10% random votes: expected 95%.
		double rate = aWins / (double)trials;
		assertTrue(rate > 0.93 && rate < 0.97, "A win rate was " + rate);
	}

	@Test
	void directedVoteProbabilityIsOnePercentEach() {
		List<Candidate> candidates = List.of(new Candidate("A", 1), new Candidate("B", 1), new Candidate("C", 1));
		List<Candidate> directedVotes = List.of(candidates.get(0));
		int trials = 20_000;
		int aWins = 0;
		RandomSource seeds = RandomSource.create(1002L);
		for (int i = 0; i < trials; i++) {
			if (VoteSelector.pick(RandomSource.create(seeds.nextLong()), candidates, Candidate::weight, directedVotes).orElseThrow() == candidates.get(0)) {
				aWins++;
			}
		}

		// A gets 1% from its directed vote and 99% / 3 = 33% from random votes: expected ~34%.
		double rate = aWins / (double)trials;
		assertTrue(rate > 0.32 && rate < 0.36, "A win rate was " + rate);
	}

	@Test
	void weightedRandomFallbackMatchesVanillaWeights() {
		List<Candidate> candidates = List.of(new Candidate("A", 3), new Candidate("B", 1));
		List<Candidate> directedVotes = new ArrayList<>();
		for (int i = 0; i < 50; i++) {
			directedVotes.add(new Candidate("NotOnBallot", 1));
		}

		int trials = 20_000;
		int aWins = 0;
		RandomSource seeds = RandomSource.create(1003L);
		for (int i = 0; i < trials; i++) {
			// Simulates callers turning vote targets that are not valid candidates into random votes.
			if (VoteSelector.pick(RandomSource.create(seeds.nextLong()), candidates, Candidate::weight, List.of()).orElseThrow() == candidates.get(0)) {
				aWins++;
			}
		}

		double rate = aWins / (double)trials;
		assertTrue(rate > 0.73 && rate < 0.77, "A win rate was " + rate);
	}
}
