# Diagrama de clases del dominio

## Introducción

Este documento describe el modelo del dominio de **Gestión de Gastos**, recogiendo sus clases principales, enumerados, atributos, responsabilidades y relaciones.

El diagrama abarca los tres bloques funcionales del sistema:

1. **Gastos personales y filtrado** (`Categoria`, `Gasto`, `FiltroGastos`).
2. **Cuentas de gasto compartidas** (`CuentaCompartida`, `TipoReparto`, `Participante`, `GastoCompartido`).
3. **Alertas y notificaciones** (`Alerta`, `PeriodicidadAlerta`, `EvaluadorAlerta`, `MovimientoAlerta`, `Notificacion` y sus estrategias).

Se representan los atributos y operaciones más relevantes para comprender el modelo, sin pretender enumerar todos los constructores, validaciones o métodos auxiliares.

## Diagrama

```mermaid
classDiagram

    class Categoria {
        -Integer id
        -String nombre
        -boolean predefinida
    }

    class Gasto {
        -Integer id
        -double importe
        -LocalDateTime fecha
        -String descripcion
    }

    class FiltroGastos {
        -Set~Month~ meses
        -LocalDate desde
        -LocalDate hasta
        -Set~Categoria~ categorias
        +sinFiltro()$ FiltroGastos
        +estaVacio() boolean
        +cumple(Gasto) boolean
    }

    class TipoReparto {
        <<enumeration>>
        EQUITATIVO
        PORCENTAJES
    }

    class CuentaCompartida {
        -Integer id
        -String nombre
        -TipoReparto tipoReparto
        +calcularSaldos() Map
        +calcularParte(GastoCompartido, Participante) double
        +getGastosProporcionalesUsuario() List
    }

    class Participante {
        -Integer id
        -String nombre
        -double porcentaje
        -boolean usuarioLocal
    }

    class GastoCompartido {
        -Integer id
        -double importe
        -LocalDateTime fecha
        -String descripcion
        -Categoria categoria
        -Participante pagador
    }

    class PeriodicidadAlerta {
        <<enumeration>>
        SEMANAL
        MENSUAL
    }

    class Alerta {
        -Integer id
        -double limite
        -PeriodicidadAlerta periodicidad
        -Categoria categoria
    }

    class MovimientoAlerta {
        -LocalDate fecha
        -double importe
        -Categoria categoria
    }

    class EstrategiaPeriodoAlerta {
        <<interface>>
        +perteneceAlMismoPeriodo(LocalDate, LocalDate) boolean
    }

    class EstrategiaSemanal {
        +perteneceAlMismoPeriodo(LocalDate, LocalDate) boolean
    }

    class EstrategiaMensual {
        +perteneceAlMismoPeriodo(LocalDate, LocalDate) boolean
    }

    class EvaluadorAlerta {
        -EstrategiaPeriodoAlerta estrategia
        +calcularImporteAcumulado(Alerta, List, LocalDate) double
    }

    class Notificacion {
        -Integer id
        -LocalDateTime fecha
        -String detalleAlerta
        -double importeAcumulado
        -boolean leida
        +marcarComoLeida() void
    }

    Gasto "0..*" --> "1" Categoria : pertenece a
    FiltroGastos ..> Gasto : filtra
    FiltroGastos ..> Categoria : utiliza criterios

    CuentaCompartida --> "1" TipoReparto : utiliza
    CuentaCompartida "1" *-- "2..*" Participante : formada por
    CuentaCompartida "1" *-- "0..*" GastoCompartido : registra
    GastoCompartido "0..*" --> "1" Categoria : pertenece a
    GastoCompartido "0..*" --> "1" Participante : pagado por
    CuentaCompartida ..> Gasto : proyecta cuota del usuario local

    Alerta --> "1" PeriodicidadAlerta : periodicidad
    Alerta "0..*" --> "0..1" Categoria : aplica a

    EvaluadorAlerta ..> Alerta : evalua
    EvaluadorAlerta ..> MovimientoAlerta : procesa
    EvaluadorAlerta --> EstrategiaPeriodoAlerta : utiliza

    EstrategiaPeriodoAlerta <|.. EstrategiaSemanal
    EstrategiaPeriodoAlerta <|.. EstrategiaMensual

```

*Figura 1: Diagrama de clases del dominio del proyecto.*

## Explicación del modelo

### Gastos personales y filtrado

- **`Categoria`**: clasifica tanto los gastos personales como los gastos de cuentas compartidas. La igualdad se define por su nombre normalizado, sin distinguir mayúsculas ni espacios sobrantes. Las categorías con `predefinida = true` se crean al arrancar si no existen y no pueden editarse ni borrarse.

