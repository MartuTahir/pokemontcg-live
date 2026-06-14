import { APIRequestContext } from '@playwright/test';

const API_BASE_URL = 'http://localhost:8080';

/**
 * Persists an RF-04-legal deck for the authenticated owner via the API,
 * skipping the deck-builder UI (covered by #73). The deck is built from the
 * first 20 distinct Basic Pokémon of the catalog (3 copies each = 60 cards),
 * which keeps the matchmaking specs focused on the lobby/waiting flow.
 */
export async function createDeckViaApi(
  request: APIRequestContext,
  token: string,
  name: string,
): Promise<number> {
  // Use the same xy1 catalog the global setup imported.
  const cardsRes = await request.get(
    `${API_BASE_URL}/api/v1/cards?type=POKEMON_BASICO&page=1&size=30`,
    { headers: { Authorization: `Bearer ${token}` } },
  );
  if (!cardsRes.ok()) {
    throw new Error(`list cards failed (${cardsRes.status()}): ${await cardsRes.text()}`);
  }
  const cardsBody = (await cardsRes.json()) as { content: { id: string }[] };
  const lines = cardsBody.content.slice(0, 20).map((card) => ({
    cardId: card.id,
    quantity: 3,
  }));

  const deckRes = await request.post(`${API_BASE_URL}/api/v1/decks`, {
    headers: {
      Authorization: `Bearer ${token}`,
      'Content-Type': 'application/json',
    },
    data: { name, lines },
  });
  if (!deckRes.ok()) {
    throw new Error(`create deck failed (${deckRes.status()}): ${await deckRes.text()}`);
  }
  const deck = (await deckRes.json()) as { id: number };
  return deck.id;
}
