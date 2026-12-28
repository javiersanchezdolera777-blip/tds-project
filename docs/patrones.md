# Patrones de diseño

## Índice

- [Introducción](#introducción)
- [1. Singleton](#1-singleton)
- [2. Repositorio](#2-repositorio)
- [3. Observador](#3-observador)
- [4. Estrategia](#4-estrategia)
- [5. Adaptador y Método Factoría](#5-adaptador-y-método-factoría)
- [6. Patrones GRASP](#6-patrones-grasp)
- [Bibliografía](#bibliografía)

## Introducción

En este documento explicamos los patrones que usa la aplicación, dónde está cada uno y qué problema resuelve.

| Patrón                      | Dónde                                                        | Para qué                                             |
| --------------------------- | ------------------------------------------------------------ | ---------------------------------------------------- |
| Singleton                   | `Configuracion`                                              | Tener una única instancia de los objetos compartidos |
| Repositorio                 | `GastoRepository`, `CategoriaRepository`, `CuentaRepository` | Separar el negocio de la base de datos               |
| Observador                  | `PanelFiltrosController.filtroProperty()`                    | Actualizar las vistas cuando cambia el filtro        |
| Estrategia                  | Alertas                                                      | Pendiente                                            |
| Adaptador y Método Factoría | Importador de gastos                                         | Pendiente                                            |

## 1. Singleton

**Problema.** Los controladores de las ventanas los crea JavaFX al cargar los FXML, así que no les podemos pasar nosotros los objetos que necesitan. Además, todas las vistas y la CLI tienen que compartir los mismos controladores de negocio (`ControladorGastos` y `ControladorCuentas`).

**Solución.** `Configuracion` guarda una única instancia, y cualquier vista llega a ella con un método estático:

```java
private final ControladorGastos controlador =
        Configuracion.getInstancia().getControladorGastos();
```

Tiene una diferencia con el Singleton clásico: la instancia no se crea sola la primera vez que se pide, sino que la pone `App` al arrancar. Lo hacemos así porque hay dos configuraciones y solo `App` sabe cuál toca:

| Clase | Repositorios | Uso |
|---|---|---|
| `ConfiguracionSQLiteImpl` | SQLite | La aplicación normal |
| `ConfiguracionMemoriaImpl` | En memoria | Probar sin base de datos |

El método que cambia la instancia, `setInstancia()`, solo se ve dentro de su paquete, para que las vistas no puedan tocarla.

## 2. Repositorio

**Problema.** El controlador necesita guardar y leer gastos, pero no queremos que dependa de SQL ni de JDBC.

**Solución.** Las interfaces `GastoRepository`, `CategoriaRepository` y `CuentaRepository` dicen qué se puede hacer, y cada implementación decide cómo:

| Interfaz | SQLite | Memoria |
|---|---|---|
| `GastoRepository` | `GastoRepositorySQLiteImpl` | `GastoRepositoryMemoriaImpl` |
| `CategoriaRepository` | `CategoriaRepositorySQLiteImpl` | `CategoriaRepositoryMemoriaImpl` |
| `CuentaRepository` | `CuentaRepositorySQLiteImpl` | `CuentaRepositoryMemoriaImpl` |

Los controladores reciben los repositorios por constructor y solo conocen las interfaces:

```java
public ControladorGastos(GastoRepository gastoRepository, CategoriaRepository categoriaRepository)
public ControladorCuentas(CuentaRepository cuentaRepository)
```

Gracias a esto, los tests del controlador usan los repositorios en memoria y no necesitan una base de datos.

## 3. Observador

**Problema.** Cuando cambia el filtro hay que actualizar la tabla, los gráficos y el calendario, pero el panel de filtros no debería conocerlos.

**Solución.** El panel publica el filtro en una propiedad de JavaFX, que ya trae el patrón hecho: el panel es el sujeto y quien la escucha, el observador.

```java
panelFiltrosController.filtroProperty().addListener((obs, antes, ahora) -> actualizarVistas());
```

Así, para añadir una vista nueva no hay que tocar el panel. El recorrido completo está en el [diagrama de interacción](diagrama-interaccion.md).

## 4. Estrategia

Pendiente: se usará en las alertas, para calcular el gasto semanal o mensual.

## 5. Adaptador y Método Factoría

Pendiente: se usarán en el importador, para admitir distintos formatos de fichero.

## 6. Patrones GRASP

| Patrón | Dónde | Por qué |
|---|---|---|
| Experto en información | `FiltroGastos.cumple(gasto)` y `CuentaCompartida.calcularSaldos()` | Cada clase tiene los datos necesarios (condiciones del filtro o participantes y gastos) para hacer su cálculo |
| Controlador | `ControladorGastos`, `ControladorCuentas` | Recogen las operaciones del usuario sin depender de JavaFX, lo que permite reutilizarlos desde la GUI y la CLI |
| Bajo acoplamiento | `SceneManager` | Las ventanas y diálogos (incluyendo cuentas compartidas) se abren a través de él y no se conocen entre sí |
| Alta cohesión | `PanelFiltros`, `PanelGraficos`, `PanelCalendario`, `VentanaCuentas`, `FormularioCuenta`, `FormularioGastoCompartido` | Cada vista tiene su FXML y su controlador con una responsabilidad concreta |

## Bibliografía

- Enunciado del proyecto y transparencias de Tecnologías de Desarrollo de Software, curso 2026/2027, Universidad de Murcia.
- Aplicación TPV de las prácticas de la asignatura.
