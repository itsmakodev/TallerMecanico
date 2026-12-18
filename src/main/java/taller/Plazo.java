package taller;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

public record Plazo(int dias, LocalDate limite, Set<LocalDate> festivos) implements java.io.Serializable {
    static Plazo desde(LocalDate alta, boolean esSocio, Set<LocalDate> festivos) {
        int dias = esSocio ? 3 : 7;
        LocalDate limite = alta;
        for (int n = 0; n < dias;) {
            limite = limite.plusDays(1);
            if (habil(limite, festivos)) n++;
        }
        return new Plazo(dias, limite, Set.copyOf(festivos));
    }

    private static boolean habil(LocalDate dia, Set<LocalDate> festivos) {
        return dia.getDayOfWeek() != DayOfWeek.SATURDAY
                && dia.getDayOfWeek() != DayOfWeek.SUNDAY && !festivos.contains(dia);
    }

    public long retraso(LocalDate fin) {
        if (!fin.isAfter(limite)) return 0;
        long intervalo = fin.toEpochDay() - limite.toEpochDay();
        long diasLaborables = intervalo / 7 * 5;
        for (long i = 1; i <= intervalo % 7; i++) {
            if (habil(limite.plusDays(i), Set.of())) diasLaborables++;
        }
        return diasLaborables - festivos.stream().filter(f -> f.isAfter(limite)
                && !f.isAfter(fin) && habil(f, Set.of())).count();
    }

    public double compensacion(double coste, LocalDate fin) {
        long base = Importes.centimos(coste);
        long demora = Math.min(2L * dias, retraso(fin));
        // Redondeo al céntimo una sola vez, después de multiplicar por los días.
        return ((base * demora + dias) / (2L * dias)) / 100.0;
    }
}

