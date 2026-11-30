/** Datos encapsulados de un proveedor. */
public class ATRIBUTOSPROVEEDOR {
    private String codigo;
    private String nombre;
    private String telefono;
    private String direccion;
    private boolean activo;

    public ATRIBUTOSPROVEEDOR() {
        codigo = "";
        nombre = "";
        telefono = "";
        direccion = "";
        activo = true;
    }

    public ATRIBUTOSPROVEEDOR(ATRIBUTOSPROVEEDOR proveedor) {
        codigo = proveedor.getCodigo();
        nombre = proveedor.getNombre();
        telefono = proveedor.getTelefono();
        direccion = proveedor.getDireccion();
        activo = proveedor.getActivo();
    }

    public String getCodigo() { return codigo; }
    public void setCodigo(String x) { codigo = x; }
    public String getNombre() { return nombre; }
    public void setNombre(String x) { nombre = x; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String x) { telefono = x; }
    public String getDireccion() { return direccion; }
    public void setDireccion(String x) { direccion = x; }
    public boolean getActivo() { return activo; }
    public void setActivo(boolean x) { activo = x; }

    @Override
    public String toString() { return codigo + " - " + nombre; }
}
