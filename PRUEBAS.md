# Pruebas de Andén

Abrí la carpeta raíz en Android Studio con JDK 17 y SDK 34. Ejecutá la app
en un dispositivo y corré `adb reverse tcp:8765 tcp:8765`.
Iniciá cada escenario con `python simulador.py a` (o `b`, `invalida`, `vacia`).
Detené el simulador anterior con Ctrl+C antes de cambiar de escenario.

Estos pasos son un guion de pruebas: los resultados son esperados, no observados en el dispositivo.

1. **Filtro:** cargá A, abrí la ficha G1-02, activá el filtro y rotá el dispositivo.
   La ficha sigue abierta y la lista muestra solo GO2-07 (29 %), con contador 1.
   Detené el servidor y desactivá el filtro: contador 3 y lista completa sin red.
2. **Ficha:** desde A con G1-02 abierto, cargá B y actualizá: Ascensor, 22 %.
   Volvé a A, seleccioná GO2-07 y cargá B: la ficha se cierra.
3. **Revisión:** marcá G1-02 como revisada desde A. Abrí otra ficha y reabrí G1-02;
   actualizá a B, detené el simulador, forzá la detención de la app y reabrila.
   Al seleccionar G1-02, debe seguir figurando «Revisada».
4. **Integridad:** con B guardada, actualizá contra `invalida`.
   Debe aparecer «Ronda rechazada» con AMR-03 y 145; la lista queda igual.
   Forzá la detención y reabrí sin red: sigue B. Cambiá a `vacia` y actualizá:
   contador 0 y sin ficha. Volvé a abrir sin red: sigue vacía.

## Nota de entrega (borrador)

Completá las dos líneas de pruebas con resultados que observes en el dispositivo:

> El ViewModel guarda el ID seleccionado y deriva la ficha de la ronda actual.
> Antes conservaba un Robot completo y la ficha podía quedar desactualizada.
> Prueba 1: [entrada, acción y resultado observado].
> Prueba 2: [entrada, acción y resultado observado].
