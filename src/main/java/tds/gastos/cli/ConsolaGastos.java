package tds.gastos.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.io.Reader;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.google.common.base.Preconditions;

import tds.gastos.adapters.repository.exceptions.ElementoExistenteException;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.controladores.ControladorGastos;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;

/**
 * Interfaz básica de línea de comandos para gestionar gastos personales.
 * reutilizamos ControladorGastos, así que comparte validaciones y persistencia con JavaFX.
 */
public class ConsolaGastos {

    private static final Logger log = LogManager.getLogger();
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ControladorGastos controlador;
    private final BufferedReader entrada;
    private final PrintWriter salida;

    public ConsolaGastos(ControladorGastos controlador) {
        this(controlador, new InputStreamReader(System.in), new PrintWriter(System.out, true));
    }

    public ConsolaGastos(ControladorGastos controlador, Reader entrada, PrintWriter salida) {
        this.controlador = Preconditions.checkNotNull(controlador, "El controlador no puede ser nulo");
        Preconditions.checkNotNull(entrada, "La entrada no puede ser nula");
        this.entrada = (entrada instanceof BufferedReader br) ? br : new BufferedReader(entrada);
        this.salida = Preconditions.checkNotNull(salida, "La salida no puede ser nula");
    }

    /** Inicia el bucle interactivo hasta que el usuario escriba 'salir' o termine la entrada. */
    public void ejecutar() {
        salida.println("=== Gestión de Gastos (CLI) ===");
        mostrarAyuda();

        boolean enEjecucion = true;
        try {
            while (enEjecucion) {
                salida.print("\ngastos> ");
                salida.flush();

                String linea = entrada.readLine();
                if (linea == null) {
                    break;
                }

                linea = linea.trim();
                if (linea.isEmpty()) {
                    continue;
                }

                String[] partes = linea.split("\\s+", 2);
                String comando = partes[0].toLowerCase(Locale.ROOT);
                String argumento = partes.length > 1 ? partes[1].trim() : "";

                switch (comando) {
                    case "ayuda", "help" -> mostrarAyuda();
                    case "listar", "ls" -> listarGastos();
                    case "categorias" -> listarCategorias();
                    case "nueva-categoria" -> crearCategoria(argumento);
                    case "nuevo", "add" -> registrarGasto();
                    case "editar", "edit" -> editarGasto(argumento);
                    case "borrar", "delete" -> borrarGasto(argumento);
                    case "salir", "exit" -> {
                        salida.println("Saliendo de Gestión de Gastos.");
                        enEjecucion = false;
                    }
                    default -> salida.println("Comando no reconocido: '" + comando
                            + "'. Escribe 'ayuda' para ver los comandos disponibles.");
                }
            }
        } catch (IOException e) {
            log.error("Error de lectura en la consola", e);
            salida.println("Error al leer de la consola: " + e.getMessage());
        }
        salida.flush();
    }

    private void mostrarAyuda() {
        salida.println("Comandos disponibles:");
        salida.println("  listar                   - Muestra todos los gastos registrados");
        salida.println("  nuevo                    - Registra un nuevo gasto paso a paso");
        salida.println("  editar <id>              - Modifica un gasto existente");
        salida.println("  borrar <id>              - Elimina un gasto existente");
        salida.println("  categorias               - Muestra las categorías disponibles");
        salida.println("  nueva-categoria [nombre] - Crea una nueva categoría");
        salida.println("  ayuda                    - Muestra esta ayuda");
        salida.println("  salir                    - Cierra la línea de comandos");
    }

    private void listarGastos() {
        try {
            List<Gasto> gastos = controlador.getGastos();
            if (gastos.isEmpty()) {
                salida.println("No hay gastos registrados.");
                return;
            }

            salida.printf("%-5s %-12s %10s  %-18s %s%n",
                    "ID", "Fecha", "Importe", "Categoría", "Descripción");
            salida.println("-".repeat(70));
            gastos.forEach(g -> salida.printf("%-5d %-12s %8.2f €  %-18s %s%n",
                    g.getId(),
                    FORMATO_FECHA.format(g.getFecha()),
                    g.getImporte(),
                    g.getCategoria().getNombre(),
                    g.getDescripcion()));

            double total = gastos.stream().mapToDouble(Gasto::getImporte).sum();
            salida.println("-".repeat(70));
            salida.printf("Total (%d gastos): %.2f €%n", gastos.size(), total);
        } catch (ErrorPersistenciaException e) {
            log.error("Error al listar gastos desde CLI", e);
            salida.println("Error al leer los gastos de la base de datos.");
        }
    }

