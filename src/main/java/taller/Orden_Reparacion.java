package taller;

import java.time.LocalDate;

public final class Orden_Reparacion implements java.io.Serializable {
    private final int id;
    private final LocalDate fecha;
    private final Empleado empleado;
    private final Vehiculo vehiculo;
    private final Cliente cliente;
    private EstadoOrden estado = EstadoOrden.ASIGNADA;
    private String diagnostico = "";
    private String intervencion = "";
    private String resultado = "";
    private double coste = 0.0;
    private LocalDate fechaFinalizacion;
    private Factura factura;
    private final Plazo plazo;

    public Plazo getPlazo() { return plazo; }
    public long getRetraso() { return fechaFinalizacion == null ? 0 : plazo.retraso(fechaFinalizacion); }
    public double getCompensacion() {
        return fechaFinalizacion == null ? 0 : plazo.compensacion(coste, fechaFinalizacion);
    }

    public Orden_Reparacion(int id, LocalDate fecha, Empleado empleado, Vehiculo vehiculo, Cliente cliente) {
        this(id, fecha, empleado, vehiculo, cliente, false, java.util.Set.of());
    }

    Orden_Reparacion(int id, LocalDate fecha, Empleado empleado, Vehiculo vehiculo, Cliente cliente,
                     boolean socio, java.util.Set<LocalDate> festivos) {
        if (id <= 0 || fecha == null || empleado == null || vehiculo == null || cliente == null) {
            throw new IllegalArgumentException("La orden necesita ID positivo, fecha, mecánico, vehículo y cliente.");
        }
        if (vehiculo.getCliente() != cliente) {
            throw new IllegalArgumentException("El vehículo no pertenece al cliente indicado.");
        }
        if (!empleado.isActivo() || !cliente.isActivo()) {
            throw new IllegalStateException("El cliente y el mecánico deben estar activos al asignar la orden.");
        }
        this.plazo = Plazo.desde(fecha, socio, festivos);
        this.id = id;
        this.fecha = fecha;
        this.empleado = empleado;
        this.vehiculo = vehiculo;
        this.cliente = cliente;
    }

    public boolean comprobarAsignacion(Empleado empleado) {
        return this.empleado == empleado;
    }

    public boolean estaAbierta() {
        return estado == EstadoOrden.ASIGNADA || estado == EstadoOrden.EN_REPARACION;
    }

    void validarSolicitud(Empleado solicitante) {
        if (!comprobarAsignacion(solicitante)) {
            throw new IllegalStateException("La orden no está asignada a este mecánico.");
        }
        exigirEmpleadoActivo();
        exigirEstado(EstadoOrden.EN_REPARACION);
    }

    public void iniciarReparacion(String diagnostico) {
        exigirEmpleadoActivo();
        exigirEstado(EstadoOrden.ASIGNADA);
        this.diagnostico = DatosPersonales.texto(diagnostico, "diagnóstico");
        estado = EstadoOrden.EN_REPARACION;
    }

    public void finalizarReparacion(String intervencion, String resultado, double coste, LocalDate fecha) {
        exigirEmpleadoActivo();
        exigirEstado(EstadoOrden.EN_REPARACION);
        if (fecha == null || fecha.isBefore(this.fecha)) {
            throw new IllegalArgumentException("La fecha de finalización no puede preceder a la asignación.");
        }
        String trabajo = DatosPersonales.texto(intervencion, "intervención");
        String resultadoFinal = DatosPersonales.texto(resultado, "resultado");
        double importe = Importes.validar(coste);

        this.intervencion = trabajo;
        this.resultado = resultadoFinal;
        this.coste = importe;
        fechaFinalizacion = fecha;
        estado = EstadoOrden.FINALIZADA;
    }

    public void cancelar() {
        if (!estaAbierta()) {
            throw new IllegalStateException("Sólo se puede cancelar una orden pendiente de finalizar.");
        }
        estado = EstadoOrden.CANCELADA;
    }

    public Factura generarFactura(int idFactura, LocalDate fechaEmision) {
        exigirEstado(EstadoOrden.FINALIZADA);
        if (factura != null) {
            return factura;
        }
        if (idFactura <= 0 || fechaEmision == null || fechaEmision.isBefore(fechaFinalizacion)) {
            throw new IllegalArgumentException("Revise el ID y la fecha de emisión de la factura.");
        }
        factura = new Factura(idFactura, this, fechaEmision);
        return factura;
    }

    private void exigirEmpleadoActivo() {
        if (!empleado.isActivo()) {
            throw new IllegalStateException("El mecánico asignado está de baja.");
        }
    }

    private void exigirEstado(EstadoOrden esperado) {
        if (estado != esperado) {
            throw new IllegalStateException("La orden debe estar " + esperado + ". Estado actual: " + estado + ".");
        }
    }

    public int getId() {
        return id;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalDate getFechaFinalizacion() {
        return fechaFinalizacion;
    }

    public EstadoOrden getEstado() {
        return estado;
    }

    public String getDiagnostico() {
        return diagnostico;
    }

    public String getIntervencion() {
        return intervencion;
    }

    public String getResultado() {
        return resultado;
    }

    public double getCoste() {
        return coste;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public Vehiculo getVehiculo() {
        return vehiculo;
    }

    public Empleado getEmpleado() {
        return empleado;
    }

    public Factura getFactura() {
        return factura;
    }

    @Override
    public String toString() {
        return "Orden " + id + " | " + vehiculo.getMatricula() + " | " + empleado.getNombre() + " | " + estado + " · límite " + plazo.limite();
    }
}
