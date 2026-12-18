package taller;

public enum EstadoAlquiler {
    BORRADOR("borrador"),
    ACTIVO("activo"),
    COMPLETADO("completado");

    private final String descripcion;

    EstadoAlquiler(String descripcion) {
        this.descripcion = descripcion;
    }

    @Override
    public String toString() {
        return descripcion;
    }
}