    private void listarCategorias() {
        try {
            List<Categoria> categorias = controlador.getCategorias();
            if (categorias.isEmpty()) {
                salida.println("No hay categorías registradas.");
                return;
            }
            for (int i = 0; i < categorias.size(); i++) {
                Categoria c = categorias.get(i);
                salida.printf("  %d. %s%s%n", i + 1, c.getNombre(),
                        c.isPredefinida() ? " (predefinida)" : "");
            }
        } catch (ErrorPersistenciaException e) {
            log.error("Error al listar categorías desde CLI", e);
            salida.println("Error al leer las categorías de la base de datos.");
        }
    }

    private void crearCategoria(String argumento) throws IOException {
        String nombre = argumento;
        if (nombre.isEmpty()) {
            nombre = leerLinea("Nombre de la nueva categoría: ");
            if (nombre == null || nombre.isBlank()) {
                salida.println("Operación cancelada: el nombre no puede estar vacío.");
                return;
            }
        }
        try {
            Categoria creada = controlador.crearCategoria(nombre);
            salida.println("Categoría creada: " + creada.getNombre());
        } catch (ElementoExistenteException e) {
            salida.println("Error: ya existe una categoría con el nombre '" + nombre.trim() + "'.");
        } catch (IllegalArgumentException e) {
            salida.println("Error: " + e.getMessage());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al crear categoría desde CLI", e);
            salida.println("Error al guardar la categoría en la base de datos.");
        }
    }

    private void registrarGasto() throws IOException {
        try {
            List<Categoria> categorias = controlador.getCategorias();
            if (categorias.isEmpty()) {
                salida.println("No hay categorías disponibles. Crea una con 'nueva-categoria'.");
                return;
            }

            Optional<Double> importe = pedirImporte("Importe (€): ", null);
            if (importe.isEmpty()) {
                return;
            }

            Optional<LocalDateTime> fecha = pedirFecha("Fecha (dd/MM/yyyy, Enter para hoy): ",
                    LocalDate.now().atStartOfDay());
            if (fecha.isEmpty()) {
                return;
            }

            Optional<Categoria> categoria = pedirCategoria(categorias, null);
            if (categoria.isEmpty()) {
                return;
            }

            String descripcion = leerLinea("Descripción (opcional, Enter para dejar vacía): ");
            if (descripcion == null) {
                return;
            }

            Gasto creado = controlador.registrarGasto(
                    importe.get(), fecha.get(), categoria.get(), descripcion);
            salida.printf("Gasto registrado correctamente con ID #%d (%.2f € en %s, %s).%n",
                    creado.getId(),
                    creado.getImporte(),
                    creado.getCategoria().getNombre(),
                    FORMATO_FECHA.format(creado.getFecha()));
        } catch (IllegalArgumentException e) {
            salida.println("Datos no válidos: " + e.getMessage());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al registrar gasto desde CLI", e);
            salida.println("Error al guardar el gasto en la base de datos.");
        }
    }

    private void editarGasto(String argumento) throws IOException {
        Integer id = parsearId(argumento, "editar <id>");
        if (id == null) {
            return;
        }

        try {
            Gasto actual = controlador.getGasto(id);
            List<Categoria> categorias = controlador.getCategorias();

            salida.println("Editando: " + actual);
            salida.println("(Pulsa Enter para mantener el valor actual)");

            String promptImporte = String.format("Nuevo importe [%.2f]: ", actual.getImporte());
            Optional<Double> importe = pedirImporte(promptImporte, actual.getImporte());
            if (importe.isEmpty()) {
                return;
            }

            String promptFecha = String.format("Nueva fecha dd/MM/yyyy [%s]: ",
                    FORMATO_FECHA.format(actual.getFecha()));
            Optional<LocalDateTime> fecha = pedirFecha(promptFecha, actual.getFecha());
            if (fecha.isEmpty()) {
                return;
            }

            Optional<Categoria> categoria = pedirCategoria(categorias, actual.getCategoria());
            if (categoria.isEmpty()) {
                return;
            }

            String descTexto = leerLinea("Nueva descripción [" + actual.getDescripcion() + "]: ");
            if (descTexto == null) {
                return;
            }
            String descripcion = descTexto.isBlank() ? actual.getDescripcion() : descTexto.trim();

            Gasto actualizado = controlador.modificarGasto(
                    id, importe.get(), fecha.get(), categoria.get(), descripcion);
            salida.println("Gasto actualizado correctamente: " + actualizado);
        } catch (ElementoNoEncontradoException e) {
            salida.println("Error: no existe ningún gasto con ID " + id + ".");
        } catch (IllegalArgumentException e) {
            salida.println("Datos no válidos: " + e.getMessage());
        } catch (ErrorPersistenciaException e) {
            log.error("Error al editar gasto desde CLI", e);
            salida.println("Error al actualizar el gasto en la base de datos.");
        }
    }

