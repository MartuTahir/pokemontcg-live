# Audio del overworld

El menú de Ajustes (la ruedita) tiene un toggle de **Sonido** que reproduce la
música de fondo del overworld en loop.

Para que suene, dejá el archivo acá con este nombre exacto:

```
FE/public/assets/audio/overworld-theme.mp3
```

- **Formato:** `.mp3` (compatible con todos los navegadores). `.ogg` también
  sirve, pero entonces hay que cambiar la constante `THEME_SRC` en
  `FE/src/app/core/services/sound.service.ts`.
- **Recomendado:** loop limpio, ~1–2 min, volumen normalizado. El servicio lo
  reproduce al 40% de volumen y en `loop`.
- Mientras el archivo no exista, el toggle funciona igual (guarda la
  preferencia); simplemente no se oye nada (el 404 se ignora).

> El audio sólo arranca tras un gesto del usuario (tocar el toggle), así que
> nunca dispara el bloqueo de autoplay del navegador.
