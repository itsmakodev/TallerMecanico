import java.io.PrintWriter;
import org.junit.platform.launcher.core.LauncherDiscoveryRequestBuilder;
import org.junit.platform.launcher.core.LauncherFactory;
import org.junit.platform.launcher.listeners.SummaryGeneratingListener;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectPackage;

public class Pruebas {
    public static void main(String[] args) {
        var peticion = LauncherDiscoveryRequestBuilder.request().selectors(selectPackage("test")).build();
        var resumen = new SummaryGeneratingListener();
        LauncherFactory.create().execute(peticion, resumen);
        var salida = new PrintWriter(System.out, true);
        resumen.getSummary().printTo(salida);
        resumen.getSummary().printFailuresTo(salida);
        if (resumen.getSummary().getTotalFailureCount() != 0
                || resumen.getSummary().getTestsSucceededCount() == 0) System.exit(1);
    }
}
