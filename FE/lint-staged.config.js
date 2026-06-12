// Excluye src/app/core/api/generated/** del lint-staged: es código
// auto-generado por openapi-generator-cli (ver `npm run gen:api`) y ya está
// ignorado en eslint.config.js. Si dejamos que ESLint cargue cada archivo
// para descubrir que está ignorado, el cold start del parser de TS hace que
// el pre-commit tarde minutos en Windows.
const GENERATED = 'src/app/core/api/generated/';

module.exports = {
  '*.{ts,html}': (files) => {
    const filtered = files.filter((f) => !f.replace(/\\/g, '/').includes(GENERATED));
    if (filtered.length === 0) return [];
    return [`eslint --fix ${filtered.map((f) => `"${f}"`).join(' ')}`];
  },
};
