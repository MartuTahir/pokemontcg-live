import { Browser, expect, test } from '@playwright/test';

import { authenticateFreshUser } from './support/auth';
import { createDeckViaApi } from './support/match';

const API_BASE_URL = 'http://localhost:8080';

/**
 * E2E del matchmaking (#129) — última tarea de Fase 4. Valida la integración
 * FE↔BE del flujo lobby→waiting con dos sesiones de navegador independientes
 * (`BrowserContext` separados — cookies y localStorage aislados, mismo browser
 * para que cada test sea liviano).
 *
 * Los mazos se crean por API en lugar de via la UI del deck-builder (cubierto
 * por #73): el alcance acá es el matchmaking, no la construcción.
 */
test.describe('Matchmaking (Fase 4)', () => {
  test('happy: P1 crea, P2 ve y se une, P1 detecta SETUP', async ({ browser, request }) => {
    const p1 = await openSessionWithDeck(browser, request, 'P1 deck');
    const p2 = await openSessionWithDeck(browser, request, 'P2 deck');

    try {
      // P1 crea la partida desde /lobby.
      await p1.page.goto('/lobby');
      await p1.page.getByTestId('create-match').click();
      await p1.page.getByTestId(`pick-deck-${p1.deckId}`).click();

      // P1 termina en /waiting esperando rival.
      await expect(p1.page).toHaveURL(/\/match\/\d+\/waiting$/);
      await expect(p1.page.getByTestId('waiting-indicator')).toBeVisible();

      // P2 entra a /lobby y ve la partida abierta por P1.
      await p2.page.goto('/lobby');
      const matchRow = p2.page.getByTestId('match-row').first();
      await expect(matchRow).toBeVisible();
      await expect(matchRow).toContainText(p1.username);

      // P2 se une con su mazo.
      await matchRow.getByRole('button', { name: 'Unirse' }).click();
      await p2.page.getByTestId(`pick-deck-${p2.deckId}`).click();

      // P1, mientras tanto, debe notar que la partida pasó a SETUP (el
      // waiting-indicator desaparece cuando el polling agarra el nuevo status).
      await expect(p1.page.getByTestId('waiting-indicator')).not.toBeVisible({ timeout: 15_000 });
    } finally {
      await p1.context.close();
      await p2.context.close();
    }
  });

  test('surrender: P2 se rinde y el endReason queda como SURRENDER', async ({ browser, request }) => {
    const p1 = await openSessionWithDeck(browser, request, 'P1 surrender deck');
    const p2 = await openSessionWithDeck(browser, request, 'P2 surrender deck');

    try {
      // Setup vía API para enfocar el test en el surrender path.
      const matchId = await createMatchViaApi(request, p1.token, p1.deckId);
      await joinMatchViaApi(request, p2.token, matchId, p2.deckId);

      // P2 se rinde. El BE marca FINISHED con endReason=SURRENDER y P1 como winner.
      const surrenderRes = await request.post(
        `${API_BASE_URL}/api/v1/matches/${matchId}/surrender`,
        { headers: { Authorization: `Bearer ${p2.token}` } },
      );
      expect(surrenderRes.ok()).toBeTruthy();
      const surrenderBody = (await surrenderRes.json()) as {
        state: string;
        endReason: string;
      };
      expect(surrenderBody.state).toBe('FINISHED');
      expect(surrenderBody.endReason).toBe('SURRENDER');
    } finally {
      await p1.context.close();
      await p2.context.close();
    }
  });
});

// ---- helpers ---------------------------------------------------------------

interface Session {
  context: Awaited<ReturnType<Browser['newContext']>>;
  page: Awaited<ReturnType<Awaited<ReturnType<Browser['newContext']>>['newPage']>>;
  username: string;
  token: string;
  deckId: number;
}

async function openSessionWithDeck(
  browser: Browser,
  request: Parameters<typeof authenticateFreshUser>[1],
  deckName: string,
): Promise<Session> {
  const context = await browser.newContext();
  const page = await context.newPage();
  const { username, token } = await authenticateFreshUser(page, request);
  const deckId = await createDeckViaApi(request, token, deckName);
  return { context, page, username, token, deckId };
}

async function createMatchViaApi(
  request: Parameters<typeof authenticateFreshUser>[1],
  token: string,
  deckId: number,
): Promise<number> {
  const res = await request.post(`${API_BASE_URL}/api/v1/matches`, {
    headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
    data: { deckId },
  });
  if (!res.ok()) {
    throw new Error(`create match failed (${res.status()}): ${await res.text()}`);
  }
  const body = (await res.json()) as { matchId: number };
  return body.matchId;
}

async function joinMatchViaApi(
  request: Parameters<typeof authenticateFreshUser>[1],
  token: string,
  matchId: number,
  deckId: number,
): Promise<void> {
  const res = await request.post(`${API_BASE_URL}/api/v1/matches/${matchId}/join`, {
    headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
    data: { deckId },
  });
  if (!res.ok()) {
    throw new Error(`join match failed (${res.status()}): ${await res.text()}`);
  }
}
