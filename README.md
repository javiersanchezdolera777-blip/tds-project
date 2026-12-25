# Gestión de Gastos

Proyecto de la asignatura Tecnologías de Desarrollo de Software (curso 2026/27), Universidad de Murcia.

Aplicación de escritorio para registrar y controlar gastos personales: categorías, filtros, gráficos, alertas de límite de gasto, cuentas compartidas con otras personas e importación de gastos desde ficheros del banco. También tiene una línea de comandos para dar de alta, modificar y borrar gastos.

## Integrantes

| Nombre | Correo | Subgrupo |
|---|---|---|
| Alejandro Martínez-Abarca Ignoto | alejandro.m.a1@um.es | 2.3 |
| Javier Sánchez Dólera | j.sanchezdolera@um.es | 1.2 |
| Diego Sánchez Cano | d.sanchezcano@um.es | 1.2 |

Profesor de prácticas: Bernardo Cánovas Segura

## Requisitos

- Java 21
- Maven

## Cómo ejecutarlo

Desde la carpeta del proyecto:

    mvn javafx:run

Desde Eclipse: importar como *Existing Maven Project* y ejecutar *Run As > Maven build* con el goal `javafx:run`.

## Documentación

- [Historias de usuario](docs/historias-usuario.md)
- [Decisiones de diseño](docs/decisiones-diseno.md)
- Diagrama de clases del dominio (pendiente)
- [Diagrama de interacción](docs/diagrama-interaccion.md)
- [Patrones de diseño](docs/patrones.md)
- [Manual de usuario](docs/manual-usuario.md)
