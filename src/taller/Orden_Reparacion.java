package taller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/** Orden asignada a un mecánico y al vehículo de un cliente (CU8, CU9, CU12 y CU14). */
public final class Orden_Reparacion {
    private final int id;
    private final LocalDate fecha;
    private final Empleado empleado;
    private final Vehiculo vehiculo;
    private final Cliente cliente;
    private String estado = "asignada";
    private String diagnostico = "";
    private String intervencion = "";
    private String resultado = "";
    private BigDecimal coste = new BigDecimal("0.00");
    private LocalDate fechaFinalizacion;
    private Factura factura;

    public Orden_Reparacion(int id, LocalDate fecha, Empleado empleado, Vehiculo vehiculo, Cliente cliente) {
        if (id <= 0 || fecha == null || empleado == null || vehiculo == null || cliente == null) {
            throw new IllegalArgumentException("La orden necesita ID positivo, fecha, mecánico, vehículo y cliente.");
        }
        if (vehiculo.getCliente() != cliente) {
            throw new IllegalArgumentException("El vehículo no pertenece al cliente indicado.");
        }
        this.id = id;
        this.fecha = fecha;
        this.empleado = empleado;
        this.vehiculo = vehiculo;
        this.cliente = cliente;
    }

    public boolean comprobarAsignacion(Empleado empleado) {
        return this.empleado == empleado;
    }

    public void iniciarReparacion(String diagnostico) {
        exigirEstado("asignada");
        this.diagnostico = textoObligatorio(diagnostico, "diagnóstico");
        estado = "en reparación";
    }

    public void finalizarReparacion(String intervencion, String resultado, BigDecimal coste, LocalDate fecha) {
        exigirEstado("en reparación");
        String trabajo = textoObligatorio(intervencion, "intervención");
        String resultadoFinal = textoObligatorio(resultado, "resultado");
        if (coste == null || coste.signum() < 0) {
            throw new IllegalArgumentException("El coste debe ser mayor o igual que cero.");
        }
        if (fecha == null || fecha.isBefore(this.fecha)) {
            throw new IllegalArgumentException("La fecha de finalización no puede preceder a la asignación.");
        }
        this.intervencion = trabajo;
        this.resultado = resultadoFinal;
        this.coste = coste.setScale(2, RoundingMode.HALF_UP);
        this.fechaFinalizacion = fecha;
        estado = "finalizada";
    }

    public void cancelar() {
        if (!estado.equals("asignada") && !estado.equals("en reparación")) {
            throw new IllegalStateException("Sólo se puede cancelar una orden pendiente de finalizar.");
        }
        estado = "cancelada";
    }

    /** CU12. Una segunda emisión devuelve la primera factura con su ID y su fecha originales. */
    public Factura generarFactura(int idFactura, LocalDate fechaEmision) {
        exigirEstado("finalizada");
        if (factura == null) {
            if (idFactura <= 0 || fechaEmision == null || fechaEmision.isBefore(fechaFinalizacion)) {
                throw new IllegalArgumentException("Revise el ID y la fecha de emisión de la factura.");
            }
            factura = new Factura(idFactura, this, coste, fechaEmision);
        }
        return factura;
    }

    private void exigirEstado(String esperado) {
        if (!estado.equals(esperado)) {
            throw new IllegalStateException("La orden debe estar " + esperado + ". Estado actual: " + estado + ".");
        }
    }

    private static String textoObligatorio(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta el " + campo + " de la reparación.");
        }
        return valor.strip();
    }

    public int getId() { return id; }
    public LocalDate getFecha() { return fecha; }
    public LocalDate getFechaFinalizacion() { return fechaFinalizacion; }
    public String getEstado() { return estado; }
    public String getDiagnostico() { return diagnostico; }
    public String getIntervencion() { return intervencion; }
    public String getResultado() { return resultado; }
    public BigDecimal getCoste() { return coste; }
    public Cliente getCliente() { return cliente; }
    public Vehiculo getVehiculo() { return vehiculo; }
    public Empleado getEmpleado() { return empleado; }
    public Factura getFactura() { return factura; }

    @Override
    public String toString() {
        return "Orden " + id + " | " + vehiculo.getMatricula() + " | " + empleado.getNombre() + " | " + estado;
    }
}
