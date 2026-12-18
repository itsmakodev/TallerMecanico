package taller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Cliente extends Persona {
    private final Map<String, Vehiculo> vehiculos = new LinkedHashMap<>();

    public Cliente(DatosPersonales datos) {
        super(datos);
    }

    public Vehiculo registrarVehiculo(String marca, String modelo, String color, String matricula) {
        if (!isActivo()) {
            throw new IllegalStateException("El cliente está de baja.");
        }

        Vehiculo vehiculo = new Vehiculo(marca, modelo, color, matricula, this);
        if (vehiculos.putIfAbsent(vehiculo.getMatricula(), vehiculo) != null) {
            throw new IllegalArgumentException("La matrícula ya está registrada.");
        }
        return vehiculo;
    }

    public List<Vehiculo> getVehiculos() {
        return List.copyOf(vehiculos.values());
    }

    Vehiculo buscarVehiculo(String matricula) {
        return vehiculos.get(matricula);
    }
}
