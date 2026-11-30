import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;

/** Encabezado y renglones de una compra recibida o una venta confirmada. */
public class ATRIBUTOSOPERACION {
    private String folio;
    private String tipo;
    private LocalDate fecha;
    private String tercero;
    private String responsable;
    private ArrayList<ATRIBUTOSDETALLE> detalles;

    public ATRIBUTOSOPERACION() {
        folio = "";
        tipo = "";
        fecha = LocalDate.now();
        tercero = "";
        responsable = "";
        detalles = new ArrayList<>();
    }

    public ATRIBUTOSOPERACION(ATRIBUTOSOPERACION operacion) {
        folio = operacion.getFolio();
        tipo = operacion.getTipo();
        fecha = operacion.getFecha();
        tercero = operacion.getTercero();
        responsable = operacion.getResponsable();
        setDetalles(operacion.getDetalles());
    }

    public String getFolio() { return folio; }
    public void setFolio(String x) { folio = x; }
    public String getTipo() { return tipo; }
    public void setTipo(String x) { tipo = x; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate x) { fecha = x; }
    public String getTercero() { return tercero; }
    public void setTercero(String x) { tercero = x; }
    public String getResponsable() { return responsable; }
    public void setResponsable(String x) { responsable = x; }

    public ArrayList<ATRIBUTOSDETALLE> getDetalles() {
        ArrayList<ATRIBUTOSDETALLE> copia = new ArrayList<>();
        for (ATRIBUTOSDETALLE detalle : detalles) {
            copia.add(new ATRIBUTOSDETALLE(detalle));
        }
        return copia;
    }

    public void setDetalles(ArrayList<ATRIBUTOSDETALLE> x) {
        detalles = new ArrayList<>();
        for (ATRIBUTOSDETALLE detalle : x) {
            detalles.add(new ATRIBUTOSDETALLE(detalle));
        }
    }

    public BigDecimal getTotal() {
        BigDecimal total = BigDecimal.ZERO.setScale(2);
        for (ATRIBUTOSDETALLE detalle : detalles) {
            total = total.add(detalle.getImporte());
        }
        return total;
    }
}
