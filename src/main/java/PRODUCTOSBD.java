import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;

/** Catálogo persistente. Conserva los get/set y las reglas del ejercicio original. */
public class PRODUCTOSBD extends METODOSPRODUCTO {
    private final ConexionBD conexion;

    public PRODUCTOSBD(ConexionBD conexion) {
        if (conexion == null) throw new IllegalArgumentException("Se necesita la conexión de datos.");
        this.conexion = conexion;
    }

    @Override
    public boolean alta(ATRIBUTOSPRODUCTO producto) {
        ATRIBUTOSPRODUCTO p = validarProducto(producto);
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                String sql = "INSERT INTO productos (codigo,nombre,medida,marca,categoria,condicion,precio,cantidad,stock_minimo,activo) VALUES (?,?,?,?,?,?,?,?,?,1)";
                try (PreparedStatement s = c.prepareStatement(sql)) {
                    s.setString(1,p.getCodigo()); s.setString(2,p.getNombre());
                    s.setString(3,p.getMedida()); s.setString(4,p.getMarca());
                    s.setString(5,p.getCategoria()); s.setString(6,p.getCondicion());
                    s.setBigDecimal(7,p.getPrecio()); s.setInt(8,p.getCantidad());
                    s.setInt(9,p.getStockMinimo()); s.executeUpdate();
                }
                if (p.getCantidad() > 0) {
                    try (PreparedStatement s = c.prepareStatement("INSERT INTO inventario (fecha,producto_codigo,tipo,cantidad,existencia,referencia,operacion_id) VALUES (?,?,'Entrada inicial',?,?,?,NULL)")) {
                        s.setDate(1,java.sql.Date.valueOf(LocalDate.now()));
                        s.setString(2,p.getCodigo()); s.setInt(3,p.getCantidad());
                        s.setInt(4,p.getCantidad()); s.setString(5,"Alta de producto"); s.executeUpdate();
                    }
                }
                c.commit(); return true;
            } catch (SQLException ex) {
                revertir(c,ex);
                if (duplicado(ex)) return false;
                throw error("registrar el producto",ex);
            } catch (RuntimeException ex) { revertir(c,ex); throw ex; }
        } catch (SQLException ex) { throw error("registrar el producto",ex); }
    }

    @Override
    public ATRIBUTOSPRODUCTO buscar(String codigo) { return buscar(codigo,false); }
    @Override
    public ATRIBUTOSPRODUCTO buscarIncluidoInactivo(String codigo) { return buscar(codigo,true); }

    private ATRIBUTOSPRODUCTO buscar(String codigo, boolean inactivo) {
        if (codigo == null) return null;
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement(
                "SELECT * FROM productos WHERE codigo=?" + (inactivo ? "" : " AND activo=1"))) {
            s.setString(1,codigo.trim());
            try (ResultSet r = s.executeQuery()) { return r.next() ? leer(r) : null; }
        } catch (SQLException ex) { throw error("buscar el producto",ex); }
    }

    @Override
    public boolean baja(String codigo) {
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement("UPDATE productos SET activo=0 WHERE codigo=? AND activo=1")) {
            s.setString(1,codigo == null ? "" : codigo.trim()); return s.executeUpdate() == 1;
        } catch (SQLException ex) { throw error("desactivar el producto",ex); }
    }

    @Override
    public boolean modificar(ATRIBUTOSPRODUCTO producto) {
        ATRIBUTOSPRODUCTO p = validarProducto(producto);
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                ATRIBUTOSPRODUCTO anterior = bloquear(c,p.getCodigo());
                if (anterior == null || !anterior.getActivo()) { c.rollback(); return false; }
                if (anterior.esServicio() != p.esServicio()) {
                    throw new IllegalArgumentException("Para cambiar entre producto y servicio, registra un código nuevo.");
                }
                if (anterior.getCantidad() != p.getCantidad()) throw new IllegalArgumentException("Las existencias se actualizan mediante compras y ventas. Vuelve a consultar el producto.");
                try (PreparedStatement s = c.prepareStatement("UPDATE productos SET nombre=?,medida=?,marca=?,categoria=?,condicion=?,precio=?,stock_minimo=? WHERE codigo=?")) {
                    s.setString(1,p.getNombre()); s.setString(2,p.getMedida()); s.setString(3,p.getMarca());
                    s.setString(4,p.getCategoria()); s.setString(5,p.getCondicion());
                    s.setBigDecimal(6,p.getPrecio()); s.setInt(7,p.getStockMinimo());
                    s.setString(8,anterior.getCodigo()); s.executeUpdate();
                }
                c.commit(); return true;
            } catch (SQLException ex) { revertir(c,ex); throw error("modificar el producto",ex); }
            catch (RuntimeException ex) { revertir(c,ex); throw ex; }
        } catch (SQLException ex) { throw error("modificar el producto",ex); }
    }

    @Override public ArrayList<ATRIBUTOSPRODUCTO> listar() { return listar(false); }
    @Override public ArrayList<ATRIBUTOSPRODUCTO> listarTodos() { return listar(true); }
    private ArrayList<ATRIBUTOSPRODUCTO> listar(boolean todos) {
        ArrayList<ATRIBUTOSPRODUCTO> lista = new ArrayList<>();
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement(
                "SELECT * FROM productos" + (todos ? "" : " WHERE activo=1") + " ORDER BY codigo"); ResultSet r = s.executeQuery()) {
            while (r.next()) lista.add(leer(r));
            return lista;
        } catch (SQLException ex) { throw error("consultar productos",ex); }
    }

    // Toda modificación de existencias se realiza dentro de la transacción del taller.
    @Override void establecerExistencia(String codigo, int cantidad) {
        throw new IllegalStateException("Las existencias de MySQL requieren una compra o venta confirmada.");
    }

    static ATRIBUTOSPRODUCTO bloquear(Connection c, String codigo) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT * FROM productos WHERE codigo=? FOR UPDATE")) {
            s.setString(1,codigo);
            try (ResultSet r = s.executeQuery()) { return r.next() ? leer(r) : null; }
        }
    }

    static ATRIBUTOSPRODUCTO leer(ResultSet r) throws SQLException {
        ATRIBUTOSPRODUCTO p = new ATRIBUTOSPRODUCTO();
        p.setCodigo(r.getString("codigo")); p.setNombre(r.getString("nombre"));
        p.setMedida(r.getString("medida")); p.setMarca(r.getString("marca"));
        p.setCategoria(r.getString("categoria")); p.setCondicion(r.getString("condicion"));
        p.setPrecio(r.getBigDecimal("precio")); p.setCantidad(r.getInt("cantidad"));
        p.setStockMinimo(r.getInt("stock_minimo")); p.setActivo(r.getBoolean("activo"));
        return p;
    }

    static ATRIBUTOSPRODUCTO validarProducto(ATRIBUTOSPRODUCTO producto) {
        // Reutiliza la validación del prototipo sin escribir ni cambiar sus registros.
        METODOSPRODUCTO validador = new METODOSPRODUCTO();
        validador.alta(producto);
        ATRIBUTOSPRODUCTO p = validador.buscar(producto.getCodigo());
        longitud(p.getCodigo(),40,"Código"); longitud(p.getNombre(),150,"Nombre");
        longitud(p.getMedida(),60,"Medida"); longitud(p.getMarca(),80,"Marca");
        precio(p.getPrecio()); return p;
    }

    static void longitud(String valor, int maximo, String campo) {
        if (valor != null && valor.length() > maximo) throw new IllegalArgumentException(campo + ": máximo " + maximo + " caracteres.");
    }
    static BigDecimal precio(BigDecimal valor) {
        BigDecimal v = dinero(valor);
        if (v.compareTo(new BigDecimal("9999999999.99")) > 0) throw new IllegalArgumentException("El precio supera el límite permitido.");
        return v;
    }
    static BigDecimal monto(BigDecimal valor) {
        BigDecimal v = dinero(valor);
        if (v.compareTo(new BigDecimal("999999999999.99")) > 0) throw new IllegalArgumentException("El total supera el límite permitido.");
        return v;
    }
    static boolean duplicado(SQLException ex) { return ex.getErrorCode() == 1062; }
    static IllegalStateException error(String accion, SQLException ex) {
        if (ex.getErrorCode() == 3819)
            return new IllegalStateException("MySQL rechazó una regla del catálogo. Para servicios, ejecuta ActualizarServicios.cmd y vuelve a intentar.",ex);
        return new IllegalStateException("No se pudo " + accion + " en MySQL. Comprueba la conexión y vuelve a intentarlo.",ex);
    }
    static void revertir(Connection c, Throwable causa) {
        try { c.rollback(); } catch (SQLException ex) { causa.addSuppressed(ex); }
    }
}
