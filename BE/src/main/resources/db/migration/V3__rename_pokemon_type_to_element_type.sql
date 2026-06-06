-- V3__rename_pokemon_type_to_element_type.sql — align the cards schema with the
-- domain model.
--
-- The column previously named `pokemon_type` now holds the canonical
-- `ElementType` (CardEntity.elementType): a Pokémon's type OR the element a
-- basic Energy card provides. The old name was misleading for Energy cards, so
-- the column is renamed to match the entity field. Values are unchanged (enum
-- names like 'FIRE'); Hibernate `ddl-auto: validate` requires the column name
-- to match the @Column(name = "element_type") mapping.

ALTER TABLE cards RENAME COLUMN pokemon_type TO element_type;
