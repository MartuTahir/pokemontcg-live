/**
 * `sockjs-client` (used by the WebSocket transport, #220) references Node's
 * `global`, which does not exist in the browser. Alias it to `window` before
 * any module that imports sockjs-client is evaluated. Loaded as a polyfill
 * (see angular.json) so it runs before the app/spec bundles.
 */
(window as unknown as { global: Window }).global = window;
