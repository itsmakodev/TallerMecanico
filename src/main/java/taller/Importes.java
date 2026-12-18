package taller;

import java.util.Locale;

final class Importes {
    private static final Locale ESPAÑA = Locale.forLanguageTag("es-ES");

    private Importes() {
    }

    static long centimos(double valor) {
        return Math.round(validar(valor) * 100);
    }

    static double validar(double valor) {
        if (valor < 0) {
            throw new IllegalArgumentException("El importe no puede ser negativo.");
        }
        return redondear(valor);
    }

    static double redondear(double valor) {
        // Si dos double consecutivos distan medio céntimo o más, el redondeo pierde precisión.
        if (!Double.isFinite(valor) || Math.ulp(valor) >= 0.005) {
            throw new IllegalArgumentException("Importe fuera de rango para redondear a céntimos.");
        }

        // Comparar en euros evita que 1,005 * 100 se quede justo por debajo de 100,5.
        double absoluto = Math.abs(valor);
        double centimos = Math.floor(absoluto * 100);
        if (absoluto >= (centimos + 0.5) / 100) {
            centimos++;
        }
        if (centimos == 0) {
            return 0;
        }
        return valor < 0 ? -centimos / 100 : centimos / 100;
    }

    static String euros(double valor) {
        return String.format(ESPAÑA, "%.2f €", valor);
    }
}
