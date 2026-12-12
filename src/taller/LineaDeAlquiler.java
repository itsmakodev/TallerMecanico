package taller;

import java.math.BigDecimal;

/** Una unidad identificable y su precio pactado al añadirla al alquiler. */
public final class LineaDeAlquiler {
    private final Vehiculo_Cortesia vehiculo;
    private final BigDecimal tarifaDiaria;

    LineaDeAlquiler(Vehiculo_Cortesia vehiculo) {
        this.vehiculo = vehiculo;
        this.tarifaDiaria = vehiculo.getPrecioDias();
    }

    public Vehiculo_Cortesia getVehiculo() { return vehiculo; }
    public BigDecimal getTarifaDiaria() { return tarifaDiaria; }
    public int getCantidad() { return 1; }
}
