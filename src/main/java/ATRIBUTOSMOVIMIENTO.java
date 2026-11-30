import java.math.BigDecimal;
import java.time.LocalDate;

/** Movimiento de dinero. El importe es positivo; entrada indica su sentido. */
public class ATRIBUTOSMOVIMIENTO {
    private LocalDate fecha;
    private String tipo;
    private String concepto;
    private BigDecimal importe;
    private String referencia;
    private boolean entrada;

    public ATRIBUTOSMOVIMIENTO() {
        fecha = LocalDate.now();
        tipo = "";
        concepto = "";
        importe = BigDecimal.ZERO.setScale(2);
        referencia = "";
        entrada = false;
    }

    public ATRIBUTOSMOVIMIENTO(ATRIBUTOSMOVIMIENTO movimiento) {
        fecha = movimiento.getFecha();
        tipo = movimiento.getTipo();
        concepto = movimiento.getConcepto();
        importe = movimiento.getImporte();
        referencia = movimiento.getReferencia();
        entrada = movimiento.getEntrada();
    }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate x) { fecha = x; }
    public String getTipo() { return tipo; }
    public void setTipo(String x) { tipo = x; }
    public String getConcepto() { return concepto; }
    public void setConcepto(String x) { concepto = x; }
    public BigDecimal getImporte() { return importe; }
    public void setImporte(BigDecimal x) { importe = x; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String x) { referencia = x; }
    public boolean getEntrada() { return entrada; }
    public void setEntrada(boolean x) { entrada = x; }
}
