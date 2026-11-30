import java.math.BigDecimal;

/** Un renglón de compra o venta. Guarda una copia del nombre y la categoría. */
public class ATRIBUTOSDETALLE {
    private String codigo;
    private String nombre;
    private String categoria;
    private int cantidad;
    private BigDecimal precio;

    public ATRIBUTOSDETALLE() {
        codigo = "";
        nombre = "";
        categoria = "";
        cantidad = 0;
        precio = BigDecimal.ZERO.setScale(2);
    }

    public ATRIBUTOSDETALLE(ATRIBUTOSDETALLE detalle) {
        codigo = detalle.getCodigo();
        nombre = detalle.getNombre();
        categoria = detalle.getCategoria();
        cantidad = detalle.getCantidad();
        precio = detalle.getPrecio();
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String x) { codigo = x; }
    public String getNombre() { return nombre; }
    public void setNombre(String x) { nombre = x; }
    public String getCategoria() { return categoria; }
    public void setCategoria(String x) { categoria = x; }
    public int getCantidad() { return cantidad; }
    public void setCantidad(int x) { cantidad = x; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal x) { precio = x; }
    public BigDecimal getImporte() { return precio.multiply(BigDecimal.valueOf(cantidad)); }
}
