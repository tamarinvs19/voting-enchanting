# Voting Enchanting

A Fabric mod for Minecraft 26.3 that changes how the enchanting table chooses enchantments.

## What it does

- **Chiseled bookshelves power the enchanting table.** `EnchantingTableBlock.isValidBookShelf` also accepts chiseled bookshelves, so they behave like regular bookshelves for enchanting power, the 15-bookshelf limit, and table particles.
- **Every stored book casts one vote.** Each of the first 15 valid power-provider shelves in vanilla's `BOOKSHELF_OFFSETS` order is checked. For every chiseled bookshelf among them, each of its 6 slots can cast one vote, so at most **90** directed votes are possible (1 × 6 × 15).
  - An enchanted book votes for one random enchantment stored on that book.
  - A book with no stored enchantments (for example a plain book) casts a random vote instead.
  - If the chosen enchantment is not available for the current item/offer, that vote also becomes a random vote.
- **There are always 100 votes total.** Up to 90 can be directed by books; the remaining votes are random and weighted exactly like vanilla Minecraft enchantment selection (enchantment weights among the available results for the item, offer slot, enchanting cost, and bookshelf count).
- **Vanilla behavior is preserved otherwise.** Enchanting offer costs, enchantability, level requirements, lapis costs, availability by item and `#minecraft:in_enchanting_table`, mutually exclusive enchantments, and extra enchantment rolls all follow vanilla rules. The vote applies to the primary pick and to each extra compatible pick, and the enchanting table clues and final applied enchantments use the same deterministic seeded calculation.

The random portion of the votes uses the same weighted distribution as vanilla. With no books in chiseled bookshelves the result distribution is identical to vanilla.

## Build

Requires Java 25 and Fabric Loader 0.19.5+.

```sh
./gradlew build
```

The mod jar is placed in `build/libs/voting-enchanting-1.0.0-downgrade-fabric-loader-0.19.5.jar`. It only requires Fabric Loader (no Fabric API dependency).

## Test

```sh
./gradlew test
```

## Publishing

The `publish` GitHub Actions workflow builds the mod and publishes it to GitHub Packages when a `v*` tag is pushed or when it is started manually from the Actions tab.

Local publishing is also supported when `GITHUB_REPOSITORY`, `GITHUB_ACTOR`, and a token with `write:packages` are set:

```sh
GITHUB_REPOSITORY=owner/repo GITHUB_ACTOR=owner GITHUB_TOKEN=... ./gradlew publish
```

The Maven coordinates are `com.github.tamarinvs19.votingenchanting:voting-enchanting:1.0.0-downgrade-fabric-loader-0.19.5`.

