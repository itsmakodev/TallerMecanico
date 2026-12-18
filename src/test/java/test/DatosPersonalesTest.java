package test;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import taller.Cliente;
import taller.Controlador;
import taller.DatosDemo;
import taller.DatosPersonales;
import taller.Taller;

import static org.junit.jupiter.api.Assertions.*;

class DatosPersonalesTest {
    private DatosPersonales datos(String documento) {
        return new DatosPersonales("Ana", "López", documento, "+34 600-123-456", "Calle Sur 1");
    }

    @ParameterizedTest
    @CsvSource({
            "'  12345678z ', 12345678Z",
            "00000000T, 00000000T",
            "00000001r, 00000001R",
            "' x1234567l ', X1234567L",
            "y1234567x, Y1234567X",
            "Z1234567R, Z1234567R",
            "x0000000t, X0000000T"
    })
    void normalizaSinPerderCerosNiElPrefijo(String entrada, String esperado) {
        assertEquals(esperado, datos(entrada).dni());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "12345678A", "12345678", "1234567Z", "123456789Z",
            "12 345678Z", "12345678-Z", "X1234567A", "Y1234567L", "Z1234567X",
            "W1234567L", "X12345678Z", "Y123456R", "ABCDEFGHI", "123456789"})
    void rechazaErroresDeFormatoYDeLetra(String documento) {
        assertThrows(IllegalArgumentException.class, () -> datos(documento));
    }

    @Test
    void elNieNormalizadoSirveParaBuscarYParaDetectarDuplicados() {
        Taller taller = DatosDemo.crearTaller();
        Cliente cliente = taller.crearCliente(datos("  x1234567l "));
        assertSame(cliente, taller.obtenerCliente("X1234567L"));
        assertThrows(IllegalArgumentException.class, () -> taller.crearCliente(datos("X1234567L")));
        assertEquals(2, taller.clientesActivos().size());
    }

    @Test
    void unDocumentoIncorrectoAnulaElAltaAnterior() {
        Controlador controlador = new Controlador(DatosDemo.crearTaller());
        controlador.IDCliente("Ana", "López", "Y1234567X", "600000001", "Calle 1");
        assertThrows(IllegalArgumentException.class, () ->
                controlador.IDCliente("Ana", "López", "Y1234567L", "600000001", "Calle 1"));
        assertThrows(IllegalStateException.class, controlador::confirmarAlta);
        assertEquals(1, controlador.clientesActivos().size());
    }
}
