# Calculadora

Calculadora minimalista para el móvil. Funciona sin conexión y no pide permisos.

- **Android:** app nativa, en `app/`.
- **iPhone:** app web que se instala en la pantalla de inicio, en `docs/`.

- Muestra el resultado mientras escribes.
- Paréntesis, porcentajes (`200 + 10% = 220`) y decimales exactos (`0,1 + 0,2 = 0,3`).
- Historial encima de la cuenta: toca una línea para reutilizar su resultado.
- Tema claro u oscuro según el sistema.
- Recuerda la cuenta y el historial al cerrarla.

| Gesto | Qué hace |
| --- | --- |
| Mantener pulsado `AC` | Borra también el historial |
| Mantener pulsado borrar | Borra toda la cuenta |
| Mantener pulsada la cuenta | Android: copia el resultado. iPhone: selecciona el texto para copiarlo |

## Instalar en iPhone

1. Abre https://marcanike.github.io/Calculadora/ en Safari.
2. Pulsa Compartir y luego **Añadir a pantalla de inicio**.

Se publica con GitHub Pages desde la carpeta `docs/` de `main` (Settings → Pages). Al cambiar algo en
`docs/`, sube también la versión de `CACHE` en `docs/sw.js` para que los móviles reciban la actualización.

Pruebas: `node --test tests/*.mjs`

## Instalar en Android

Requiere Android 8 o posterior. Abre `calculadora.apk` en el móvil y acepta instalar apps de origen desconocido.

## Compilar para Android

En Ubuntu o Debian:

```sh
sudo apt install default-jdk-headless aapt zipalign apksigner dalvik-exchange libandroid-23-java
./build.sh
```

Ejecuta las pruebas y genera `build/calculadora.apk`. La primera vez crea `calculadora.keystore`, la clave
con la que se firma. Guárdala: sin ella no podrás actualizar la app sin desinstalarla antes.

`calculadora.py` es la versión original de consola.
