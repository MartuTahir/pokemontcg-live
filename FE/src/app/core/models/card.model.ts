/**
 * Public FE contract for cards.
 *
 * Re-exports the OpenAPI-generated types under semantic aliases so the rest
 * of the app does not depend on `core/api/generated/*` directly. Regenerate
 * with `npm run gen:api` whenever the BE swagger changes.
 *
 * Pending follow-up (after BE #15 importer lands): add `attacks` plus
 * structured `Weakness` / `Resistance` types — today the BE exposes flat
 * `weaknessType` / `resistanceType` strings and intentionally omits attacks.
 */
import { CardResponseDto, PageResponse } from '../api/generated';

export type Card = CardResponseDto;

export type CardType = CardResponseDto.TypeEnum;
export const CardType = CardResponseDto.TypeEnum;

export type PagedResponse<T> = Omit<PageResponse, 'content'> & {
  content: T[];
};
