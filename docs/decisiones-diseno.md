# Decisiones de diseño

Aquí vamos apuntando las decisiones según las tomamos.

## Arquitectura

- Seguimos la arquitectura del TPV de la práctica 6 (MVC). Paquetes:
  - `negocio.modelo`: clases del dominio, sin JavaFX ni SQL.
  - `negocio.controladores`: operaciones que hace el usuario. Los usa tanto la interfaz gráfica como la línea de comandos.
  - `adapters.repository`: interfaces de los repositorios, y en `impl` sus implementaciones (memoria y SQLite).
  - `vista`: controladores de JavaFX y `SceneManager`.
- `Configuracion` es un Singleton que crea los repositorios y controladores. Hay una versión en memoria para probar y otra con SQLite. Para cambiar de una a otra solo se toca `App`.
- `SceneManager` se encarga de cargar los FXML y de cambiar de pantalla, para que las vistas no dependan unas de otras.
- Cada bloque tendrá su propio controlador (gastos, cuentas, alertas...) en vez de uno solo para todo.

## Tecnologías

- JavaFX 21 para la interfaz y SQLite con JDBC para guardar los datos.
- Guava para las precondiciones (diseño por contrato).
- log4j para los logs.
- CalendarFX 11.12.7 para el calendario, porque las versiones 12 piden un JavaFX más nuevo.

## Forma de trabajar

- Nadie sube directo a `main`. Cada tarea va en su rama (`feature/...` o `docs/...`) y se mergea con pull request.

## Repositorios

- Actualizar o borrar un elemento que no existe lanza `ElementoNoEncontradoException` en vez de ignorarlo (diseño por contrato).

## Cuentas compartidas

- En las alertas y gráficas personales solo cuenta la parte del gasto que le toca a cada usuario (100 € entre 4 son 25 € para cada uno).
- Al importar una cuenta compartida que no existe, si no se puede identificar a todos sus miembros, se pide confirmación antes de crear usuarios.
- Los miembros se modelan como `Participante` dentro de cada cuenta (lista inmutable una vez creada) sin una tabla global de usuarios. El atributo opcional `usuarioLocal` identifica qué participante es el usuario de la aplicación para poder proyectar su cuota con `getGastosProporcionalesUsuario()`.
- `GastoCompartido` es una clase propia (en vez de heredar de `Gasto`) con su propia tabla en SQLite y referencia al pagador; así se evitan colisiones de identificadores y no se modifica el comportamiento de los gastos personales.
- El reparto se modela explícitamente con el enumerado `TipoReparto` (`EQUITATIVO` o `PORCENTAJES`) para evitar errores de redondeo al dividir entre `N` participantes.
- Los saldos de cada participante no se almacenan en base de datos, sino que `CuentaCompartida` los calcula dinámicamente a partir de sus gastos (experto en información). Así, editar o borrar un gasto mantiene los saldos siempre consistentes.

## Línea de comandos (CLI)

- `ConsolaGastos` reutiliza `ControladorGastos` y `ConfiguracionSQLiteImpl` sin arrancar JavaFX, compartiendo validaciones y la base de datos `gestion-gastos.db` con la interfaz gráfica.
- Recibe la entrada (`Reader`) y la salida (`PrintWriter`) por constructor para poder probar sesiones interactivas con JUnit 5 sin depender de `System.in`.

## Categorías

- Las categorías predefinidas las crea `ControladorGastos` al arrancar, solo si no existen. Así funciona igual con SQLite y en memoria. Llevan el atributo `predefinida` y no se pueden editar ni borrar.

## Filtros

- `FiltroGastos` guarda las condiciones y decide si un gasto las cumple (experto en información). El controlador solo recorre la lista con `filter(filtro::cumple)`.
- Los meses valen para cualquier año. Para un año concreto se combinan con el intervalo de fechas.
- El panel de filtros es una vista aparte que avisa de los cambios con una propiedad de JavaFX (Observador). Así la tabla y los gráficos usan el mismo filtro.

## Gráficos y calendario

- La tabla, los gráficos y el calendario son pestañas de la misma ventana y reciben los gastos ya filtrados. Los paneles solo dibujan lo que les llega.
- El calendario es solo de consulta. CalendarFX permite crear y mover entradas, pero lo hemos desactivado para que los gastos se cambien desde un único sitio.
- Cada categoría es un calendario de CalendarFX, porque ahí el color va por calendario.
