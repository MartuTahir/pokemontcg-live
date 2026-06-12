import { APIRequestContext, Page } from '@playwright/test';

const API_BASE_URL = 'http://localhost:8080';
/** Web-storage key the FE reads the JWT from (TokenStorageService). */
const TOKEN_KEY = 'pkm_auth_token';

/**
 * Authenticates the page session WITHOUT driving the login form: registers a
 * fresh, unique user against the real backend (#139) and injects the issued JWT
 * into localStorage before any app code runs, so `AuthService` hydrates an
 * authenticated session from storage and `authGuard` lets the builder routes
 * through.
 *
 * The login screen itself is covered by #141/#142; for the deck-builder flow it
 * is just a precondition, so we skip the UI and keep these specs focused and
 * fast. A unique username per call keeps tests isolated from each other.
 */
export async function authenticateFreshUser(
  page: Page,
  request: APIRequestContext,
): Promise<{ username: string; token: string }> {
  const username = `e2e_${Date.now()}_${Math.floor(Math.random() * 1_000_000)}`;
  const password = 'e2e-password-123';

  const response = await request.post(`${API_BASE_URL}/api/v1/auth/register`, {
    data: { username, password },
  });
  if (!response.ok()) {
    throw new Error(`register failed (${response.status()}): ${await response.text()}`);
  }
  const { token } = (await response.json()) as { token: string };

  await page.addInitScript(
    ({ key, value }) => window.localStorage.setItem(key, value),
    { key: TOKEN_KEY, value: token },
  );

  return { username, token };
}
