package taller;

/** Referencia del inventario y existencias reales disponibles. */
public final class Pieza {
    private final String id;
    private final String nombre;
    private int cantidad;

    public Pieza(String id, String nombre, int cantidad) {
        if (id == null || id.isBlank() || nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("La pieza necesita identificador y nombre.");
        }
        this.id = id.strip();
        this.nombre = nombre.strip();
        actualizarStock(cantidad);
    }

    public int getCantidad() { return cantidad; }
    public String getId() { return id; }
    public String getNombre() { return nombre; }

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
