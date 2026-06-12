/**
 * Intentionally does NOT tear the backend stack down. Leaving it up keeps local
 * re-runs fast and avoids killing a stack the developer started themselves. Stop
 * it explicitly with `npm run e2e:stack:down` when you are done.
 */
export default async function globalTeardown(): Promise<void> {
  console.log(
    '[e2e] Suite terminada. El stack sigue arriba — `npm run e2e:stack:down` para bajarlo.',
  );
}
