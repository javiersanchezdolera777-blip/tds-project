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

En este documento explicamos los patrones de diseño utilizados en la aplicación, dónde está cada uno y qué problema resuelve.

| Patrón | Dónde | Para qué |
|---|---|---|
| Singleton | `Configuracion` | Tener una única instancia de los objetos compartidos |
| Repositorio | `GastoRepository`, `CategoriaRepository`, `CuentaRepository`, `AlertaRepository`, `NotificacionRepository` | Separar el negocio de la base de datos |
| Observador | `PanelFiltrosController.filtroProperty()` | Actualizar las vistas cuando cambian los filtros |
| Estrategia | `EvaluadorAlerta` y `EstrategiaPeriodoAlerta` | Intercambiar el algoritmo de evaluación semanal o mensual |
| Adaptador | `AdaptadorCSVBanco` | Transformar los datos del CSV bancario al modelo común de importación |
| Método Factoría | `ImportadorGastosFactory` | Encapsular la creación del importador concreto |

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

**Problema.** El controlador necesita guardar y leer información, pero no queremos que dependa directamente de SQL ni de JDBC.

**Solución.** Las interfaces de repositorio dicen qué operaciones se pueden realizar, y cada implementación decide cómo acceder a los datos:

| Interfaz | SQLite | Memoria |
|---|---|---|
| `GastoRepository` | `GastoRepositorySQLiteImpl` | `GastoRepositoryMemoriaImpl` |
| `CategoriaRepository` | `CategoriaRepositorySQLiteImpl` | `CategoriaRepositoryMemoriaImpl` |
| `CuentaRepository` | `CuentaRepositorySQLiteImpl` | `CuentaRepositoryMemoriaImpl` |
| `AlertaRepository` | `AlertaRepositorySQLiteImpl` | `AlertaRepositoryMemoriaImpl` |
| `NotificacionRepository` | `NotificacionRepositorySQLiteImpl` | `NotificacionRepositoryMemoriaImpl` |

Los controladores reciben los repositorios por constructor y solo conocen las interfaces:

```java
public ControladorGastos(
        GastoRepository gastoRepository,
        CategoriaRepository categoriaRepository)

public ControladorCuentas(
        CuentaRepository cuentaRepository)

public ControladorAlertas(
        AlertaRepository alertaRepository,
        NotificacionRepository notificacionRepository,
        ControladorGastos controladorGastos,
        ControladorCuentas controladorCuentas)
```

Las implementaciones concretas se proporcionan desde las clases de configuración al arrancar la aplicación.

Gracias a esto, los tests de los controladores pueden utilizar repositorios en memoria sin necesitar una base de datos, mientras que la aplicación normal utiliza las implementaciones SQLite.

## 3. Observador

**Problema.** Cuando cambia el filtro hay que actualizar la tabla, los gráficos y el calendario, pero el panel de filtros no debería conocerlos directamente.

**Solución.** El panel publica el filtro en una propiedad de JavaFX, que permite registrar escuchadores de los cambios. El panel actúa como sujeto y los componentes que escuchan la propiedad actúan como observadores.

```java
panelFiltrosController.filtroProperty()
        .addListener((obs, antes, ahora) -> actualizarVistas());
```

Así, para añadir una vista nueva no hay que modificar el panel de filtros. El recorrido completo está en el [diagrama de interacción](diagrama-interaccion.md).

## 4. Estrategia

**Problema.** Las alertas pueden ser semanales o mensuales. Cada periodicidad requiere comprobar si los movimientos pertenecen al mismo periodo, pero no queremos acoplar el evaluador a una única forma de calcularlo.

**Solución.** Se aplica el patrón Estrategia mediante la interfaz `EstrategiaPeriodoAlerta`, que define la operación:

```java
boolean perteneceAlMismoPeriodo(
        LocalDate fechaMovimiento,
        LocalDate fechaReferencia);
```

Sus implementaciones concretas son:

- `EstrategiaSemanal`: determina si dos fechas pertenecen a la misma semana, considerando el lunes como primer día.
- `EstrategiaMensual`: determina si dos fechas pertenecen al mismo mes mediante `YearMonth`.

`EvaluadorAlerta` actúa como contexto y recibe una estrategia por constructor. La utiliza para calcular el importe acumulado de los movimientos que pertenecen al periodo correspondiente.

Además, el evaluador tiene en cuenta la categoría cuando la alerta está vinculada a una categoría específica. Si no tiene categoría asociada, considera todos los movimientos del periodo.

`ControladorAlertas` selecciona la estrategia adecuada según la periodicidad configurada en cada alerta:

- `SEMANAL`: `EstrategiaSemanal`.
- `MENSUAL`: `EstrategiaMensual`.

