package tds.gastos.vista;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.view.RequestEvent;
import com.calendarfx.view.page.MonthPage;

import javafx.fxml.FXML;
import javafx.scene.input.MouseEvent;
import tds.gastos.negocio.modelo.Categoria;
import tds.gastos.negocio.modelo.Gasto;

/**
 * Controlador del calendario (CalendarFX). Solo muestra los gastos: para
 * crearlos o cambiarlos está la pestaña de la tabla.
 */
public class PanelCalendarioController {

    private static final DateTimeFormatter FORMATO_DIA =
            DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy", Locale.of("es", "ES"));

    @FXML private MonthPage calendario;

    private List<Gasto> gastos = List.of();

    @FXML
    private void initialize() {
        // Se quitan las opciones de CalendarFX para crear y editar entradas
        calendario.addEventFilter(MouseEvent.MOUSE_CLICKED, evento -> {
            if (evento.getClickCount() > 1) {
                evento.consume(); // el doble clic crearía una entrada
            }
        });
        calendario.setContextMenuCallback(parametros -> null);
        calendario.setEntryContextMenuCallback(parametros -> null);
        calendario.setEntryDetailsCallback(parametros -> true);
        calendario.getMonthView().setShowWeekNumbers(false);
        calendario.getMonthView().setShowCurrentWeek(false);

        // Al pulsar un día o su «más...» se ven todos sus gastos
        calendario.addEventHandler(RequestEvent.REQUEST_DATE, evento -> mostrarDia(evento.getDate()));
    }

    /** Coloca cada gasto en su día, con un color para cada categoría. */
    public void mostrar(List<Gasto> gastos) {
        this.gastos = gastos;
        Map<Categoria, List<Gasto>> porCategoria = gastos.stream()
                .collect(Collectors.groupingBy(Gasto::getCategoria));

        // En CalendarFX el color va por calendario, así que hay uno por categoría
        CalendarSource fuente = new CalendarSource("Gastos");
        porCategoria.forEach((categoria, suyos) ->
                fuente.getCalendars().add(crearCalendario(categoria, suyos)));
        calendario.getCalendarSources().setAll(List.of(fuente));
    }

    private void mostrarDia(LocalDate dia) {
        String detalle = gastos.stream()
                .filter(gasto -> gasto.getFecha().toLocalDate().equals(dia))
                .map(gasto -> textoDe(gasto) + (gasto.getDescripcion().isEmpty() ? "" : ": " + gasto.getDescripcion()))
                .collect(Collectors.joining("\n"));
        if (!detalle.isEmpty()) {
            Dialogos.mostrarInformacion("Gastos del " + FORMATO_DIA.format(dia), detalle);
        }
    }

    private String textoDe(Gasto gasto) {
        return String.format("%.2f € %s", gasto.getImporte(), gasto.getCategoria().getNombre());
    }

    private Calendar<Gasto> crearCalendario(Categoria categoria, List<Gasto> gastos) {
        Calendar<Gasto> calendarioCategoria = new Calendar<>(categoria.getNombre());
        // Con el id, la categoría conserva su color aunque cambie el filtro
        calendarioCategoria.setStyle(Calendar.Style.getStyle(categoria.getId() - 1));
        gastos.forEach(gasto -> calendarioCategoria.addEntry(crearEntrada(gasto)));
        calendarioCategoria.setReadOnly(true);
        return calendarioCategoria;
    }

    private Entry<Gasto> crearEntrada(Gasto gasto) {
        Entry<Gasto> entrada = new Entry<>(textoDe(gasto));
        entrada.setInterval(gasto.getFecha().toLocalDate());
        entrada.setFullDay(true);
        entrada.setUserObject(gasto);
        return entrada;
    }
}
