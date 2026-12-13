package taller;

import java.math.RoundingMode;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Gestiona las líneas, la confirmación y la devolución conjunta de un préstamo. */
public final class Alquiler {
    private static final double CERO = 0.00;
    private static final double MITAD = 0.5;
    private final int id;
    private final Cliente cliente;
    private final int numDias;
    private final LocalDate fechaInicio;
    private final LocalDate fechaPrevista;
    private final List<LineaDeAlquiler> lineas = new ArrayList<>();
    private double precioTotal = CERO;
    private double ajusteDevolucion = CERO;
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
    public LocalDate getFechaDevolucion() { return fechaDevolucion; }
    public String getEstado() { return estado; }
    public List<LineaDeAlquiler> getLineas() { return List.copyOf(lineas); }
    public double getPrecioTotal() { return precioTotal; }
    public double getAjusteDevolucion() { return ajusteDevolucion; }

    public synchronized void añadirVehiculo(Vehiculo_Cortesia vehiculo) {
        exigirEstado("borrador");
        if (vehiculo == null) {
            throw new IllegalArgumentException("Debe indicarse un vehículo de cortesía.");
        }
        if (!vehiculo.estaDisponible()) {
            throw new IllegalStateException("Vehículo no disponible: " + vehiculo.getId());
        }
        if (lineas.stream().anyMatch(l -> l.getVehiculo().getId().equalsIgnoreCase(vehiculo.getId()))) {
            throw new IllegalArgumentException("El vehículo ya está incluido en el alquiler.");
        }
        lineas.add(new LineaDeAlquiler(vehiculo));
        precioTotal = precioBase();
    }

    public void confirmarAlquiler() {
        exigirEstado("borrador");
        if (lineas.isEmpty()) {
            throw new IllegalStateException("Añada al menos un vehículo antes de confirmar el alquiler.");
        }
        for (int i = 0; i < lineas.size(); i ++) {
            LineaDeAlquiler linea = lineas.get(i);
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

    /** Cargo positivo por retraso o descuento negativo por antelación, en días naturales. */
    public double calcularAjuste(LocalDate fechaReal) {
        exigirEstado("activo");
        if (fechaReal == null || fechaReal.isBefore(fechaInicio)) {
            throw new IllegalArgumentException("La devolución debe producirse a partir de la fecha de inicio.");
        }
        long diferencia = ChronoUnit.DAYS.between(fechaPrevista, fechaReal);
        double factor;
        if (diferencia > 0) {
            factor = 2;
        } else {
            factor = MITAD;
        }
        return Math.round(tarifaDiariaTotal() * diferencia * factor * 100.0) / 100.0;
    }

    public void registrarDevolucion(LocalDate fechaReal) {
        double ajuste = calcularAjuste(fechaReal);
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
        precioTotal = precioBase() + ajuste;
        estado = "completado";
    }

    public String generarRecibo() {
        if (estado.equals("borrador")) {
            throw new IllegalStateException("El recibo requiere un alquiler confirmado.");
        }
        return "Recibo de alquiler " + id + " · DNI " + cliente.getDni()
                + " · " + fechaInicio + " a " + fechaPrevista + " · " + numDias + " día(s)"
                + System.lineSeparator() + detalleLineas() + System.lineSeparator()
                + "Importe contratado: " + precioBase() + " €";
    }

    public String generarResguardo() {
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

    private double tarifaDiariaTotal() {
        return lineas.stream().mapToDouble(LineaDeAlquiler::getTarifaDiaria).sum();
    }

    private double precioBase() {
        return tarifaDiariaTotal() * numDias;
    }

    private void exigirEstado(String esperado) {
        if (!estado.equals(esperado)) {
            throw new IllegalStateException("El alquiler " + id + " debe estar en estado " + esperado + ".");
        }
    }

    @Override
    public String toString() {
        return "Alquiler " + id + " · " + cliente.getDni() + " · " + estado + " · " + precioTotal + " €";
    }
}
