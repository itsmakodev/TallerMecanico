package taller;

import java.util.ArrayList;
import java.util.List;

public final class Administrador implements java.io.Serializable {
    private final DatosPersonales datos;
    private final List<SolicitudPiezas> listaSolicitudes = new ArrayList<>();

    public Administrador(DatosPersonales datos) {
        if (datos == null) {
            throw new IllegalArgumentException("Faltan los datos del administrador.");
        }
        this.datos = datos;
    }

    public DatosPersonales getDatos() {
        return datos;
    }

    public List<SolicitudPiezas> getListaSolicitudes() {
        return List.copyOf(listaSolicitudes);
    }

    public SolicitudPiezas registrarSolicitud(Empleado empleado, Orden_Reparacion orden,
                                             Pieza pieza, int faltante, int id) {
        if (empleado == null || orden == null || pieza == null || faltante <= 0 || id <= 0) {
            throw new IllegalArgumentException("Revise las referencias, el ID y la cantidad solicitada.");
        }
        orden.validarSolicitud(empleado);
        for (SolicitudPiezas existente : listaSolicitudes) {
            if (existente.getId() == id) {
                throw new IllegalArgumentException("Ya existe una solicitud con ese ID.");
            }
        }

        SolicitudPiezas solicitud = new SolicitudPiezas(id, faltante, empleado, orden, pieza);
        listaSolicitudes.add(solicitud);
        return solicitud;
    }
}
