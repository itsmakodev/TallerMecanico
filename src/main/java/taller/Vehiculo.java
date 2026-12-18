package taller;

import java.util.Objects;

public final class Vehiculo implements java.io.Serializable {
    private final String marca;
    private final String modelo;
    private final String color;
    private final String matricula;
    private final Cliente cliente;

    Vehiculo(String marca, String modelo, String color, String matricula, Cliente cliente) {
        this.marca = DatosPersonales.texto(marca, "marca");
        this.modelo = DatosPersonales.texto(modelo, "modelo");
        this.color = DatosPersonales.texto(color, "color");
        this.matricula = normalizarMatricula(matricula);
        this.cliente = Objects.requireNonNull(cliente);
    }

    static String normalizarMatricula(String valor) {
        String clave = DatosPersonales.clave(valor, "matrícula").replace("-", "").replace(" ", "");
        if (!clave.matches("[A-Z0-9]{4,12}")) {
            throw new IllegalArgumentException("Matrícula no válida.");
        }
        return clave;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public String getMarca() {
        return marca;
    }

    public String getModelo() {
        return modelo;
    }

    public String getColor() {
        return color;
    }

    public String getMatricula() {
        return matricula;
    }

    public String getEstado() {
        return "averiado";
    }

    @Override
    public String toString() {
        return matricula + " · " + marca + " " + modelo + " · " + color;
    }
}
