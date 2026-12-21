# Calculadora

Calculadora minimalista para Android. Es una app nativa: sin HTML, sin permisos y sin conexión.

- Muestra el resultado mientras escribes.
- Paréntesis, porcentajes (`200 + 10% = 220`) y decimales exactos (`0,1 + 0,2 = 0,3`).
- Historial encima de la cuenta: toca una línea para reutilizar su resultado.
- Tema claro u oscuro según el sistema.
- Recuerda la cuenta y el historial al cerrarla.

| Gesto | Qué hace |
| --- | --- |
| Mantener pulsado `AC` | Borra también el historial |
| Mantener pulsado borrar | Borra toda la cuenta |
| Mantener pulsada la cuenta | Copia el resultado |

## Instalar

Requiere Android 8 o posterior. Abre `calculadora.apk` en el móvil y acepta instalar apps de origen desconocido.

## Compilar

En Ubuntu o Debian:

```sh
sudo apt install default-jdk-headless aapt zipalign apksigner dalvik-exchange libandroid-23-java
./build.sh
```

Ejecuta las pruebas y genera `build/calculadora.apk`. La primera vez crea `calculadora.keystore`, la clave
con la que se firma. Guárdala: sin ella no podrás actualizar la app sin desinstalarla antes.

`calculadora.py` es la versión original de consola.
