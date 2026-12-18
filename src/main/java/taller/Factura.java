package taller;

import java.time.LocalDate;

public final class Factura extends DocumentoCobro {
    private final int id;
    private final Orden_Reparacion orden;
    private final LocalDate fecha;
    private final String dniCliente;
    private final String nombreCliente;

    Factura(int id, Orden_Reparacion orden, LocalDate fecha) {
        super("F-" + id, orden.getCliente(), fecha,
                (Importes.centimos(orden.getCoste()) - Importes.centimos(orden.getCompensacion())) / 100.0);
        this.id = id;
        this.orden = orden;
        this.fecha = fecha;
        dniCliente = orden.getCliente().getDni();
        nombreCliente = orden.getCliente().getNombre();
    }

    public int getId() {
        return id;
    }

    public Orden_Reparacion getOrden() {
        return orden;
    }

    public double getCompensacion() { return orden.getCompensacion(); }

    public LocalDate getFecha() {
        return fecha;
    }

    public String getDniCliente() {
        return dniCliente;
    }

    public String getNombreCliente() {
        return nombreCliente;
    }

    @Override
    public String toString() {
        return "Factura " + id + " | " + fecha + " | Orden " + orden.getId()
                + " | " + nombreCliente + " (" + dniCliente + ") | " + "bruto " + Importes.euros(orden.getCoste())
                + " · demora " + orden.getRetraso() + " días · compensación " + Importes.euros(getCompensacion())
                + " · " + resumen();
    }
}
