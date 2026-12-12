package taller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Gestiona las líneas, la confirmación y la devolución conjunta de un préstamo. */
public final class Alquiler {
    private static final BigDecimal CERO = new BigDecimal("0.00");
    private static final BigDecimal MITAD = new BigDecimal("0.5");
    private final int id;
    private final Cliente cliente;
    private final int numDias;
    private final LocalDate fechaInicio;
    private final LocalDate fechaPrevista;
    private final List<LineaDeAlquiler> lineas = new ArrayList<>();
    private BigDecimal precioTotal = CERO;
    private BigDecimal ajusteDevolucion = CERO;
    private LocalDate fechaDevolucion;
    private String estado = "borrador";

    public Alquiler(int id, Cliente cliente, int numDias, LocalDate fechaInicio) {
        if (id <= 0 || cliente == null || numDias <= 0 || fechaInicio == null) {
            throw new IllegalArgumentException("Se requieren ID positivo, cliente, duración positiva y fecha de inicio.");
        }
        this.id = id;
        this.cliente = cliente;
        this.numDias = numDias;
        this.fechaInicio = fechaInicio;
        try {
            this.fechaPrevista = fechaInicio.plusDays(numDias);
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("La fecha prevista queda fuera del calendario.", ex);
        }
    }

    public int getId() { return id; }
    public Cliente getCliente() { return cliente; }
    public int getNumDias() { return numDias; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public LocalDate getFechaPrevista() { return fechaPrevista; }
    public synchronized LocalDate getFechaDevolucion() { return fechaDevolucion; }
    public synchronized String getEstado() { return estado; }
    public synchronized List<LineaDeAlquiler> getLineas() { return List.copyOf(lineas); }
    public synchronized BigDecimal getPrecioTotal() { return precioTotal; }
    public synchronized BigDecimal getAjusteDevolucion() { return ajusteDevolucion; }

    public synchronized void añadirVehiculo(Vehiculo_Cortesia vehiculo) {
        exigirEstado("borrador");
        if (vehiculo == null) {
            throw new IllegalArgumentException("Debe indicarse un vehículo de cortesía.");
        }
        synchronized (Vehiculo_Cortesia.MONITOR_FLOTA) {
            if (!vehiculo.estaDisponible()) {
                throw new IllegalStateException("Vehículo no disponible: " + vehiculo.getId());
            }
            if (lineas.stream().anyMatch(l -> l.getVehiculo().getId().equalsIgnoreCase(vehiculo.getId()))) {
                throw new IllegalArgumentException("El vehículo ya está incluido en el alquiler.");
            }
            lineas.add(new LineaDeAlquiler(vehiculo));
            precioTotal = precioBase();
        }
    }

    public synchronized void confirmarAlquiler() {
        exigirEstado("borrador");
        if (lineas.isEmpty()) {
            throw new IllegalStateException("Añada al menos un vehículo antes de confirmar el alquiler.");
        }
        synchronized (Vehiculo_Cortesia.MONITOR_FLOTA) {
            for (LineaDeAlquiler linea : lineas) {
                if (!linea.getVehiculo().estaDisponible()) {
                    throw new IllegalStateException("Vehículo no disponible: " + linea.getVehiculo().getId());
                }
            }
            for (LineaDeAlquiler linea : lineas) {
                linea.getVehiculo().marcarAlquilado();
            }
            precioTotal = precioBase();
            estado = "activo";
        }
    }

    /** Cargo positivo por retraso o descuento negativo por antelación, en días naturales. */
    public synchronized BigDecimal calcularAjuste(LocalDate fechaReal) {
        exigirEstado("activo");
        if (fechaReal == null || fechaReal.isBefore(fechaInicio)) {
            throw new IllegalArgumentException("La devolución debe producirse a partir de la fecha de inicio.");
        }
        long diferencia = ChronoUnit.DAYS.between(fechaPrevista, fechaReal);
        BigDecimal factor = diferencia > 0 ? BigDecimal.valueOf(2) : MITAD;
        return tarifaDiariaTotal().multiply(BigDecimal.valueOf(diferencia))
                .multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    public synchronized void registrarDevolucion(LocalDate fechaReal) {
        BigDecimal ajuste = calcularAjuste(fechaReal);
        synchronized (Vehiculo_Cortesia.MONITOR_FLOTA) {
            for (LineaDeAlquiler linea : lineas) {
                if (!linea.getVehiculo().getEstado().equals("alquilado")) {
                    throw new IllegalStateException("El estado de la flota no coincide con el alquiler activo.");
                }
            }
            for (LineaDeAlquiler linea : lineas) {
                linea.getVehiculo().marcarDevuelto();
            }
            fechaDevolucion = fechaReal;
            ajusteDevolucion = ajuste;
            precioTotal = precioBase().add(ajuste);
            estado = "completado";
        }
    }

    public synchronized String generarRecibo() {
        if (estado.equals("borrador")) {
            throw new IllegalStateException("El recibo requiere un alquiler confirmado.");
        }
        return "Recibo de alquiler " + id + " · DNI " + cliente.getDni()
                + " · " + fechaInicio + " a " + fechaPrevista + " · " + numDias + " día(s)"
                + System.lineSeparator() + detalleLineas() + System.lineSeparator()
                + "Importe contratado: " + precioBase() + " €";
    }

    public synchronized String generarResguardo() {
        exigirEstado("completado");
        return "Resguardo de devolución " + id + " · DNI " + cliente.getDni()
                + " · fecha " + fechaDevolucion + System.lineSeparator() + detalleLineas()
                + System.lineSeparator() + "Base: " + precioBase() + " € · Ajuste: "
                + ajusteDevolucion + " € · Total: " + precioTotal + " €";
    }

    private String detalleLineas() {
        return lineas.stream().map(l -> l.getVehiculo().getMatricula()
                        + " (" + l.getTarifaDiaria() + " €/día)")
                .collect(Collectors.joining(", "));
    }

    private BigDecimal tarifaDiariaTotal() {
        return lineas.stream().map(LineaDeAlquiler::getTarifaDiaria).reduce(CERO, BigDecimal::add);
    }

    private BigDecimal precioBase() {
        return tarifaDiariaTotal().multiply(BigDecimal.valueOf(numDias));
    }

    private void exigirEstado(String esperado) {
        if (!estado.equals(esperado)) {
            throw new IllegalStateException("El alquiler " + id + " debe estar en estado " + esperado + ".");
        }
    }

    @Override
    public synchronized String toString() {
        return "Alquiler " + id + " · " + cliente.getDni() + " · " + estado + " · " + precioTotal + " €";
    }
}
