# Diagrama de interacción: filtrar gastos

## Introducción

Hemos elegido la historia [HU-06: Filtrar gastos](historias-usuario.md) porque pasa por todas las capas de la aplicación: la vista, el controlador, el modelo y el repositorio. El diagrama muestra qué ocurre cuando el usuario marca una categoría en el panel de filtros.

## Diagrama

```mermaid
sequenceDiagram
    actor U as Usuario
    participant P as PanelFiltrosController
    participant F as FiltroGastos
    participant V as VentanaPrincipalController
    participant C as ControladorGastos
    participant R as GastoRepository
    participant G as PanelGraficosController
    participant K as PanelCalendarioController

    U->>P: marca una categoría
    P->>P: actualizarFiltro()
    P->>F: new FiltroGastos(meses, desde, hasta, categorias)
    P-->>V: aviso de cambio en filtroProperty()
    V->>V: actualizarVistas()

    V->>C: getGastos(filtro)
    C->>R: getGastos()
    R-->>C: todos los gastos
    loop para cada gasto
        C->>F: cumple(gasto)
        F-->>C: true / false
    end
    C-->>V: gastos filtrados
    V->>V: actualiza la tabla

    V->>C: getTotalPorCategoria(filtro)
    C-->>V: total de cada categoría
    V->>G: mostrar(totales)
    V->>K: mostrar(gastos)
    V-->>U: tabla, gráficos y calendario filtrados
```

*Figura 1: Diagrama de secuencia de la HU-06*

## Explicación

1. **El usuario marca una categoría.** El panel junta todo lo que hay elegido (meses, fechas y categorías) y crea un `FiltroGastos` nuevo. Si «Desde» es posterior a «Hasta», avisa y se queda con el último filtro válido.
2. **El panel no sabe quién usa el filtro.** Solo cambia su propiedad `filtroProperty()`, y la ventana principal, que la está escuchando, se entera.
3. **La ventana pide los gastos al controlador.** El controlador los lee del repositorio y se queda con los que cumplen el filtro. Quien decide si un gasto lo cumple es `FiltroGastos`, porque es quien tiene las condiciones.
4. **Se actualizan las tres vistas.** `getTotalPorCategoria()` repite por dentro los mismos pasos que `getGastos()` y después suma por categoría. No lo hemos dibujado otra vez para no repetir el bucle.

En el diagrama `GastoRepository` es la interfaz. Con la configuración normal responde `GastoRepositorySQLiteImpl`, y en las pruebas sin base de datos, `GastoRepositoryMemoriaImpl`.
