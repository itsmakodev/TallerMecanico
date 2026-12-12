package taller;

import java.util.Locale;

/** Datos de identificación compartidos por clientes y personal del taller. */
public record DatosPersonales(String nombre, String apellido, String dni, String telefono, String direccion) {
    public DatosPersonales {
        nombre = texto(nombre, "nombre");
        apellido = texto(apellido, "apellido");
        dni = normalizarDni(dni);
        telefono = texto(telefono, "teléfono");
        direccion = texto(direccion, "dirección");
        if (!telefono.replaceAll("[ ()-]", "").matches("\\+?[0-9]{7,15}")) {
            throw new IllegalArgumentException("El teléfono debe contener entre 7 y 15 cifras.");
        }
    }

    static String texto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta el campo " + campo + ".");
        }
        return valor.strip();
    }

    static String clave(String valor, String campo) {
        return texto(valor, campo).toUpperCase(Locale.ROOT);
    }

    static String normalizarDni(String valor) {
        String dni = clave(valor, "DNI");
        if (!dni.matches("(?:[0-9]{8}|[XYZ][0-9]{7})[A-Z]")) {
            throw new IllegalArgumentException("Introduce el DNI o NIE con su letra, sin separadores.");
        }
        return dni;
    }
}
