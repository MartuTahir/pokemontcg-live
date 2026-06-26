import { Browser, expect, test } from '@playwright/test';

import { authenticateFreshUser } from './support/auth';
import { createDeckViaApi } from './support/match';

const API_BASE_URL = 'http://localhost:8080';

/**
 * E2E del matchmaking — el flujo lobby/waiting standalone se reemplazó por
 * el overlay del overworld (FD-21, #229). P1 entra al `/overworld/matchmaking`,
 * crea desde la pestaña CREATE y termina en la sala de espera; P2 entra al
 * mismo overlay y se une desde BROWSE; P1 detecta el cambio a SETUP y
 * navega a `/match/{id}`. Dos sesiones de navegador independientes.
 *
 * Los mazos se crean por API en lugar de via la UI del deck-builder
 * (cubierto por #73): el alcance acá es el matchmaking, no la construcción.
 */
test.describe('Matchmaking (FD-21)', () => {
  test('happy: P1 crea desde overworld, P2 se une, P1 navega al tablero', async ({ browser, request }) => {
    const p1 = await openSessionWithDeck(browser, request, 'P1 deck');
    const p2 = await openSessionWithDeck(browser, request, 'P2 deck');

    try {
      // P1 abre matchmaking en el overworld y crea desde la tab CREATE.
      await p1.page.goto('/overworld/matchmaking');
      await p1.page.getByTestId('gba-tab-create').click();
      await p1.page.getByTestId(`create-row-${p1.deckId}`).click();
      await p1.page.getByTestId('create-confirm').getByRole('button').click();

      // P1 termina en la sub-vista WAITING dentro del mismo overlay.
      await expect(p1.page.getByTestId('waiting-heartbeat')).toBeVisible();

      // P2 entra al overlay y ve la mesa abierta por P1. Filtramos el row por
      // el username del creador en vez de adivinar el `data-testid`: el formato
      // del testid es matchId-based y la BD del stack E2E acumula matches entre
      // corridas, así que el `.first()` podía caer en un row de otro usuario.
      await p2.page.goto('/overworld/matchmaking');
      const matchRow = p2.page
        .locator('li.browse-view__row')
        .filter({ hasText: p1.username });
      await expect(matchRow).toBeVisible();

      // P2 elige unirse y confirma el mazo.
      await matchRow.locator('[data-testid^="browse-join-"]').click();
      await p2.page.getByTestId(`create-row-${p2.deckId}`).click();
      await p2.page.getByTestId('create-confirm').getByRole('button').click();

      // P1, mientras tanto, debe navegar al tablero cuando el polling detecta
      // que la mesa dejó de estar WAITING (con el setup interactivo de #349
      // queda en SETUP a la espera del coin flip; la nav igual se dispara al
      // salir de WAITING).
      await expect(p1.page).toHaveURL(/\/match\/\d+$/, { timeout: 15_000 });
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
