package taller;

public final class Vehiculo_Cortesia implements java.io.Serializable {
    private final String id;
    private final String marca;
    private final String modelo;
    private final String color;
    private final String matricula;
    private double precioDias;
    private EstadoVehiculoCortesia estado = EstadoVehiculoCortesia.DISPONIBLE;

    public Vehiculo_Cortesia(String id, String marca, String modelo, String color, String matricula, double precioDias) {
        this.id = DatosPersonales.clave(id, "ID de cortesía");
        this.marca = DatosPersonales.texto(marca, "marca");
        this.modelo = DatosPersonales.texto(modelo, "modelo");
        this.color = DatosPersonales.texto(color, "color");
        this.matricula = Vehiculo.normalizarMatricula(matricula);
        setPrecioDias(precioDias);
    }

    public String getId() {
        return id;
    }

    public String getMarca() {
        return marca;
    }

    public String getModelo() {
        return modelo;
    }

    public String getColor() {
        return color;
    }

    public String getMatricula() {
        return matricula;
    }

    public EstadoVehiculoCortesia getEstado() {
        return estado;
    }

    public boolean estaDisponible() {
        return estado == EstadoVehiculoCortesia.DISPONIBLE;
    }

    public double getPrecioDias() {
        return precioDias;
    }

    public void setPrecioDias(double precio) {
        precioDias = Importes.validar(precio);
    }

    public void entrarEnMantenimiento() {
        cambiarEstado(EstadoVehiculoCortesia.DISPONIBLE, EstadoVehiculoCortesia.EN_MANTENIMIENTO);
    }

    public void terminarMantenimiento() {
        cambiarEstado(EstadoVehiculoCortesia.EN_MANTENIMIENTO, EstadoVehiculoCortesia.DISPONIBLE);
    }

    public void cambiarMantenimiento(boolean iniciar) {
        if (iniciar) {
            entrarEnMantenimiento();
        } else {
            terminarMantenimiento();
        }
    }

    void marcarAlquilado() {
        cambiarEstado(EstadoVehiculoCortesia.DISPONIBLE, EstadoVehiculoCortesia.ALQUILADO);
    }

    void marcarDevuelto() {
        cambiarEstado(EstadoVehiculoCortesia.ALQUILADO, EstadoVehiculoCortesia.DISPONIBLE);
    }

    private void cambiarEstado(EstadoVehiculoCortesia esperado, EstadoVehiculoCortesia nuevo) {
        // El mantenimiento comparte el bloqueo de las reservas de varios vehículos.
        synchronized (Vehiculo_Cortesia.class) {
            if (estado != esperado) {
                throw new IllegalStateException("El vehículo " + id + " debe estar " + esperado + ".");
            }
            estado = nuevo;
        }
    }

    @Override
    public String toString() {
        return id + " · " + marca + " " + modelo + " · " + color + " · " + matricula
                + " · " + Importes.euros(precioDias) + "/día · " + estado;
    }
}
