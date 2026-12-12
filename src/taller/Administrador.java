package taller;

import java.util.ArrayList;
import java.util.List;

/** Responsable que conserva las solicitudes de reposición recibidas (CU15). */
public final class Administrador {
    private final DatosPersonales datos;
    private final List<SolicitudPiezas> listaSolicitudes = new ArrayList<>();

    public Administrador(DatosPersonales datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos del administrador.");
        }
        this.datos = datos;
    }

    public DatosPersonales getDatos() { return datos; }

    public List<SolicitudPiezas> getListaSolicitudes() {
        return List.copyOf(listaSolicitudes);
    }

    public SolicitudPiezas registrarSolicitud(Empleado empleado, Orden_Reparacion orden, Pieza pieza,
                                               int faltante, int id) {
        if (empleado == null || orden == null || pieza == null || faltante <= 0 || id <= 0) {
            throw new IllegalArgumentException("Revise las referencias, el ID y la cantidad solicitada.");
        }
        if (!orden.comprobarAsignacion(empleado) || !orden.getEstado().equals("en reparación")) {
            throw new IllegalStateException("El mecánico sólo puede solicitar piezas para su orden en reparación.");
        }
        if (listaSolicitudes.stream().anyMatch(solicitud -> solicitud.getId() == id)) {
            throw new IllegalArgumentException("Ya existe una solicitud con ese ID.");
        }
        SolicitudPiezas solicitud = new SolicitudPiezas(id, faltante, empleado, orden, pieza);
        notificarSolicitud(solicitud);
        return solicitud;
    }

    private void notificarSolicitud(SolicitudPiezas solicitud) {
        listaSolicitudes.add(solicitud);
    }
}
