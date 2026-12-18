package taller;

public final class Pieza implements java.io.Serializable {
    private final String id;
    private final String nombre;
    private int cantidad;

    public Pieza(String id, String nombre, int cantidad) {
        this.id = DatosPersonales.texto(id, "referencia");
        this.nombre = DatosPersonales.texto(nombre, "nombre de la pieza");
        actualizarStock(cantidad);
    }

    int calcularFaltante(int necesarias) {
        if (necesarias <= 0) {
            throw new IllegalArgumentException("Indique una cantidad positiva.");
        }
        return Math.max(0, necesarias - cantidad);
    }

    public int getCantidad() {
        return cantidad;
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public void actualizarStock(int cantidad) {
        if (cantidad < 0) {
            throw new IllegalArgumentException("El stock no puede ser negativo.");
        }
        this.cantidad = cantidad;
    }

    @Override
    public String toString() {
        return id + " | " + nombre + " | Stock: " + cantidad;
    }
}
