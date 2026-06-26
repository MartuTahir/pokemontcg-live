-- V6__add_image_url_es_to_cards.sql — Spanish image URL from TCGDex (#360).
--
-- Stores the pre-computed TCGDex CDN URL for the Spanish card image so the
-- frontend receives it directly without client-side URL construction.
-- Nullable: cards without a cardNumber (edge cases) will have NULL here and
-- the frontend falls back to imageUrl (pokemontcg.io, English).

ALTER TABLE cards ADD COLUMN image_url_es VARCHAR(500);
