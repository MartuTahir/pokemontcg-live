-- V4__add_evolves_from_to_cards.sql — capture the evolution chain at import.
--
-- Adds the nullable `evolves_from` column to the cards cache so the engine can
-- resolve evolution-chain rules (e.g. Evosoda, xy1-116: "Search your deck for a
-- card that evolves from 1 of your Pokémon"). The value mirrors the
-- pokemontcg.io `evolvesFrom` field; null for Basic Pokémon and non-Pokémon
-- cards. Length matches CardEntity.name (VARCHAR(200)) since it holds a name.

ALTER TABLE cards ADD COLUMN evolves_from VARCHAR(200);
