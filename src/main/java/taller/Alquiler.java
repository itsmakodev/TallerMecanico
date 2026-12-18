package taller;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

public final class Alquiler implements java.io.Serializable {
    private final int id;
    private final Cliente cliente;
    private final int numDias;
    private final LocalDate fechaInicio;
    private final LocalDate fechaPrevista;
    private final List<LineaDeAlquiler> lineas = new ArrayList<>();
    private double precioBase;
    private double ajusteDevolucion;
    private LocalDate fechaDevolucion;
    private EstadoAlquiler estado = EstadoAlquiler.BORRADOR;

    public Alquiler(int id, Cliente cliente, int numDias, LocalDate fechaInicio) {
        if (id <= 0 || cliente == null || numDias <= 0 || fechaInicio == null) {
            throw new IllegalArgumentException("Se requieren ID positivo, cliente, duración positiva y fecha de inicio.");
        }
        if (!cliente.isActivo()) {
            throw new IllegalStateException("El cliente está de baja.");
        }
        this.id = id;
        this.cliente = cliente;
        this.numDias = numDias;
        this.fechaInicio = fechaInicio;
        try {
            fechaPrevista = fechaInicio.plusDays(numDias);
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("La fecha prevista queda fuera del calendario.", ex);
        }
    }

    public int getId() {
        return id;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public int getNumDias() {
        return numDias;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    public LocalDate getFechaPrevista() {
        return fechaPrevista;
    }

    public LocalDate getFechaDevolucion() {
        return fechaDevolucion;
    }

    public EstadoAlquiler getEstado() {
        return estado;
    }

    public List<LineaDeAlquiler> getLineas() {
        return List.copyOf(lineas);
    }

    public double getPrecioTotal() {
        return Importes.validar(precioBase + ajusteDevolucion);
    }

    public double getAjusteDevolucion() {
        return ajusteDevolucion;
    }

    public synchronized void añadirVehiculo(Vehiculo_Cortesia vehiculo) {
        exigirEstado(EstadoAlquiler.BORRADOR);
        if (vehiculo == null) {
            throw new IllegalArgumentException("Debe indicarse un vehículo de cortesía.");
        }
        if (!vehiculo.estaDisponible()) {
            throw new IllegalStateException("Vehículo no disponible: " + vehiculo.getId());
        }
        for (LineaDeAlquiler linea : lineas) {
            Vehiculo_Cortesia incluido = linea.getVehiculo();
            if (incluido.getId().equals(vehiculo.getId()) || incluido.getMatricula().equals(vehiculo.getMatricula())) {
                throw new IllegalArgumentException("El vehículo ya está incluido en el alquiler.");
            }
        }

        LineaDeAlquiler nueva = new LineaDeAlquiler(vehiculo);
        double tarifa = Importes.validar(tarifaDiariaTotal() + nueva.getTarifaDiaria());
        double total = Importes.validar(tarifa * numDias);
        lineas.add(nueva);
        precioBase = total;
    }

    public synchronized void confirmarAlquiler() {
        exigirEstado(EstadoAlquiler.BORRADOR);
        if (!cliente.isActivo()) {
            throw new IllegalStateException("El cliente ya no está activo.");
        }
        if (lineas.isEmpty()) {
            throw new IllegalStateException("Añada al menos un vehículo antes de confirmar el alquiler.");
        }

        // Dos borradores pueden compartir coches. Comprobar todos antes de reservar el primero.
        synchronized (Vehiculo_Cortesia.class) {
            comprobarFlota(EstadoVehiculoCortesia.DISPONIBLE);
            for (LineaDeAlquiler linea : lineas) {
                linea.getVehiculo().marcarAlquilado();
            }
            estado = EstadoAlquiler.ACTIVO;
        }
    }

    public double calcularAjuste(LocalDate fechaReal) {
        exigirEstado(EstadoAlquiler.ACTIVO);
        if (fechaReal == null || fechaReal.isBefore(fechaInicio)) {
            throw new IllegalArgumentException("La devolución debe producirse a partir de la fecha de inicio.");
        }

        long dias = ChronoUnit.DAYS.between(fechaPrevista, fechaReal);
        if (dias == 0) {
            return 0;
        }

        // Primero se valora el periodo en céntimos completos y después se aplica el 50 % o el doble.
        double importeDias = Importes.validar(Math.abs(dias) * tarifaDiariaTotal());
        double ajuste = dias < 0 ? -importeDias / 2 : importeDias * 2;
        return Importes.redondear(ajuste);
    }

    public synchronized void registrarDevolucion(LocalDate fechaReal) {
        double ajuste = calcularAjuste(fechaReal);
        Importes.validar(precioBase + ajuste);
        synchronized (Vehiculo_Cortesia.class) {
            comprobarFlota(EstadoVehiculoCortesia.ALQUILADO);
            for (LineaDeAlquiler linea : lineas) {
                linea.getVehiculo().marcarDevuelto();
            }
            fechaDevolucion = fechaReal;
            ajusteDevolucion = ajuste;
            estado = EstadoAlquiler.COMPLETADO;
        }
    }

    private void comprobarFlota(EstadoVehiculoCortesia esperado) {
        for (LineaDeAlquiler linea : lineas) {
            Vehiculo_Cortesia vehiculo = linea.getVehiculo();
            if (vehiculo.getEstado() != esperado) {
                throw new IllegalStateException("El vehículo " + vehiculo.getId() + " debe estar " + esperado + ".");
            }
        }
    }

    public String generarRecibo() {
        if (estado == EstadoAlquiler.BORRADOR) {
            throw new IllegalStateException("El recibo requiere un alquiler confirmado.");
        }
        return "Recibo de alquiler " + id + " · DNI " + cliente.getDni()
                + " · " + fechaInicio + " a " + fechaPrevista + " · " + numDias + " día(s)"
                + System.lineSeparator() + detalleLineas()
                + System.lineSeparator() + "Importe contratado: " + Importes.euros(precioBase);
    }

    public String generarResguardo() {
        exigirEstado(EstadoAlquiler.COMPLETADO);

        return "Resguardo de devolución " + id + " · DNI " + cliente.getDni()
                + " · fecha " + fechaDevolucion
                + System.lineSeparator() + detalleLineas()
                + System.lineSeparator() + "Base: " + Importes.euros(precioBase)
                + " · Ajuste: " + Importes.euros(ajusteDevolucion) + " · Total: " + Importes.euros(getPrecioTotal());
    }

    private String detalleLineas() {
        StringJoiner detalle = new StringJoiner(", ");
        for (LineaDeAlquiler linea : lineas) {
            detalle.add(linea.getVehiculo().getMatricula() + " (" + Importes.euros(linea.getTarifaDiaria()) + "/día)");
        }
        return detalle.toString();
    }

    private double tarifaDiariaTotal() {
        double total = 0;
        for (LineaDeAlquiler linea : lineas) {
            total += linea.getTarifaDiaria();
        }
        return Importes.validar(total);
    }

    private void exigirEstado(EstadoAlquiler esperado) {
        if (estado != esperado) {
            throw new IllegalStateException("El alquiler " + id + " debe estar en estado " + esperado + ".");
        }
    }

    @Override
    public String toString() {
        return "Alquiler " + id + " · " + cliente.getDni() + " · " + estado + " · " + Importes.euros(getPrecioTotal());
    }
}
