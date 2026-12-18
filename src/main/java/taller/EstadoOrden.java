package taller;

public enum EstadoOrden {
    ASIGNADA("asignada"),
    EN_REPARACION("en reparación"),
    FINALIZADA("finalizada"),
    CANCELADA("cancelada");

    private final String descripcion;

    EstadoOrden(String descripcion) {
        this.descripcion = descripcion;
    }

    @Override
    public String toString() {
        return descripcion;
    }
}
