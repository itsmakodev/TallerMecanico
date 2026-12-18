package taller;

import java.time.LocalDate;

public abstract class DocumentoCobro implements java.io.Serializable {
    private final String clave;
    private final Cliente cliente;
    private final LocalDate emision;
    private final long base;
    private LocalDate fechaCobro;
    private Socio socioAlCobrar;
    private long canje;
    private boolean acreditado;

    DocumentoCobro(String clave, Cliente cliente, LocalDate emision, double importe) {
        this.clave = clave;
        this.cliente = cliente;
        this.emision = emision;
        this.base = Importes.centimos(importe);
    }

    void validarCobro(Socio socio, long descuento, LocalDate hoy) {
        if (fechaCobro != null) throw new IllegalStateException("Ya se ha cobrado el documento.");
        if (hoy.isBefore(emision)) throw new IllegalStateException("Fecha anterior a la emisión.");
        if (descuento > base) throw new IllegalArgumentException("El canje supera el importe pendiente.");
        if (socio != null && (cliente != socio.getCliente() || !socio.vigente(hoy))) {
            throw new IllegalStateException("El socio no es el titular vigente.");
        }
        if (descuento > 0 && (socio == null || descuento > Importes.centimos(socio.getSaldo()))) {
            throw new IllegalArgumentException("Saldo insuficiente.");
        }
    }

    void cobrar(Socio socio, long descuento, LocalDate hoy) {
        validarCobro(socio, descuento, hoy);
        if (descuento > 0) socio.anotar(clave, -descuento, hoy);
        socioAlCobrar = socio;
        canje = descuento;
        fechaCobro = hoy;
    }

    double acreditar(Socio socio, LocalDate hoy) {
        if (fechaCobro == null || hoy.isBefore(fechaCobro)) {
            throw new IllegalStateException("Falta un cobro válido.");
        }
        if (acreditado) throw new IllegalStateException("El documento ya generó saldo.");
        if (socio != socioAlCobrar || socio == null || !socio.vigente(hoy)) {
            throw new IllegalStateException("Se exige el mismo socio vigente al cobro y al registro.");
        }
        long abono = ((base - canje) * 15 + 50) / 100;
        if (abono > 0) socio.anotar(clave, abono, hoy);
        acreditado = true;
        return abono / 100.0;
    }

    public String getClave() { return clave; }
    public Cliente getCliente() { return cliente; }
    public LocalDate getFechaCobro() { return fechaCobro; }
    public double getBase() { return base / 100.0; }
    public double getCanje() { return canje / 100.0; }
    public double getImporte() { return (base - canje) / 100.0; }
    public boolean isAcreditado() { return acreditado; }

    public String resumen() {
        return clave + " · " + cliente.getDni() + " · base " + Importes.euros(getBase())
                + " · canje " + Importes.euros(getCanje()) + " · neto " + Importes.euros(getImporte())
                + (fechaCobro == null ? " · pendiente" : " · cobrado " + fechaCobro)
                + (acreditado ? " · fidelidad registrada" : "");
    }
}

