// Deploy-only override. Replace REPLACE_ME with the Render Web Service URL of
// the backend before deploying the Angular Static Site.
// REST + WebSockets share this base; `web-socket.service.ts:38` concatenates
// `/ws` on top, and SockJS upgrades to wss:// when the origin is HTTPS.
export const environment = {
  production: true,
  apiBaseUrl: 'https://pokemontcg-live.onrender.com',
};
