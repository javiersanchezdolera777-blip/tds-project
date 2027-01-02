package tds.gastos.adapters.repository;

import java.util.List;

import tds.gastos.adapters.repository.exceptions.ElementoNoEncontradoException;
import tds.gastos.adapters.repository.exceptions.ErrorPersistenciaException;
import tds.gastos.negocio.modelo.Notificacion;


 // Define las operaciones de persistencia de las notificaciones.
 
public interface NotificacionRepository {

    List<Notificacion> getNotificaciones()
            throws ErrorPersistenciaException;

    void addNotificacion(Notificacion notificacion) throws ErrorPersistenciaException;

    Notificacion updateNotificacion(Notificacion notificacion)
            throws ElementoNoEncontradoException, ErrorPersistenciaException;
}