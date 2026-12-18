package taller;

import java.util.Objects;

public abstract class Persona implements java.io.Serializable {
    private DatosPersonales datos;
    private boolean activo = true;

    protected Persona(DatosPersonales datos) {
        this.datos = Objects.requireNonNull(datos);
    }

    public String getDni() {
        return datos.dni();
    }

    public String getNombre() {
        return datos.nombre();
    }

    public String getApellido() {
        return datos.apellido();
    }

    public String getTelefono() {
        return datos.telefono();
    }

    public String getDireccion() {
        return datos.direccion();
    }

    public boolean isActivo() {
        return activo;
    }

    void actualizarDatos(DatosPersonales nuevos) {
        if (!activo || !getDni().equals(nuevos.dni())) {
            throw new IllegalStateException("Sólo se pueden actualizar los datos del titular activo.");
        }
        datos = nuevos;
    }

    void desactivar() {
        activo = false;
    }

    @Override
    public String toString() {
        return getDni() + " · " + getNombre() + " " + getApellido() + " · Tel. " + getTelefono() + " · " + getDireccion();
    }
}
