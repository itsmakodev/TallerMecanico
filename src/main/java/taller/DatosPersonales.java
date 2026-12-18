package taller;

import java.util.Locale;

public record DatosPersonales(String nombre, String apellido, String dni, String telefono, String direccion) implements java.io.Serializable {
    private static final String LETRAS = "TRWAGMYFPDXBNJZSQVHLCKE";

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
        String documento = clave(valor, "DNI o NIE");
        if (!documento.matches("([0-9]{8}|[XYZ][0-9]{7})[A-Z]")) {
            throw new IllegalArgumentException("Introduce el DNI o NIE con su letra, sin separadores.");
        }

        String cifras = documento.substring(0, 8);
        int prefijo = "XYZ".indexOf(cifras.charAt(0));
        if (prefijo >= 0) {
            cifras = prefijo + cifras.substring(1);
        }

        int numero = Integer.parseInt(cifras);
        if (documento.charAt(8) != LETRAS.charAt(numero % 23)) {
            throw new IllegalArgumentException("La letra del DNI o NIE es incorrecta.");
        }
        return documento;
    }
}
