/**
 * Public FE contract for cards.
 *
 * Re-exports the OpenAPI-generated types under semantic aliases so the rest
 * of the app does not depend on `core/api/generated/*` directly. Regenerate
 * with `npm run gen:api` whenever the BE swagger changes.
 *
 * `weaknessType` / `resistanceType` stay as plain strings: in XY1 they
 * encode only the energy type (the multiplier ×2 / −20 is fixed by the
 * rules), so a structured model would not add information.
 */
import { AttackResponseDto, CardResponseDto, PageResponse } from '../api/generated';

export type Card = CardResponseDto;
export type Attack = AttackResponseDto;

export type CardType = CardResponseDto.TypeEnum;
export const CardType = CardResponseDto.TypeEnum;

export type PagedResponse<T> = Omit<PageResponse, 'content'> & {
  content: T[];
};
