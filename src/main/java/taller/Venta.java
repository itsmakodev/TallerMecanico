package taller;

import java.time.LocalDate;

public final class Venta extends DocumentoCobro {
    Venta(String ticket, Cliente cliente, LocalDate fecha, double importe) {
        super("V-" + ticket, cliente, fecha, importe);
        if (getBase() <= 0) throw new IllegalArgumentException("La venta debe tener un importe positivo.");
    }
}