    private void borrarGasto(String argumento) throws IOException {
        Integer id = parsearId(argumento, "borrar <id>");
        if (id == null) {
            return;
        }

        try {
            Gasto actual = controlador.getGasto(id);
            salida.printf("Gasto seleccionado: #%d | %s | %.2f € | %s | %s%n",
                    actual.getId(),
                    FORMATO_FECHA.format(actual.getFecha()),
                    actual.getImporte(),
                    actual.getCategoria().getNombre(),
                    actual.getDescripcion());

            String confirmacion = leerLinea("¿Confirmas borrar este gasto? (s/n): ");
            if (confirmacion == null) {
                return;
            }
            String respuesta = confirmacion.trim().toLowerCase(Locale.ROOT);
            if (!respuesta.equals("s") && !respuesta.equals("si") && !respuesta.equals("sí")) {
                salida.println("Borrado cancelado.");
                return;
            }

            controlador.borrarGasto(id);
            salida.println("Gasto #" + id + " eliminado correctamente.");
        } catch (ElementoNoEncontradoException e) {
            salida.println("Error: no existe ningún gasto con ID " + id + ".");
        } catch (ErrorPersistenciaException e) {
            log.error("Error al borrar gasto desde CLI", e);
            salida.println("Error al eliminar el gasto de la base de datos.");
        }
    }

    private Integer parsearId(String argumento, String uso) {
        if (argumento == null || argumento.isBlank()) {
            salida.println("Error: falta el identificador. Uso: " + uso);
            return null;
        }
        try {
            int id = Integer.parseInt(argumento.trim());
            if (id <= 0) {
                salida.println("Error: el ID debe ser un número positivo. Uso: " + uso);
                return null;
            }
            return id;
        } catch (NumberFormatException e) {
            salida.println("Error: '" + argumento + "' no es un ID válido. Uso: " + uso);
            return null;
        }
    }

    private Optional<Double> pedirImporte(String prompt, Double valorPorDefecto) throws IOException {
        String texto = leerLinea(prompt);
        if (texto == null) {
            return Optional.empty();
        }
        String limpio = texto.trim();
        if (limpio.isEmpty() && valorPorDefecto != null) {
            return Optional.of(valorPorDefecto);
        }
        try {
            double importe = Double.parseDouble(limpio.replace(',', '.'));
            if (!Double.isFinite(importe) || importe <= 0) {
                salida.println("Error: el importe debe ser un número mayor que 0.");
                return Optional.empty();
            }
            return Optional.of(importe);
        } catch (NumberFormatException e) {
            salida.println("Error: importe no válido ('" + limpio + "'). Ejemplo: 12.50 o 12,50.");
            return Optional.empty();
        }
    }

    private Optional<LocalDateTime> pedirFecha(String prompt, LocalDateTime valorPorDefecto) throws IOException {
        String texto = leerLinea(prompt);
        if (texto == null) {
            return Optional.empty();
        }
        String limpio = texto.trim();
        if (limpio.isEmpty()) {
            return Optional.of(valorPorDefecto);
        }
        try {
            LocalDate fecha = LocalDate.parse(limpio, FORMATO_FECHA);
            return Optional.of(fecha.atStartOfDay());
        } catch (DateTimeParseException e) {
            salida.println("Error: fecha no válida ('" + limpio + "'). Usa el formato dd/MM/yyyy.");
            return Optional.empty();
        }
    }

    private Optional<Categoria> pedirCategoria(List<Categoria> categorias, Categoria actual) throws IOException {
        salida.println("Categorías disponibles:");
        for (int i = 0; i < categorias.size(); i++) {
            salida.printf("  %d. %s%n", i + 1, categorias.get(i).getNombre());
        }
        String prompt = (actual == null)
                ? "Categoría (número o nombre): "
                : "Nueva categoría (número o nombre) [" + actual.getNombre() + "]: ";

        String texto = leerLinea(prompt);
        if (texto == null) {
            return Optional.empty();
        }
        String limpio = texto.trim();
        if (limpio.isEmpty() && actual != null) {
            return Optional.of(actual);
        }

        // Primero probamos si el usuario ha escrito el número de la lista
        try {
            int indice = Integer.parseInt(limpio);
            if (indice >= 1 && indice <= categorias.size()) {
                return Optional.of(categorias.get(indice - 1));
            }
            salida.println("Error: número de categoría fuera de rango (1-" + categorias.size() + ").");
            return Optional.empty();
        } catch (NumberFormatException ignorado) {
            // Si no es número, buscamos por nombre ignorando mayúsculas
        }

        Optional<Categoria> encontrada = categorias.stream()
                .filter(c -> c.getNombre().equalsIgnoreCase(limpio))
                .findFirst();

        if (encontrada.isEmpty()) {
            salida.println("Error: no existe la categoría '" + limpio
                    + "'. Puedes crearla antes con 'nueva-categoria'.");
        }
        return encontrada;
    }

    private String leerLinea(String prompt) throws IOException {
        salida.print(prompt);
        salida.flush();
        return entrada.readLine();
    }
}