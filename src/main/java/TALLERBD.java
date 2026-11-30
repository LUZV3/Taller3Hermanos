import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Operaciones JDBC del taller. Cada compra/venta se confirma completa o se revierte. */
public class TALLERBD extends METODOSTALLER {
    private final PRODUCTOSBD catalogo;
    private final ConexionBD conexion;

    public TALLERBD(PRODUCTOSBD productos, ConexionBD conexion) {
        super(productos);
        if (conexion == null) throw new IllegalArgumentException("Se necesita la conexión de datos.");
        this.catalogo = productos; this.conexion = conexion;
    }

    @Override public boolean registrarProducto(ATRIBUTOSPRODUCTO producto) { return catalogo.alta(producto); }

    @Override
    public boolean altaProveedor(ATRIBUTOSPROVEEDOR proveedor) {
        ATRIBUTOSPROVEEDOR p = validarProveedor(proveedor);
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement(
                "INSERT INTO proveedores (codigo,nombre,telefono,direccion,activo) VALUES (?,?,?,?,1)")) {
            s.setString(1,p.getCodigo()); s.setString(2,p.getNombre());
            s.setString(3,p.getTelefono()); s.setString(4,p.getDireccion()); s.executeUpdate(); return true;
        } catch (SQLException ex) {
            if (PRODUCTOSBD.duplicado(ex)) return false;
            throw PRODUCTOSBD.error("registrar el proveedor",ex);
        }
    }
    @Override
    public boolean modificarProveedor(ATRIBUTOSPROVEEDOR proveedor) {
        ATRIBUTOSPROVEEDOR p = validarProveedor(proveedor);
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement(
                "UPDATE proveedores SET nombre=?,telefono=?,direccion=? WHERE codigo=? AND activo=1")) {
            s.setString(1,p.getNombre()); s.setString(2,p.getTelefono());
            s.setString(3,p.getDireccion()); s.setString(4,p.getCodigo()); return s.executeUpdate() > 0;
        } catch (SQLException ex) { throw PRODUCTOSBD.error("modificar el proveedor",ex); }
    }
    @Override
    public boolean bajaProveedor(String codigo) {
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement(
                "UPDATE proveedores SET activo=0 WHERE codigo=? AND activo=1")) {
            s.setString(1,codigo == null ? "" : codigo.trim()); return s.executeUpdate() > 0;
        } catch (SQLException ex) { throw PRODUCTOSBD.error("desactivar el proveedor",ex); }
    }
    @Override
    public ATRIBUTOSPROVEEDOR buscarProveedor(String codigo) {
        try (Connection c = conexion.abrir()) { return proveedor(c,codigo,false); }
        catch (SQLException ex) { throw PRODUCTOSBD.error("buscar el proveedor",ex); }
    }
    @Override
    public ArrayList<ATRIBUTOSPROVEEDOR> listarProveedores() {
        ArrayList<ATRIBUTOSPROVEEDOR> lista = new ArrayList<>();
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement(
                "SELECT * FROM proveedores WHERE activo=1 ORDER BY codigo"); ResultSet r = s.executeQuery()) {
            while (r.next()) lista.add(leerProveedor(r)); return lista;
        } catch (SQLException ex) { throw PRODUCTOSBD.error("consultar proveedores",ex); }
    }

    @Override
    public ATRIBUTOSOPERACION registrarCompra(LocalDate fecha, String codigoProveedor, ArrayList<ATRIBUTOSDETALLE> detalles) {
        return registrarOperacion(true,fecha,codigoProveedor,"",detalles);
    }
    @Override
    public ATRIBUTOSOPERACION registrarVenta(LocalDate fecha, String cliente, String responsable, ArrayList<ATRIBUTOSDETALLE> detalles) {
        return registrarOperacion(false,fecha,cliente,responsable,detalles);
    }

    private ATRIBUTOSOPERACION registrarOperacion(boolean compra, LocalDate fecha, String tercero,
            String responsable, ArrayList<ATRIBUTOSDETALLE> detalles) {
        validarFecha(fecha);
        String trabajador = compra ? "" : METODOSPRODUCTO.texto(responsable,"el trabajador responsable");
        PRODUCTOSBD.longitud(trabajador,160,"Trabajador");
        if (detalles == null || detalles.isEmpty()) throw new IllegalArgumentException("Agrega al menos un producto a la operación.");
        // Orden único de bloqueo para reducir interbloqueos entre compras y ventas.
        TreeMap<String, Integer> cantidades = new TreeMap<>();
        for (ATRIBUTOSDETALLE d : detalles) {
            if (d == null) throw new IllegalArgumentException("El renglón no contiene un producto válido.");
            String codigo = METODOSPRODUCTO.texto(d.getCodigo(),"el código de producto").toUpperCase(Locale.ROOT);
            if (d.getCantidad() <= 0) throw new IllegalArgumentException("La cantidad debe ser un entero mayor que cero.");
            PRODUCTOSBD.precio(d.getPrecio());
            long suma = (long) cantidades.getOrDefault(codigo,0) + d.getCantidad();
            if (suma > Integer.MAX_VALUE) throw new IllegalArgumentException("La cantidad del producto es demasiado grande.");
            cantidades.put(codigo,(int)suma);
        }
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                String proveedorCodigo = null;
                String nombreTercero;
                if (compra) {
                    ATRIBUTOSPROVEEDOR p = proveedor(c,tercero,true);
                    if (p == null) throw new IllegalArgumentException("Selecciona un proveedor activo.");
                    proveedorCodigo = p.getCodigo(); nombreTercero = p.getCodigo() + " - " + p.getNombre();
                } else {
                    nombreTercero = tercero == null || tercero.trim().isEmpty() ? "Público general" : tercero.trim();
                }
                PRODUCTOSBD.longitud(nombreTercero,220,"Cliente / proveedor");
                Map<String,ATRIBUTOSPRODUCTO> bloqueados = new LinkedHashMap<>();
                Map<String,ATRIBUTOSPRODUCTO> canonicos = new LinkedHashMap<>();
                Map<String,Integer> cantidadesCanonicas = new LinkedHashMap<>();
                for (Map.Entry<String,Integer> renglon : cantidades.entrySet()) {
                    ATRIBUTOSPRODUCTO p = PRODUCTOSBD.bloquear(c,renglon.getKey());
                    if (p == null || !p.getActivo()) throw new IllegalArgumentException("El producto " + renglon.getKey() + " no existe o está desactivado.");
                    // La intercalación de MySQL puede resolver dos textos distintos al mismo
                    // código (por ejemplo, con y sin acento). Se comparte el objeto real.
                    String codigoReal = p.getCodigo();
                    canonicos.putIfAbsent(codigoReal,p);
                    bloqueados.put(renglon.getKey(),canonicos.get(codigoReal));
                    long acumulada = (long)cantidadesCanonicas.getOrDefault(codigoReal,0) + renglon.getValue();
                    if (acumulada > Integer.MAX_VALUE) throw new IllegalArgumentException("La cantidad del producto es demasiado grande.");
                    cantidadesCanonicas.put(codigoReal,(int)acumulada);
                }
                // Validar el total solicitado de cada producto real, no cada alias por separado.
                for (Map.Entry<String,Integer> renglon : cantidadesCanonicas.entrySet()) {
                    ATRIBUTOSPRODUCTO p = canonicos.get(renglon.getKey());
                    if (p.esServicio()) {
                        if (compra) throw new IllegalArgumentException("Los servicios solo se agregan en Ventas.");
                        continue;
                    }
                    long posterior = (long)p.getCantidad() + (compra ? renglon.getValue() : -(long)renglon.getValue());
                    if (posterior < 0) throw new IllegalArgumentException("Existencias insuficientes de " + p.getCodigo() + ". Disponibles: " + p.getCantidad());
                    if (posterior > Integer.MAX_VALUE) throw new IllegalArgumentException("La existencia supera el límite permitido para " + p.getCodigo());
                }
                ArrayList<ATRIBUTOSDETALLE> copia = new ArrayList<>();
                BigDecimal total = BigDecimal.ZERO;
                for (ATRIBUTOSDETALLE d : detalles) {
                    ATRIBUTOSPRODUCTO p = bloqueados.get(d.getCodigo().trim().toUpperCase(Locale.ROOT));
                    ATRIBUTOSDETALLE v = new ATRIBUTOSDETALLE();
                    v.setCodigo(p.getCodigo()); v.setNombre(p.getNombre()); v.setCategoria(p.getCategoria());
                    v.setCantidad(d.getCantidad()); v.setPrecio(PRODUCTOSBD.precio(d.getPrecio()));
                    copia.add(v); total = total.add(v.getImporte());
                }
                total = PRODUCTOSBD.monto(total);
                String tipo = compra ? "Compra" : "Venta";
                long id;
                try (PreparedStatement s = c.prepareStatement("INSERT INTO operaciones (tipo,folio,fecha,proveedor_codigo,tercero,responsable,total) VALUES (?,NULL,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
                    s.setString(1,tipo); s.setDate(2,java.sql.Date.valueOf(fecha));
                    s.setString(3,proveedorCodigo); s.setString(4,nombreTercero);
                    s.setString(5,trabajador); s.setBigDecimal(6,total); s.executeUpdate(); id = idGenerado(s);
                }
                String folio = (compra ? "C-" : "V-") + String.format(Locale.ROOT,"%05d",id);
                try (PreparedStatement s = c.prepareStatement("UPDATE operaciones SET folio=? WHERE id=?")) {
                    s.setString(1,folio); s.setLong(2,id); s.executeUpdate();
                }
                for (ATRIBUTOSDETALLE d : copia) {
                    try (PreparedStatement s = c.prepareStatement("INSERT INTO detalles (operacion_id,producto_codigo,nombre,categoria,cantidad,precio) VALUES (?,?,?,?,?,?)")) {
                        s.setLong(1,id); s.setString(2,d.getCodigo()); s.setString(3,d.getNombre());
                        s.setString(4,d.getCategoria()); s.setInt(5,d.getCantidad()); s.setBigDecimal(6,d.getPrecio()); s.executeUpdate();
                    }
                    ATRIBUTOSPRODUCTO p = canonicos.get(d.getCodigo());
                    if (p.esServicio()) continue;
                    int posterior = p.getCantidad() + (compra ? d.getCantidad() : -d.getCantidad());
                    try (PreparedStatement s = c.prepareStatement("UPDATE productos SET cantidad=? WHERE codigo=?")) {
                        s.setInt(1,posterior); s.setString(2,p.getCodigo()); s.executeUpdate();
                    }
                    insertarInventario(c,fecha,p.getCodigo(),tipo,d.getCantidad(),posterior,folio,id);
                    p.setCantidad(posterior);
                }
                insertarCaja(c,fecha,compra ? "Pago de compra" : "Cobro de venta",
                        (compra ? "Compra recibida a " : "Venta a ") + nombreTercero,total,folio,!compra,id);
                ATRIBUTOSOPERACION o = new ATRIBUTOSOPERACION();
                o.setFolio(folio); o.setTipo(tipo); o.setFecha(fecha); o.setTercero(nombreTercero);
                o.setResponsable(trabajador); o.setDetalles(copia);
                c.commit(); return o;
            } catch (SQLException ex) { PRODUCTOSBD.revertir(c,ex); throw PRODUCTOSBD.error("confirmar la operación",ex); }
            catch (RuntimeException ex) { PRODUCTOSBD.revertir(c,ex); throw ex; }
        } catch (SQLException ex) { throw PRODUCTOSBD.error("confirmar la operación",ex); }
    }

    @Override
    public ATRIBUTOSMOVIMIENTO registrarMovimiento(LocalDate fecha, String tipo, String concepto, BigDecimal importe) {
        validarFecha(fecha);
        String descripcion = METODOSPRODUCTO.texto(concepto,"el concepto");
        PRODUCTOSBD.longitud(descripcion,255,"Concepto");
        BigDecimal monto = PRODUCTOSBD.monto(importe);
        String normalizado;
        if ("Gasto".equalsIgnoreCase(tipo)) normalizado = "Gasto";
        else if ("Otra entrada".equalsIgnoreCase(tipo)) normalizado = "Otra entrada";
        else if ("Otra salida".equalsIgnoreCase(tipo)) normalizado = "Otra salida";
        else throw new IllegalArgumentException("Selecciona Gasto, Otra entrada u Otra salida.");
        boolean entrada = normalizado.equals("Otra entrada");
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                long id = insertarCaja(c,fecha,normalizado,descripcion,monto,"",entrada,null);
                String referencia = "M-" + String.format(Locale.ROOT,"%05d",id);
                try (PreparedStatement s = c.prepareStatement("UPDATE caja SET referencia=? WHERE id=?")) {
                    s.setString(1,referencia); s.setLong(2,id); s.executeUpdate();
                }
                ATRIBUTOSMOVIMIENTO m = new ATRIBUTOSMOVIMIENTO();
                m.setFecha(fecha); m.setTipo(normalizado); m.setConcepto(descripcion);
                m.setImporte(monto); m.setReferencia(referencia); m.setEntrada(entrada);
                c.commit(); return m;
            } catch (SQLException ex) { PRODUCTOSBD.revertir(c,ex); throw PRODUCTOSBD.error("registrar el movimiento",ex); }
            catch (RuntimeException ex) { PRODUCTOSBD.revertir(c,ex); throw ex; }
        } catch (SQLException ex) { throw PRODUCTOSBD.error("registrar el movimiento",ex); }
    }

    @Override public ArrayList<ATRIBUTOSOPERACION> listarCompras() { return listarOperaciones("Compra"); }
    @Override public ArrayList<ATRIBUTOSOPERACION> listarVentas() { return listarOperaciones("Venta"); }
    private ArrayList<ATRIBUTOSOPERACION> listarOperaciones(String tipo) {
        ArrayList<ATRIBUTOSOPERACION> lista = new ArrayList<>();
        // Una sola consulta evita abrir una conexión adicional por renglón.
        String sql = "SELECT o.id AS oid,o.folio,o.tipo,o.fecha,o.tercero,o.responsable,d.producto_codigo,d.nombre,d.categoria,d.cantidad,d.precio FROM operaciones o JOIN detalles d ON d.operacion_id=o.id WHERE o.tipo=? ORDER BY o.id,d.id";
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement(sql)) {
            s.setString(1,tipo);
            try (ResultSet r = s.executeQuery()) {
                long anterior = -1; ATRIBUTOSOPERACION o = null;
                ArrayList<ATRIBUTOSDETALLE> detalles = new ArrayList<>();
                while (r.next()) {
                    long id = r.getLong("oid");
                    if (id != anterior) {
                        if (o != null) { o.setDetalles(detalles); lista.add(o); }
                        o = new ATRIBUTOSOPERACION(); detalles = new ArrayList<>();
                        o.setFolio(r.getString("folio")); o.setTipo(r.getString("tipo"));
                        o.setFecha(r.getDate("fecha").toLocalDate()); o.setTercero(r.getString("tercero"));
                        o.setResponsable(r.getString("responsable")); anterior = id;
                    }
                    ATRIBUTOSDETALLE d = new ATRIBUTOSDETALLE(); d.setCodigo(r.getString("producto_codigo"));
                    d.setNombre(r.getString("nombre")); d.setCategoria(r.getString("categoria"));
                    d.setCantidad(r.getInt("cantidad")); d.setPrecio(r.getBigDecimal("precio")); detalles.add(d);
                }
                if (o != null) { o.setDetalles(detalles); lista.add(o); }
            }
            return lista;
        } catch (SQLException ex) { throw PRODUCTOSBD.error("consultar operaciones",ex); }
    }
    @Override
    public ArrayList<ATRIBUTOSMOVIMIENTO> listarCaja() {
        ArrayList<ATRIBUTOSMOVIMIENTO> lista = new ArrayList<>();
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement("SELECT fecha,tipo,concepto,importe,referencia,entrada FROM caja ORDER BY id"); ResultSet r = s.executeQuery()) {
            while (r.next()) {
                ATRIBUTOSMOVIMIENTO m = new ATRIBUTOSMOVIMIENTO(); m.setFecha(r.getDate("fecha").toLocalDate());
                m.setTipo(r.getString("tipo")); m.setConcepto(r.getString("concepto"));
                m.setImporte(r.getBigDecimal("importe")); m.setReferencia(r.getString("referencia")); m.setEntrada(r.getBoolean("entrada")); lista.add(m);
            }
            return lista;
        } catch (SQLException ex) { throw PRODUCTOSBD.error("consultar caja",ex); }
    }
    @Override
    public ArrayList<ATRIBUTOSINVENTARIO> listarInventario() {
        ArrayList<ATRIBUTOSINVENTARIO> lista = new ArrayList<>();
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement("SELECT fecha,producto_codigo,tipo,cantidad,existencia,referencia FROM inventario ORDER BY id"); ResultSet r = s.executeQuery()) {
            while (r.next()) {
                ATRIBUTOSINVENTARIO m = new ATRIBUTOSINVENTARIO(); m.setFecha(r.getDate("fecha").toLocalDate());
                m.setCodigo(r.getString("producto_codigo")); m.setTipo(r.getString("tipo"));
                m.setCantidad(r.getInt("cantidad")); m.setExistencia(r.getInt("existencia")); m.setReferencia(r.getString("referencia")); lista.add(m);
            }
            return lista;
        } catch (SQLException ex) { throw PRODUCTOSBD.error("consultar inventario",ex); }
    }

    private static ATRIBUTOSPROVEEDOR validarProveedor(ATRIBUTOSPROVEEDOR original) {
        if (original == null) throw new IllegalArgumentException("Ingresa los datos del proveedor.");
        ATRIBUTOSPROVEEDOR p = new ATRIBUTOSPROVEEDOR(original);
        p.setCodigo(METODOSPRODUCTO.texto(p.getCodigo(),"el código de proveedor").toUpperCase(Locale.ROOT));
        p.setNombre(METODOSPRODUCTO.texto(p.getNombre(),"el nombre del proveedor"));
        p.setTelefono(p.getTelefono() == null ? "" : p.getTelefono().trim());
        p.setDireccion(p.getDireccion() == null ? "" : p.getDireccion().trim());
        PRODUCTOSBD.longitud(p.getCodigo(),40,"Código"); PRODUCTOSBD.longitud(p.getNombre(),160,"Nombre");
        PRODUCTOSBD.longitud(p.getTelefono(),40,"Teléfono"); PRODUCTOSBD.longitud(p.getDireccion(),255,"Dirección"); return p;
    }
    private static ATRIBUTOSPROVEEDOR proveedor(Connection c, String codigo, boolean bloqueo) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("SELECT * FROM proveedores WHERE codigo=? AND activo=1" + (bloqueo ? " FOR UPDATE" : ""))) {
            s.setString(1,codigo == null ? "" : codigo.trim());
            try (ResultSet r = s.executeQuery()) { return r.next() ? leerProveedor(r) : null; }
        }
    }
    private static ATRIBUTOSPROVEEDOR leerProveedor(ResultSet r) throws SQLException {
        ATRIBUTOSPROVEEDOR p = new ATRIBUTOSPROVEEDOR();
        p.setCodigo(r.getString("codigo")); p.setNombre(r.getString("nombre"));
        p.setTelefono(r.getString("telefono")); p.setDireccion(r.getString("direccion")); p.setActivo(r.getBoolean("activo")); return p;
    }
    private static void validarFecha(LocalDate fecha) {
        if (fecha == null || fecha.isAfter(LocalDate.now())) throw new IllegalArgumentException("Ingresa una fecha válida que no sea posterior a hoy.");
    }
    private static long idGenerado(PreparedStatement s) throws SQLException {
        try (ResultSet r = s.getGeneratedKeys()) {
            if (!r.next()) throw new SQLException("No se obtuvo el identificador generado.");
            return r.getLong(1);
        }
    }
    private static long insertarCaja(Connection c, LocalDate fecha, String tipo, String concepto,
            BigDecimal importe, String referencia, boolean entrada, Long operacion) throws SQLException {
        PRODUCTOSBD.longitud(concepto,255,"Concepto");
        try (PreparedStatement s = c.prepareStatement("INSERT INTO caja (fecha,tipo,concepto,importe,referencia,entrada,operacion_id) VALUES (?,?,?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)) {
            s.setDate(1,java.sql.Date.valueOf(fecha)); s.setString(2,tipo); s.setString(3,concepto);
            s.setBigDecimal(4,importe); s.setString(5,referencia); s.setBoolean(6,entrada);
            if (operacion == null) s.setNull(7,java.sql.Types.BIGINT); else s.setLong(7,operacion);
            s.executeUpdate(); return idGenerado(s);
        }
    }
    private static void insertarInventario(Connection c, LocalDate fecha, String codigo, String tipo,
            int cantidad, int existencia, String referencia, long operacion) throws SQLException {
        try (PreparedStatement s = c.prepareStatement("INSERT INTO inventario (fecha,producto_codigo,tipo,cantidad,existencia,referencia,operacion_id) VALUES (?,?,?,?,?,?,?)")) {
            s.setDate(1,java.sql.Date.valueOf(fecha)); s.setString(2,codigo); s.setString(3,tipo);
            s.setInt(4,cantidad); s.setInt(5,existencia); s.setString(6,referencia); s.setLong(7,operacion); s.executeUpdate();
        }
    }
}
