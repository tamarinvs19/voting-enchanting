package com.github.tamarinvs19.votingenchanting;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VotingEnchantingMod implements ModInitializer {
	public static final String MOD_ID = "voting_enchanting";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		LOGGER.info("Voting Enchanting loaded: chiseled bookshelf books now vote for enchanting table results.");
	}
}
