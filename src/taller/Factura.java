package taller;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Justificante de la reparación. El importe y la identificación del cliente se fijan en la emisión. */
public final class Factura {
    private final int id;
    private final Orden_Reparacion orden;
    private final BigDecimal importe;
    private final LocalDate fecha;
    private final String dniCliente;
    private final String nombreCliente;

    Factura(int id, Orden_Reparacion orden, BigDecimal importe, LocalDate fecha) {
        this.id = id;
        this.orden = orden;
        this.importe = importe;
        this.fecha = fecha;
        this.dniCliente = orden.getCliente().getDni();
        this.nombreCliente = orden.getCliente().getNombre();
    }

    public int getId() { return id; }
    public Orden_Reparacion getOrden() { return orden; }
    public BigDecimal getImporte() { return importe; }
    public LocalDate getFecha() { return fecha; }
    public String getDniCliente() { return dniCliente; }
    public String getNombreCliente() { return nombreCliente; }

    @Override
    public String toString() {
        return "Factura " + id + " | " + fecha + " | Orden " + orden.getId()
                + " | " + nombreCliente + " (" + dniCliente + ") | " + importe.toPlainString() + " EUR";
    }
}