- **`Gasto`**: representa un gasto personal con importe estrictamente positivo, fecha y hora obligatorias (`LocalDateTime`), categoría asociada y descripción opcional.

- **`FiltroGastos`**: objeto que encapsula las condiciones de filtrado (conjunto de meses, intervalo de fechas `desde`/`hasta` y categorías). Decide si un `Gasto` cumple las condiciones definidas, aplicando el patrón GRASP Experto en información.

### Cuentas de gasto compartidas

- **`CuentaCompartida`**: agrupa una lista inmutable de al menos dos participantes. Una vez creada la cuenta, no se pueden añadir ni eliminar miembros. Mantiene los gastos compartidos y permite calcular los saldos de sus participantes.

- **`TipoReparto`**: distingue las dos modalidades de distribución soportadas:
  - `EQUITATIVO`: cada uno de los `N` participantes asume la misma proporción del gasto.
  - `PORCENTAJES`: se asigna un porcentaje a cada participante y la suma debe ser del 100 %.

- **`Participante`**: representa a cada miembro de una cuenta compartida mediante su nombre y el porcentaje que asume. El atributo `usuarioLocal` permite identificar qué participante corresponde al usuario de la aplicación.

- **`GastoCompartido`**: registra un gasto dentro de una cuenta concreta, asociado a una categoría y al participante que realizó el pago.

- **Saldos derivados**: el saldo de cada participante no se almacena como un valor mutable en la base de datos, sino que se calcula mediante `calcularSaldos()` a partir de los gastos de la cuenta. Por cada gasto, cada participante asume su cuota correspondiente y el pagador recibe el importe que ha adelantado.

- **Integración con gráficas y alertas personales**: mediante `getGastosProporcionalesUsuario()`, una cuenta puede proyectar únicamente la fracción de cada gasto que corresponde al usuario local. Por ejemplo, de un gasto de 100 € repartido equitativamente entre cuatro personas, se proyectan 25 € para el usuario. Esto permite utilizar los importes proporcionales sin alterar los gastos originales de la cuenta.

### Alertas y notificaciones

- **`Alerta`**: define un límite de gasto estrictamente positivo, una periodicidad (`SEMANAL` o `MENSUAL`) y, opcionalmente, una categoría. Si no tiene categoría asociada, se aplica a todos los movimientos del periodo.

- **`PeriodicidadAlerta`**: enumerado que define las dos periodicidades disponibles para las alertas: semanal y mensual.

- **`MovimientoAlerta`**: representa los datos necesarios para evaluar un movimiento dentro de una alerta: fecha, importe atribuido y categoría. Actúa como objeto intermedio para que el evaluador no dependa directamente de las implementaciones de gastos personales o compartidos.

- **`EstrategiaPeriodoAlerta`**: interfaz del patrón Estrategia. Define la operación `perteneceAlMismoPeriodo()`, que permite determinar si una fecha de movimiento pertenece al mismo periodo que una fecha de referencia.

- **`EstrategiaSemanal`**: implementación de la estrategia semanal. Considera que la semana comienza el lunes y termina el domingo.

- **`EstrategiaMensual`**: implementación de la estrategia mensual. Utiliza el año y el mes de las fechas para determinar si pertenecen al mismo periodo.

- **`EvaluadorAlerta`**: contexto del patrón Estrategia. Recibe una estrategia por constructor y calcula el importe acumulado de los movimientos que pertenecen al periodo de la alerta. También aplica el filtro de categoría cuando corresponde. El `ControladorAlertas` selecciona la estrategia adecuada según la periodicidad configurada.

- **`Notificacion`**: registra los avisos generados al superar un límite. Almacena la fecha de generación, el detalle de la alerta, el importe acumulado y el estado de lectura (`leida`). Permite marcar la notificación como leída y conservar el historial.

Las notificaciones guardan una descripción de la alerta que provocó el aviso, en lugar de mantener una asociación directa con la instancia de `Alerta`. Así, el historial puede conservarse aunque se elimine la alerta original.

## Bibliografía

- Enunciado del proyecto Gestión de Gastos, Tecnologías de Desarrollo de Software, Universidad de Murcia, curso 2026/2027.
- `04-patrones-comportamiento.pdf`, diapositivas 11-13: patrón Estrategia.
- `04-patrones-estructurales.pdf`, diapositivas 3-9: patrón Adaptador.
- `04-patrones-creacion.pdf`, diapositivas 59-61 y 68: Método Factoría.
- `07-persistencia-jdbc.pdf`, diapositivas 18-20: patrón Repositorio.
- Aplicación TPV de las prácticas de la asignatura.