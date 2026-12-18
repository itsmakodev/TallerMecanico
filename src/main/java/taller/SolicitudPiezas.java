package taller;

public final class SolicitudPiezas implements java.io.Serializable {
    private final int id;
    private final int numPiezas;
    private final Empleado empleado;
    private final Orden_Reparacion orden;
    private final Pieza pieza;

    SolicitudPiezas(int id, int faltante, Empleado empleado, Orden_Reparacion orden, Pieza pieza) {
        this.id = id;
        numPiezas = faltante;
        this.empleado = empleado;
        this.orden = orden;
        this.pieza = pieza;
    }

    public int getId() {
        return id;
    }

    public int getNumPiezas() {
        return numPiezas;
    }

    public Empleado getEmpleado() {
        return empleado;
    }

    public Orden_Reparacion getOrden() {
        return orden;
    }

    public Pieza getPieza() {
        return pieza;
    }

    public String getEstado() {
        return "pendiente";
    }

    @Override
    public String toString() {
        return "Solicitud " + id + " | Orden " + orden.getId()
                + " | " + pieza.getNombre() + " | " + numPiezas + " uds. | " + getEstado();
    }
}
