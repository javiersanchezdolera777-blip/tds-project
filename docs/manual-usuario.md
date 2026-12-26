# Manual de usuario

## Índice

- [Introducción](#introducción)
- [1. Instalación y arranque](#1-instalación-y-arranque)
- [2. Gastos](#2-gastos)
  - [a) Ver los gastos](#a-ver-los-gastos)
  - [b) Crear un gasto](#b-crear-un-gasto)
  - [c) Crear una categoría](#c-crear-una-categoría)
  - [d) Editar un gasto](#d-editar-un-gasto)
  - [e) Borrar un gasto](#e-borrar-un-gasto)
- [3. Filtros](#3-filtros)
- [4. Gráficos](#4-gráficos)
- [5. Calendario](#5-calendario)

## Índice de imágenes

- Figura 1: Ventana principal con la tabla de gastos
- Figura 2: Formulario de un gasto nuevo
- Figura 3: Crear una categoría
- Figura 4: Formulario al editar un gasto
- Figura 5: Confirmación antes de borrar
- Figura 6: Selección de meses
- Figura 7: Gastos de transporte de diciembre
- Figura 8: Gráficos por categoría
- Figura 9: Calendario de gastos
- Figura 10: Lista de gastos de un día

## Introducción

La aplicación sirve para llevar el control de los gastos personales. Tiene una sola ventana con el panel de filtros arriba y tres pestañas debajo: **Tabla**, **Gráficos** y **Calendario**. Las tres muestran los mismos gastos, cada una a su manera.

Los datos se guardan solos cada vez que se crea, se edita o se borra un gasto. No hace falta guardar nada aparte.

## 1. Instalación y arranque

Hace falta tener Java 21 y Maven. Desde la carpeta del proyecto:

    mvn javafx:run

La primera vez se crea el fichero `gestion-gastos.db` en esa misma carpeta, con tres categorías ya hechas: Alimentación, Transporte y Entretenimiento. Ahí están todos los datos, así que si se borra el fichero se pierden los gastos.

Para cerrar la aplicación: **Archivo > Salir**, o el botón de cerrar la ventana.

## 2. Gastos

### a) Ver los gastos

![Ventana principal con la tabla de gastos](imágenes/01-tabla.png)

*Figura 1: Ventana principal con la tabla de gastos*

Los gastos salen del más reciente al más antiguo. Al pulsar la cabecera de una columna se ordenan por ella. Los botones **Editar** y **Borrar** solo se activan cuando hay un gasto seleccionado.

### b) Crear un gasto

Pulsamos **Nuevo gasto** y rellenamos el formulario:

![Formulario de un gasto nuevo](imágenes/02-nuevo-gasto.png)

*Figura 2: Formulario de un gasto nuevo*

| Campo | Obligatorio | Qué se pone |
|---|---|---|
| Importe | Sí | Un número mayor que 0, con coma o punto y como mucho dos decimales |
| Fecha | Sí | Se elige en el calendario. Por defecto, hoy |
| Categoría | Sí | Una de la lista, o una nueva con el botón **Nueva...** |
| Descripción | No | Texto libre |

Si falta algo o el importe no es válido, el formulario lo avisa en rojo y no se cierra hasta corregirlo o cancelar.

### c) Crear una categoría

Dentro del formulario, el botón **Nueva...** pide el nombre de la categoría:

![Crear una categoría](imágenes/03-nueva-categoria.png)

*Figura 3: Crear una categoría*

Al aceptar queda elegida en el gasto que estamos rellenando. No puede haber dos categorías con el mismo nombre, aunque cambien las mayúsculas.

### d) Editar un gasto

Hacemos doble clic en el gasto, o lo seleccionamos y pulsamos **Editar**. Se abre el mismo formulario con sus datos:

![Formulario al editar un gasto](imágenes/04-editar-gasto.png)

*Figura 4: Formulario al editar un gasto*

### e) Borrar un gasto

Lo seleccionamos y pulsamos **Borrar**. Antes de borrarlo se pide confirmación, porque no se puede deshacer:

![Confirmación antes de borrar](imágenes/05-borrar-gasto.png)

*Figura 5: Confirmación antes de borrar*

## 3. Filtros

El panel de arriba elige qué gastos se ven en las tres pestañas:

![Selección de meses](imágenes/06-filtro-meses.png)

*Figura 6: Selección de meses*

| Filtro | Cómo funciona |
|---|---|
| Meses | Se pueden marcar varios. Valen para cualquier año |
| Categorías | Se pueden marcar varias |
| Desde / Hasta | Intervalo de fechas con los dos días incluidos. Se puede poner solo uno de los dos |

Los filtros se combinan: un gasto tiene que cumplirlos todos para salir. Por ejemplo, para ver lo gastado en transporte en diciembre:

1. Abrimos **Meses** y marcamos Diciembre.
2. Abrimos **Categorías** y marcamos Transporte.

![Gastos de transporte de diciembre](imágenes/07-filtro-combinado.png)

*Figura 7: Gastos de transporte de diciembre*

El número entre paréntesis de cada botón indica cuántas opciones hay marcadas. Con **Quitar filtros** se vuelven a ver todos los gastos.

Si se quieren ver los meses de un solo año, se combinan con las fechas. Y si creamos un gasto que no cumple el filtro puesto, se guarda igual, pero no se ve hasta quitarlo.

## 4. Gráficos

![Gráficos por categoría](imágenes/08-graficos.png)

*Figura 8: Gráficos por categoría*

A la izquierda está el total gastado en cada categoría, de mayor a menor. A la derecha, qué parte del total supone cada una, con el importe y el porcentaje en la leyenda. Los dos cambian al momento con los filtros.

## 5. Calendario

![Calendario de gastos](imágenes/09-calendario.png)

*Figura 9: Calendario de gastos*

Cada gasto sale en su día con el importe y la categoría, y cada categoría tiene su color. Con las flechas se cambia de mes y con **Hoy** se vuelve al actual.

Al pulsar el número de un día se abre la lista de sus gastos. También sirve cuando no caben todos en la casilla y pone «más...»:

![Lista de gastos de un día](imágenes/10-gastos-del-dia.png)

*Figura 10: Lista de gastos de un día*

El calendario es solo para consultar. Los gastos se crean y se cambian en la pestaña **Tabla**.
