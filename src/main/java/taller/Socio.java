package taller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class Socio implements java.io.Serializable {
    public static final double CUOTA = 40.0;
    public record Cuota(LocalDate inicio, LocalDate vencimiento, double importe)
            implements java.io.Serializable {}
    public record Movimiento(String documento, LocalDate fecha, double importe, double saldoFinal)
            implements java.io.Serializable {}

    private final int id;
    private final Cliente cliente;
    private final List<Cuota> cuotas = new ArrayList<>();
    private final List<Movimiento> movimientos = new ArrayList<>();
    private LocalDate baja;
    private long saldoCentimos;

    Socio(int id, Cliente cliente, LocalDate hoy) {
        this.id = id;
        this.cliente = cliente;
        renovar(hoy);
    }

    void renovar(LocalDate hoy) {
        if (!cuotas.isEmpty() && vigente(hoy)) {
            throw new IllegalStateException("El socio ya está vigente.");
        }
        cuotas.add(new Cuota(hoy, hoy.plusYears(1), CUOTA));
        baja = null;
    }

    void darBaja(LocalDate hoy) {
        if (!vigente(hoy)) throw new IllegalStateException("El socio no está vigente.");
        baja = hoy;
    }

    public boolean vigente(LocalDate hoy) {
        Cuota actual = cuotas.get(cuotas.size() - 1);
        return cliente.isActivo() && baja == null && !hoy.isBefore(actual.inicio())
                && hoy.isBefore(actual.vencimiento());
    }

    void anotar(String documento, long cantidad, LocalDate hoy) {
        if (!vigente(hoy)) throw new IllegalStateException("El socio no está vigente.");
        if (cantidad < -saldoCentimos) throw new IllegalArgumentException("Saldo insuficiente.");
        long resultado = Math.addExact(saldoCentimos, cantidad);
        Importes.validar(resultado / 100.0);
        movimientos.add(new Movimiento(documento, hoy, cantidad / 100.0, resultado / 100.0));
        saldoCentimos = resultado;
    }

    public int getId() { return id; }
    public Cliente getCliente() { return cliente; }
    public double getSaldo() { return saldoCentimos / 100.0; }
    public LocalDate getBaja() { return baja; }
    public LocalDate getVencimiento() { return cuotas.get(cuotas.size() - 1).vencimiento(); }
    public List<Cuota> getCuotas() { return List.copyOf(cuotas); }
    public List<Movimiento> getMovimientos() { return List.copyOf(movimientos); }

    @Override public String toString() {
        return "Socio " + id + " · " + cliente.getDni() + " · vence " + getVencimiento()
                + " · saldo " + Importes.euros(getSaldo());
    }
}

