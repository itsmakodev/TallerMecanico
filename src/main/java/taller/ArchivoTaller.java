package taller;

import java.io.*;
import java.nio.file.*;

public final class ArchivoTaller {
    private ArchivoTaller() {}

    public static Taller cargar(Path archivo) throws IOException, ClassNotFoundException {
        if (Files.notExists(archivo)) return DatosDemo.crearTaller();
        try (ObjectInputStream entrada = new ObjectInputStream(Files.newInputStream(archivo))) {
            entrada.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
                    "maxdepth=80;maxrefs=500000;maxbytes=32000000;maxarray=500000;"
                    + "taller.*;java.time.*;java.util.ArrayList;java.util.LinkedHashMap;java.util.HashMap;"
                    + "java.util.HashSet;java.util.Map$Entry;java.util.CollSer;java.util.ImmutableCollections$*;"
                    + "java.lang.Object;java.lang.Number;java.lang.Integer;java.lang.Enum;java.lang.String;!*"));
            if (entrada.readObject() instanceof Taller taller) return taller;
            throw new InvalidObjectException("El fichero no contiene un taller.");
        }
    }

    public static void guardar(Taller taller, Path archivo) throws IOException {
        Path temporal = Files.createTempFile(archivo.toAbsolutePath().getParent(), "taller-", ".tmp");
        try {
            try (ObjectOutputStream salida = new ObjectOutputStream(Files.newOutputStream(temporal))) {
                salida.writeObject(taller);
            }
            Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporal);
        }
    }
}

