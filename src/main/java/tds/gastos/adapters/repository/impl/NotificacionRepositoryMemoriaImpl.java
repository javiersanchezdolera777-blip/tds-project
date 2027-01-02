package tds.gastos.adapters.repository.impl;

import java.util.ArrayList;
import java.util.List;

import tds.gastos.adapters.repository.NotificacionRepository;
import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.negocio.modelo.Notificacion;


public class NotificacionRepositoryMemoriaImpl implements NotificacionRepository {
    private final List<Notificacion> notificaciones = new ArrayList<>();
    private int siguienteId =1;

    @Override
    public List<Notificacion> getNotificaciones() {
        return List.copyOf(notificaciones);
    }

    @Override
    public void addNotificacion(Notificacion notificacion) {
        notificacion.setId(siguienteId++);
        notificaciones.add(notificacion);
    }

    @Override
    public Notificacion updateNotificacion(Notificacion notificacion)
            throws ElementoNoEncontradoException {
        Notificacion almacenada = findById(notificacion.getId());
        notificaciones.set(notificaciones.indexOf(almacenada), notificacion);
        return notificacion;
    }
    
    private Notificacion findById(Integer id)
            throws ElementoNoEncontradoException {

        return notificaciones.stream()
                .filter(n ->  n.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new ElementoNoEncontradoException(
                        "No se ha encontrado la notificación con ID" + id));
    }
}