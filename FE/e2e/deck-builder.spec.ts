import { expect, test } from '@playwright/test';

import { authenticateFreshUser } from './support/auth';

/**
 * E2E del deck builder (#73) — valida la integración FE↔BE de RF-04 contra el
 * sistema completo (FE + API + Postgres + catálogo xy1). Maneja el overlay
 * (FD-20) vía el deep-link /overworld/deck-builder, que el overlayResolver abre
 * sin depender del input del canvas de Phaser.
 *
 * Mazo válido mínimo en clicks: la Energía Básica está exenta del límite de 4
 * copias, así que 56 Energía Básica + 4 de un Pokémon Básico = 60 legales.
 */
test.describe('Deck builder (RF-04)', () => {
  test('happy: arma, valida en vivo y guarda un mazo legal de 60', async ({ page, request }) => {
    await authenticateFreshUser(page, request);
    const deckName = `Mazo E2E ${Date.now()}`;

    await page.goto('/overworld/deck-builder');
    await expect(page.getByTestId('deck-builder-panel')).toBeVisible();

    // Nombre del mazo (vive en la pestaña "Mi mazo").
    await page.getByRole('tab', { name: /Mi mazo/ }).click();
    await page.getByTestId('deck-name').fill(deckName);

    // Catálogo: 56 Energía Básica (sin tope de copias).
    await page.getByRole('tab', { name: 'Catálogo' }).click();
    await page.getByTestId('search').fill('Energía');
    const energyCell = page.getByTestId('card-cell').first();
    await expect(energyCell).toBeVisible();
    for (let i = 0; i < 56; i++) await energyCell.click();

    // …+ 4 de un Pokémon Básico (Bulbasaur, xy1-1) = 60.
    await page.getByTestId('search').fill('Bulbasaur');
    const basicCell = page.getByTestId('card-cell').first();
    await expect(basicCell).toBeVisible();
    for (let i = 0; i < 4; i++) await basicCell.click();

    // Validación en vivo: contador en 60/60 y Guardar habilitado.
    await page.getByRole('tab', { name: /Mi mazo/ }).click();
    await expect(page.getByTestId('counter')).toContainText('60 / 60');

    const save = page.getByTestId('save');
    await expect(save).toBeEnabled();
    await save.click();
    await expect(page.getByTestId('saved')).toBeVisible();
  });

  test('negativo: un mazo incompleto deshabilita Guardar y muestra la violación RF-04', async ({
    page,
    request,
  }) => {
    await authenticateFreshUser(page, request);

    await page.goto('/overworld/deck-builder');
    await expect(page.getByTestId('deck-builder-panel')).toBeVisible();

    await page.getByRole('tab', { name: /Mi mazo/ }).click();
    await page.getByTestId('deck-name').fill('Mazo inválido E2E');

    // Solo 3 cartas: rompe SIZE_60.
    await page.getByRole('tab', { name: 'Catálogo' }).click();
    await page.getByTestId('search').fill('Bulbasaur');
    const basicCell = page.getByTestId('card-cell').first();
    await expect(basicCell).toBeVisible();
    for (let i = 0; i < 3; i++) await basicCell.click();

    // Guardar bloqueado y violación visible.
    await page.getByRole('tab', { name: /Mi mazo/ }).click();
    await expect(page.getByTestId('save')).toBeDisabled();
    await expect(page.locator('[data-rule="SIZE_60"]')).toBeVisible();
  });
});
