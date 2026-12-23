# CalcFlotante (Android)

Calculadora flotante compacta reescrita en **Kotlin + Jetpack Compose** con diseño oscuro en tonos ámbar, burbuja arrastrable y soporte de unidades `U`, `K`, `M`, `G` y `T`.

## Funcionalidades principales

- **Calculadora de Tropas flotante**: ventana arrastrable dentro de la app con barra de arrastre superior, botón de expandir/contraer ancho, minimizar a burbuja y cerrar.
- **Burbuja arrastrable**: botón circular flotante de `56.dp` que se puede mover libremente y tocar para reabrir la calculadora.
- **Soporte de unidades (`U`, `K`, `M`, `G`, `T`)**: selectores desplegables en `Tropas` y `Extra`, y formateo compacto automático del resultado con truncado a 2 decimales (`(Tropas * (1 + Delantero%/100)) / (1 + Defensa%/100) + Extra`).
- **Acciones rápidas**: copiar resultado al portapapeles, limpiar campos, presets `Probar 569M` y `Probar 5G`, centrar posiciones y control de opacidad (`65%–100%`).
- **Historial persistente**: almacenamiento local con DataStore Preferences para los últimos 12 cálculos, posiciones y opacidad.

## Notas de plataforma

La calculadora funciona como una capa flotante dentro de la aplicación sin requerir el permiso sensible `SYSTEM_ALERT_WINDOW`.
