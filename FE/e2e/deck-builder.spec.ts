import { expect, test } from '@playwright/test';

import { authenticateFreshUser } from './support/auth';

/**
 * E2E del deck builder (#73) — última tarea de Fase 3. Valida la integración
 * FE↔BE de RF-04 contra el sistema completo levantado (FE + API + Postgres +
 * catálogo xy1).
 *
 * Mazo válido mínimo en clicks: la Energía Básica está exenta del límite de 4
 * copias, así que 56 Energía Básica + 4 de un Pokémon Básico = 60 cartas legales
 * (size 60, ≥1 Básico, ≤4 copias por nombre).
 */
test.describe('Deck builder (RF-04)', () => {
  test('happy: arma, valida en vivo y guarda un mazo legal de 60', async ({ page, request }) => {
    await authenticateFreshUser(page, request);
    const deckName = `Mazo E2E ${Date.now()}`;

    await page.goto('/decks');
    await page.getByTestId('new-deck').click();
    await expect(page).toHaveURL(/\/decks\/builder$/);

    await page.getByTestId('deck-name').fill(deckName);

    // 56 Energía Básica (sin tope de copias)…
    await page.getByTestId('card-search-type').selectOption('ENERGIA_BASICA');
    const addEnergy = page.locator('[data-testid^="add-"]').first();
    for (let i = 0; i < 56; i++) await addEnergy.click();

    // …+ 4 de un Pokémon Básico = 60 cartas legales.
    await page.getByTestId('card-search-type').selectOption('POKEMON_BASICO');
    const addBasic = page.locator('[data-testid^="add-"]').first();
    for (let i = 0; i < 4; i++) await addBasic.click();

    // Validación en vivo: contador en 60/60 y el mazo cumple RF-04.
    await expect(page.getByTestId('total-counter')).toContainText('60/60');
    await expect(page.getByTestId('valid-badge')).toBeVisible();

    const save = page.getByTestId('save');
    await expect(save).toBeEnabled();
    await save.click();
    await expect(page.getByTestId('saved')).toBeVisible();

    // El mazo guardado aparece en la lista de /decks.
    await page.goto('/decks');
    await expect(page.getByTestId('deck-row').filter({ hasText: deckName })).toBeVisible();
  });

  test('negativo: un mazo incompleto deshabilita Guardar y muestra la violación RF-04', async ({
    page,
    request,
  }) => {
    await authenticateFreshUser(page, request);

    await page.goto('/decks/builder');
    await page.getByTestId('deck-name').fill('Mazo inválido E2E');

    // Solo 3 cartas: rompe SIZE_60 (faltan 57 para llegar a 60).
    await page.getByTestId('card-search-type').selectOption('POKEMON_BASICO');
    const addBasic = page.locator('[data-testid^="add-"]').first();
    for (let i = 0; i < 3; i++) await addBasic.click();

    // Guardar queda bloqueado y la regla violada se muestra en el panel.
    await expect(page.getByTestId('save')).toBeDisabled();
    await expect(page.locator('[data-rule="SIZE_60"]')).toBeVisible();
  });
});