De esta forma, podemos incorporar nuevas formas de determinar periodos sin modificar el funcionamiento interno del evaluador.

## 5. Adaptador y Método Factoría

### 5.1. Adaptador

**Problema.** Los ficheros bancarios tienen una estructura externa que no coincide con el modelo utilizado por nuestra aplicación. El resto del sistema no debe depender directamente de las columnas ni del formato concreto del banco.

**Solución.** Se aplica el patrón Adaptador mediante `AdaptadorCSVBanco`, que implementa la interfaz común `ImportadorGastos`.

El adaptador lee el fichero CSV y transforma cada fila en un objeto `MovimientoImportado`, que contiene los datos normalizados del movimiento:

- Fecha y hora.
- Cuenta de origen.
- Medio de pago.
- Categoría del gasto.
- Descripción.
- Persona que ha pagado.
- Importe.
- Moneda.

En el fichero de ejemplo proporcionado por el profesor, la columna `Category` representa el medio de pago y `Subcategory` representa la categoría del gasto. El adaptador realiza esta distinción para evitar interpretar incorrectamente los datos.

La interfaz `ImportadorGastos` define la operación común para todos los importadores:

```java
List<MovimientoImportado> importar(Path fichero)
        throws ErrorImportacionException;
```

El servicio de importación trabaja con los movimientos normalizados y no necesita conocer los detalles internos del CSV bancario.

Así, si se incorpora otro formato de fichero, se podrá implementar un nuevo adaptador que transforme sus datos al mismo modelo común.

### 5.2. Método Factoría

**Problema.** El código que utiliza un importador no debería conocer ni crear directamente la clase concreta que interpreta cada formato de fichero.

**Solución.** Se aplica el patrón Método Factoría mediante una jerarquía de creadores.

Los elementos del patrón son:

| Elemento del patrón | Implementación |
|---|---|
| Creador abstracto | `ImportadorGastosFactory` |
| Método factoría | `crearImportador()` |
| Creador concreto | `ImportadorCSVBancoFactory` |
| Producto | `ImportadorGastos` |
| Producto concreto | `AdaptadorCSVBanco` |

`ImportadorGastosFactory` declara el método abstracto `crearImportador()`. También proporciona la operación `importar(Path)`, que utiliza el producto devuelto por dicho método.

La factoría concreta `ImportadorCSVBancoFactory` sobrescribe el método y devuelve una instancia de `AdaptadorCSVBanco`.

```java
public abstract class ImportadorGastosFactory {

    public abstract ImportadorGastos crearImportador();

    public List<MovimientoImportado> importar(Path fichero)
            throws ErrorImportacionException {

        ImportadorGastos importador = crearImportador();

        return importador.importar(fichero);
    }
}
```

La ventana de importación utiliza la factoría para obtener el importador, sin instanciar directamente el adaptador concreto.

Esta estructura permite añadir nuevos formatos mediante nuevos creadores y adaptadores concretos, manteniendo el contrato común `ImportadorGastos`.

Actualmente está implementado el adaptador para el formato CSV bancario proporcionado en Aula Virtual.

## 6. Patrones GRASP

| Patrón | Dónde | Por qué |
|---|---|---|
| Experto en información | `FiltroGastos.cumple(gasto)` y `CuentaCompartida.calcularSaldos()` | Cada clase tiene los datos necesarios (condiciones del filtro o participantes y gastos) para realizar su cálculo |
| Controlador | `ControladorGastos`, `ControladorCuentas`, `ControladorAlertas` | Recogen las operaciones del usuario sin depender de JavaFX, permitiendo reutilizarlos desde las distintas vistas |
| Bajo acoplamiento | `SceneManager` | Las ventanas y diálogos se abren a través de él y no necesitan conocer directamente la implementación de las demás ventanas |
| Alta cohesión | `PanelFiltros`, `PanelGraficos`, `PanelCalendario`, `VentanaCuentas`, `FormularioCuenta`, `FormularioGastoCompartido`, `VentanaAlertas`, `VentanaImportacion` | Cada vista tiene su FXML y su controlador con una responsabilidad concreta |

## Bibliografía

- Enunciado del proyecto Gestión de Gastos, Tecnologías de Desarrollo de Software, Universidad de Murcia, curso 2026/2027.
- `04-patrones-comportamiento.pdf`, diapositivas 11-13: patrón Estrategia.
- `04-patrones-estructurales.pdf`, diapositivas 3-9: patrón Adaptador.
- `04-patrones-creacion.pdf`, diapositivas 59-61 y 68: patrón Método Factoría.
- `07-persistencia-jdbc.pdf`, diapositivas 18-20: patrón Repositorio.
- `06-arquitectura.pdf` y aplicación TPV de las prácticas de la asignatura.