package taller;

public enum EstadoVehiculoCortesia {
    DISPONIBLE("disponible"),
    ALQUILADO("alquilado"),
    EN_MANTENIMIENTO("en mantenimiento");

    private final String descripcion;

    EstadoVehiculoCortesia(String descripcion) {
        this.descripcion = descripcion;
    }

    @Override
    public String toString() {
        return descripcion;
    }
}
