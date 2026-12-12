package taller;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Un vehículo físico de la flota del taller. */
public final class Vehiculo_Cortesia {
    // Un alquiler puede afectar a varios vehículos. El mismo monitor protege toda la operación.
    static final Object MONITOR_FLOTA = new Object();

    private final String id;
    private final String marca;
    private final String modelo;
    private final String color;
    private final String matricula;
    private BigDecimal precioDias;
    private String estado = "disponible";

    public Vehiculo_Cortesia(String id, String marca, String modelo, String color,
                            String matricula, BigDecimal precioDias) {
        this.id = texto(id, "ID");
        this.marca = texto(marca, "marca");
        this.modelo = texto(modelo, "modelo");
        this.color = texto(color, "color");
        this.matricula = texto(matricula, "matrícula");
        setPrecioDias(precioDias);
    }

    private static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta " + campo + " del vehículo de cortesía.");
        }
        return valor.strip();
    }

    public String getId() { return id; }
    public String getMarca() { return marca; }
    public String getModelo() { return modelo; }
    public String getColor() { return color; }
    public String getMatricula() { return matricula; }

    public String getEstado() {
        synchronized (MONITOR_FLOTA) { return estado; }
    }

    public boolean estaDisponible() {
        synchronized (MONITOR_FLOTA) { return estado.equals("disponible"); }
    }

    public BigDecimal getPrecioDias() {
        synchronized (MONITOR_FLOTA) { return precioDias; }
    }

    public void setPrecioDias(BigDecimal precio) {
        if (precio == null || precio.signum() < 0) {
            throw new IllegalArgumentException("La tarifa diaria debe ser un importe no negativo.");
        }
        synchronized (MONITOR_FLOTA) { precioDias = precio.setScale(2, RoundingMode.HALF_UP); }
    }

    public void entrarEnMantenimiento() {
        synchronized (MONITOR_FLOTA) {
            if (!estaDisponible()) {
                throw new IllegalStateException("El vehículo debe estar disponible para entrar en mantenimiento.");
            }
            estado = "en mantenimiento";
        }
    }

    public void terminarMantenimiento() {
        synchronized (MONITOR_FLOTA) {
            if (!estado.equals("en mantenimiento")) {
                throw new IllegalStateException("El vehículo no está en mantenimiento.");
            }
            estado = "disponible";
        }
    }

    public void cambiarMantenimiento(boolean iniciar) {
        if (iniciar) {
            entrarEnMantenimiento();
        } else {
            terminarMantenimiento();
        }
    }

    void marcarAlquilado() {
        synchronized (MONITOR_FLOTA) {
            if (!estaDisponible()) {
                throw new IllegalStateException("El vehículo " + id + " no está disponible.");
            }
            estado = "alquilado";
        }
    }

    void marcarDevuelto() {
        synchronized (MONITOR_FLOTA) {
            if (!estado.equals("alquilado")) {
                throw new IllegalStateException("El vehículo " + id + " no está alquilado.");
            }
            estado = "disponible";
        }
    }

    @Override
    public String toString() {
        return id + " · " + marca + " " + modelo + " · " + color + " · " + matricula
                + " · " + getPrecioDias() + " €/día · " + getEstado();
    }
}
