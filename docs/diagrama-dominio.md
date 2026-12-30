# Diagrama de clases del dominio

## Introducción

Este documento describe el modelo del dominio de **Gestión de Gastos**, recogiendo las clases y enumerados del paquete `tds.gastos.negocio.modelo`, sus atributos principales, responsabilidades y relaciones.

El diagrama abarca los tres bloques funcionales del sistema:
1. **Gastos personales y filtrado** (`Categoria`, `Gasto`, `FiltroGastos`), ya implementados.
2. **Cuentas de gasto compartidas** (`CuentaCompartida`, `TipoReparto`, `Participante`, `GastoCompartido`), correspondientes al Bloque B.
3. **Alertas y notificaciones** (`Alerta`, `Periodicidad`, `EstrategiaAlerta`, `Notificacion`), modelados a nivel conceptual a falta de ajustar nombres definitivos al integrar el Bloque C.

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
        +calcularSaldos() Map~Participante, Double~
        +calcularParte(GastoCompartido, Participante) double
        +getGastosProporcionalesUsuario() List~Gasto~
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
    }

    class Periodicidad {
        <<enumeration>>
        SEMANAL
        MENSUAL
    }

    class Alerta {
        -Integer id
        -double limite
        -Periodicidad periodicidad
        +evaluar(List~Gasto~) boolean
    }

    class EstrategiaAlerta {
        <<interface>>
        +calcularGastoPeriodo(List~Gasto~, LocalDate) double
    }

    class EstrategiaSemanal {
        +calcularGastoPeriodo(List~Gasto~, LocalDate) double
    }

    class EstrategiaMensual {
        +calcularGastoPeriodo(List~Gasto~, LocalDate) double
    }

    class Notificacion {
        -Integer id
        -LocalDateTime fecha
        -String mensaje
        -boolean leida
        +marcarLeida() void
    }

    Gasto "0..*" --> "1" Categoria : pertenece a
    FiltroGastos "0..*" --> "0..*" Categoria : filtra por
    FiltroGastos ..> Gasto : evalúa

    CuentaCompartida --> "1" TipoReparto : usa
    CuentaCompartida "1" *-- "2..*" Participante : formada por
    CuentaCompartida "1" *-- "0..*" GastoCompartido : registra
    GastoCompartido "0..*" --> "1" Categoria : pertenece a
    GastoCompartido "0..*" --> "1" Participante : pagado por
    CuentaCompartida ..> Gasto : proyecta cuota usuario

    Alerta --> "1" Periodicidad : tiene
    Alerta "0..*" --> "0..1" Categoria : aplica a
    Alerta "1" --> "1" EstrategiaAlerta : calcula con
    EstrategiaAlerta <|.. EstrategiaSemanal
    EstrategiaAlerta <|.. EstrategiaMensual
    Notificacion "0..*" --> "0..1" Alerta : generada por
```

*Figura 1: Diagrama de clases del dominio del proyecto*

## Explicación del modelo

### Gastos personales y filtrado
- **`Categoria`**: clasifica tanto los gastos personales como los gastos de cuentas compartidas. La igualdad se define por su nombre normalizado (sin distinguir mayúsculas ni espacios sobrantes). Las categorías con `predefinida = true` se crean al arrancar si no existen y no pueden editarse ni borrarse.
- **`Gasto`**: representa un gasto personal con importe estrictamente positivo, fecha y hora obligatorias (`LocalDateTime`), categoría asociada y descripción opcional.
- **`FiltroGastos`**: objeto inmutable que encapsula las condiciones de filtrado (conjunto de meses, intervalo cerrado `desde`/`hasta` y conjunto de categorías) y decide si un `Gasto` las cumple (patrón GRASP Experto en información).

### Cuentas de gasto compartidas
- **`CuentaCompartida`**: agrupa a una lista **inmutable** de al menos dos `Participante`s (una vez creada la cuenta, no se pueden añadir ni eliminar miembros) y mantiene sus `GastoCompartido`s.
- **`TipoReparto`**: distingue de forma explícita las dos modalidades soportadas:
  - `EQUITATIVO`: cada uno de los `N` participantes asume el mismo porcentaje (`100 / N`).
  - `PORCENTAJES`: se asigna un porcentaje positivo a cada participante y la suma total debe ser exactamente el `100 %`.
- **`Participante`**: representa a cada miembro de una cuenta compartida por su nombre (único dentro de esa cuenta, siguiendo el enunciado sin necesidad de una tabla global de usuarios) y el porcentaje que asume. El atributo opcional `usuarioLocal` (como máximo un participante por cuenta; por ejemplo `"Me"` al importar desde CSV) permite identificar qué parte corresponde al usuario de la aplicación.
- **`GastoCompartido`**: registra un gasto dentro de una cuenta concreta, siempre asociado a una `Categoria` y al `Participante` de la cuenta que realizó el pago.
- **Saldos derivados**: el saldo de cada participante no se almacena como columna mutable, sino que se calcula en `calcularSaldos()` a partir de los gastos de la cuenta. Todos parten de `0.00 €`; por cada gasto de importe `I` pagado por `P`, cada participante `i` resta su cuota (`I * porcentaje_i / 100`) y el pagador suma `+I`. Así, la suma de saldos del grupo se mantiene en `0.00 €` y cualquier edición o borrado de un gasto compartido actualiza automáticamente los saldos.
- **Integración con gráficas y alertas personales**: mediante `getGastosProporcionalesUsuario()`, una cuenta puede proyectar para el usuario local únicamente la fracción de importe que le corresponde de cada gasto compartido (por ejemplo, `25 €` de un gasto de `100 €` entre 4 personas), cumpliendo la decisión de diseño sin alterar los importes reales de la cuenta.

### Alertas y notificaciones (diseño conceptual del Bloque C)
- **`Alerta`**: define un límite de gasto (`limite > 0`), su `Periodicidad` (`SEMANAL` o `MENSUAL`) y, opcionalmente, una `Categoria`. Delega el cálculo del gasto acumulado del periodo en `EstrategiaAlerta` (patrón Estrategia).
- **`Notificacion`**: registra los avisos generados al superar el límite de una alerta y su estado de lectura (`leida`). Su asociación con `Alerta` es `0..1` para conservar intacto el historial de notificaciones aunque el usuario elimine la alerta original.