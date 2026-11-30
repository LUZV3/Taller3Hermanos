import java.time.LocalDate;

/** Historial de entradas y salidas de mercancía. Cantidad siempre positiva. */
public class ATRIBUTOSINVENTARIO {
    private LocalDate fecha;
    private String codigo;
    private String tipo;
    private int cantidad;
    private int existencia;
    private String referencia;

    public ATRIBUTOSINVENTARIO() {
        fecha = LocalDate.now();
        codigo = "";
        tipo = "";
        cantidad = 0;
        existencia = 0;
        referencia = "";
    }

    public ATRIBUTOSINVENTARIO(ATRIBUTOSINVENTARIO movimiento) {
        fecha = movimiento.getFecha();
        codigo = movimiento.getCodigo();
        tipo = movimiento.getTipo();
        cantidad = movimiento.getCantidad();
        existencia = movimiento.getExistencia();
        referencia = movimiento.getReferencia();
    }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate x) { fecha = x; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String x) { codigo = x; }
    public String getTipo() { return tipo; }
    public void setTipo(String x) { tipo = x; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int x) { cantidad = x; }
    public int getExistencia() { return existencia; }
    public void setExistencia(int x) { existencia = x; }
    public String getReferencia() { return referencia; }
    public void setReferencia(String x) { referencia = x; }
}
