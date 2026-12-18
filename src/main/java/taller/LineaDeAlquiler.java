package taller;

public final class LineaDeAlquiler implements java.io.Serializable {
    private final Vehiculo_Cortesia vehiculo;
    private final double tarifaDiaria;

    LineaDeAlquiler(Vehiculo_Cortesia vehiculo) {
        this.vehiculo = vehiculo;
        tarifaDiaria = vehiculo.getPrecioDias();
    }

    public Vehiculo_Cortesia getVehiculo() {
        return vehiculo;
    }

    public double getTarifaDiaria() {
        return tarifaDiaria;
    }

    public int getCantidad() {
        return 1;
    }
}
