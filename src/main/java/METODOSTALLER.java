import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Coordina las operaciones del taller durante una sesión.
 * No lee ni escribe archivos y no establece conexiones a una base de datos.
 */
public class METODOSTALLER {
    private final METODOSPRODUCTO productos;
    private final ArrayList<ATRIBUTOSPROVEEDOR> proveedores;
    private final ArrayList<ATRIBUTOSOPERACION> compras;
    private final ArrayList<ATRIBUTOSOPERACION> ventas;
    private final ArrayList<ATRIBUTOSMOVIMIENTO> caja;
    private final ArrayList<ATRIBUTOSINVENTARIO> inventario;
    private int siguienteCompra;
    private int siguienteVenta;
    private int siguienteMovimiento;

    public METODOSTALLER(METODOSPRODUCTO catalogo) {
        if (catalogo == null) {
            throw new IllegalArgumentException("Se necesita un catálogo de productos.");
        }
        productos = catalogo;
        proveedores = new ArrayList<>();
        compras = new ArrayList<>();
        ventas = new ArrayList<>();
        caja = new ArrayList<>();
        inventario = new ArrayList<>();
        siguienteCompra = 1;
        siguienteVenta = 1;
        siguienteMovimiento = 1;
    }

    public boolean registrarProducto(ATRIBUTOSPRODUCTO producto) {
        if (!productos.alta(producto)) {
            return false;
        }
        ATRIBUTOSPRODUCTO registrado = productos.buscar(producto.getCodigo());
        if (registrado.getCantidad() > 0) {
            inventario.add(movimientoInventario(LocalDate.now(), registrado.getCodigo(),
                    "Entrada inicial", registrado.getCantidad(), registrado.getCantidad(), "Alta de producto"));
        }
        return true;
    }

    public boolean altaProveedor(ATRIBUTOSPROVEEDOR proveedor) {
        ATRIBUTOSPROVEEDOR copia = validarProveedor(proveedor);
        if (proveedorInterno(copia.getCodigo()) != null) {
            return false;
        }
        copia.setActivo(true);
        proveedores.add(copia);
        return true;
    }

    public boolean modificarProveedor(ATRIBUTOSPROVEEDOR proveedor) {
        ATRIBUTOSPROVEEDOR copia = validarProveedor(proveedor);
        ATRIBUTOSPROVEEDOR anterior = proveedorInterno(copia.getCodigo());
        if (anterior == null || !anterior.getActivo()) {
            return false;
        }
        copia.setActivo(true);
        proveedores.set(proveedores.indexOf(anterior), copia);
        return true;
    }

    public boolean bajaProveedor(String codigo) {
        ATRIBUTOSPROVEEDOR proveedor = proveedorInterno(codigo);
        if (proveedor == null || !proveedor.getActivo()) {
            return false;
        }
        proveedor.setActivo(false);
        return true;
    }

    public ATRIBUTOSPROVEEDOR buscarProveedor(String codigo) {
        ATRIBUTOSPROVEEDOR proveedor = proveedorInterno(codigo);
        return proveedor == null || !proveedor.getActivo() ? null : new ATRIBUTOSPROVEEDOR(proveedor);
    }

    public ArrayList<ATRIBUTOSPROVEEDOR> listarProveedores() {
        ArrayList<ATRIBUTOSPROVEEDOR> copia = new ArrayList<>();
        for (ATRIBUTOSPROVEEDOR proveedor : proveedores) {
            if (proveedor.getActivo()) {
                copia.add(new ATRIBUTOSPROVEEDOR(proveedor));
            }
        }
        return copia;
    }

    // La compra se registra solamente cuando la mercancía ya fue recibida.
    public ATRIBUTOSOPERACION registrarCompra(LocalDate fecha, String codigoProveedor,
            ArrayList<ATRIBUTOSDETALLE> detalles) {
        validarFecha(fecha);
        ATRIBUTOSPROVEEDOR proveedor = buscarProveedor(codigoProveedor);
        if (proveedor == null) {
            throw new IllegalArgumentException("Seleccione un proveedor activo.");
        }
        ArrayList<ATRIBUTOSDETALLE> renglones = validarDetalles(detalles);
        Map<String, Integer> cantidades = sumarCantidades(renglones);
        // Validar todos los renglones antes de cambiar cualquier existencia.
        for (Map.Entry<String, Integer> renglon : cantidades.entrySet()) {
            ATRIBUTOSPRODUCTO producto = productos.buscar(renglon.getKey());
            if (producto.esServicio()) throw new IllegalArgumentException("Los servicios solo se agregan en Ventas.");
            if ((long) producto.getCantidad() + renglon.getValue() > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("La cantidad de " + producto.getCodigo() + " es demasiado grande.");
            }
        }
        ATRIBUTOSOPERACION compra = operacion("C-" + String.format(Locale.ROOT, "%05d", siguienteCompra),
                "Compra", fecha, proveedor.getCodigo() + " - " + proveedor.getNombre(), "", renglones);
        aplicarInventario(compra, true);
        compras.add(compra);
        caja.add(movimientoCaja(fecha, "Pago de compra", "Compra recibida a " + proveedor.getNombre(),
                compra.getTotal(), compra.getFolio(), false));
        siguienteCompra++;
        return new ATRIBUTOSOPERACION(compra);
    }

    // Las ventas de esta versión se consideran cobradas al confirmar.
    public ATRIBUTOSOPERACION registrarVenta(LocalDate fecha, String cliente, String responsable,
            ArrayList<ATRIBUTOSDETALLE> detalles) {
        validarFecha(fecha);
        String trabajador = METODOSPRODUCTO.texto(responsable, "el trabajador responsable");
        ArrayList<ATRIBUTOSDETALLE> renglones = validarDetalles(detalles);
        Map<String, Integer> cantidades = sumarCantidades(renglones);
        for (Map.Entry<String, Integer> renglon : cantidades.entrySet()) {
            ATRIBUTOSPRODUCTO producto = productos.buscar(renglon.getKey());
            if (!producto.esServicio() && renglon.getValue() > producto.getCantidad()) {
                throw new IllegalArgumentException("Existencias insuficientes de " + producto.getCodigo()
                        + ". Disponibles: " + producto.getCantidad() + ".");
            }
        }
        String nombreCliente = cliente == null || cliente.trim().isEmpty() ? "Público general" : cliente.trim();
        ATRIBUTOSOPERACION venta = operacion("V-" + String.format(Locale.ROOT, "%05d", siguienteVenta),
                "Venta", fecha, nombreCliente, trabajador, renglones);
        aplicarInventario(venta, false);
        ventas.add(venta);
        caja.add(movimientoCaja(fecha, "Cobro de venta", "Venta a " + nombreCliente,
                venta.getTotal(), venta.getFolio(), true));
        siguienteVenta++;
        return new ATRIBUTOSOPERACION(venta);
    }

    public ATRIBUTOSMOVIMIENTO registrarMovimiento(LocalDate fecha, String tipo,
            String concepto, BigDecimal importe) {
        validarFecha(fecha);
        String descripcion = METODOSPRODUCTO.texto(concepto, "el concepto");
        BigDecimal monto = METODOSPRODUCTO.dinero(importe);
        String tipoValido;
        if ("Gasto".equalsIgnoreCase(tipo)) {
            tipoValido = "Gasto";
        } else if ("Otra entrada".equalsIgnoreCase(tipo)) {
            tipoValido = "Otra entrada";
        } else if ("Otra salida".equalsIgnoreCase(tipo)) {
            tipoValido = "Otra salida";
        } else {
            throw new IllegalArgumentException("Seleccione Gasto, Otra entrada u Otra salida.");
        }
        ATRIBUTOSMOVIMIENTO movimiento = movimientoCaja(fecha, tipoValido, descripcion, monto,
                "M-" + String.format(Locale.ROOT, "%05d", siguienteMovimiento), tipoValido.equals("Otra entrada"));
        caja.add(movimiento);
        siguienteMovimiento++;
        return new ATRIBUTOSMOVIMIENTO(movimiento);
    }

    public ArrayList<ATRIBUTOSOPERACION> listarCompras() { return copiarOperaciones(compras); }
    public ArrayList<ATRIBUTOSOPERACION> listarVentas() { return copiarOperaciones(ventas); }

    public ArrayList<ATRIBUTOSMOVIMIENTO> listarCaja() {
        ArrayList<ATRIBUTOSMOVIMIENTO> copia = new ArrayList<>();
        for (ATRIBUTOSMOVIMIENTO movimiento : caja) {
            copia.add(new ATRIBUTOSMOVIMIENTO(movimiento));
        }
        return copia;
    }

    public ArrayList<ATRIBUTOSINVENTARIO> listarInventario() {
        ArrayList<ATRIBUTOSINVENTARIO> copia = new ArrayList<>();
        for (ATRIBUTOSINVENTARIO movimiento : inventario) {
            copia.add(new ATRIBUTOSINVENTARIO(movimiento));
        }
        return copia;
    }

    private ATRIBUTOSPROVEEDOR proveedorInterno(String codigo) {
        if (codigo != null) {
            for (ATRIBUTOSPROVEEDOR proveedor : proveedores) {
                if (proveedor.getCodigo().equalsIgnoreCase(codigo.trim())) {
                    return proveedor;
                }
            }
        }
        return null;
    }

    private ATRIBUTOSPROVEEDOR validarProveedor(ATRIBUTOSPROVEEDOR proveedor) {
        if (proveedor == null) {
            throw new IllegalArgumentException("Ingrese los datos del proveedor.");
        }
        ATRIBUTOSPROVEEDOR copia = new ATRIBUTOSPROVEEDOR(proveedor);
        copia.setCodigo(METODOSPRODUCTO.texto(proveedor.getCodigo(), "el código del proveedor").toUpperCase(Locale.ROOT));
        copia.setNombre(METODOSPRODUCTO.texto(proveedor.getNombre(), "el nombre del proveedor"));
        copia.setTelefono(proveedor.getTelefono() == null ? "" : proveedor.getTelefono().trim());
        copia.setDireccion(proveedor.getDireccion() == null ? "" : proveedor.getDireccion().trim());
        return copia;
    }

    private void validarFecha(LocalDate fecha) {
        if (fecha == null) {
            throw new IllegalArgumentException("Ingrese una fecha válida.");
        }
        if (fecha.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha no puede ser posterior al día de hoy.");
        }
    }

    private ArrayList<ATRIBUTOSDETALLE> validarDetalles(ArrayList<ATRIBUTOSDETALLE> detalles) {
        if (detalles == null || detalles.isEmpty()) {
            throw new IllegalArgumentException("Agregue al menos un producto a la operación.");
        }
        ArrayList<ATRIBUTOSDETALLE> copia = new ArrayList<>();
        for (ATRIBUTOSDETALLE detalle : detalles) {
            if (detalle == null) {
                throw new IllegalArgumentException("El renglón no contiene un producto válido.");
            }
            ATRIBUTOSPRODUCTO producto = productos.buscar(detalle.getCodigo());
            if (producto == null) {
                throw new IllegalArgumentException("El producto " + detalle.getCodigo() + " no existe o está desactivado.");
            }
            if (detalle.getCantidad() <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser un entero mayor que cero.");
            }
            ATRIBUTOSDETALLE renglon = new ATRIBUTOSDETALLE(detalle);
            renglon.setCodigo(producto.getCodigo());
            renglon.setNombre(producto.getNombre());
            renglon.setCategoria(producto.getCategoria());
            renglon.setPrecio(METODOSPRODUCTO.dinero(detalle.getPrecio()));
            copia.add(renglon);
        }
        return copia;
    }

    private Map<String, Integer> sumarCantidades(ArrayList<ATRIBUTOSDETALLE> detalles) {
        Map<String, Integer> cantidades = new LinkedHashMap<>();
        for (ATRIBUTOSDETALLE detalle : detalles) {
            int anterior = cantidades.getOrDefault(detalle.getCodigo(), 0);
            if ((long) anterior + detalle.getCantidad() > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("La cantidad del producto es demasiado grande.");
            }
            cantidades.put(detalle.getCodigo(), anterior + detalle.getCantidad());
        }
        return cantidades;
    }

    private ATRIBUTOSOPERACION operacion(String folio, String tipo, LocalDate fecha,
            String tercero, String responsable, ArrayList<ATRIBUTOSDETALLE> detalles) {
        ATRIBUTOSOPERACION operacion = new ATRIBUTOSOPERACION();
        operacion.setFolio(folio);
        operacion.setTipo(tipo);
        operacion.setFecha(fecha);
        operacion.setTercero(tercero);
        operacion.setResponsable(responsable);
        operacion.setDetalles(detalles);
        return operacion;
    }

    private void aplicarInventario(ATRIBUTOSOPERACION operacion, boolean entrada) {
        for (ATRIBUTOSDETALLE detalle : operacion.getDetalles()) {
            ATRIBUTOSPRODUCTO producto = productos.buscar(detalle.getCodigo());
            if (producto.esServicio()) continue;
            int existencia = producto.getCantidad() + (entrada ? detalle.getCantidad() : -detalle.getCantidad());
            productos.establecerExistencia(producto.getCodigo(), existencia);
            inventario.add(movimientoInventario(operacion.getFecha(), producto.getCodigo(),
                    operacion.getTipo(), detalle.getCantidad(), existencia, operacion.getFolio()));
        }
    }

    private ATRIBUTOSINVENTARIO movimientoInventario(LocalDate fecha, String codigo, String tipo,
            int cantidad, int existencia, String referencia) {
        ATRIBUTOSINVENTARIO movimiento = new ATRIBUTOSINVENTARIO();
        movimiento.setFecha(fecha);
        movimiento.setCodigo(codigo);
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setExistencia(existencia);
        movimiento.setReferencia(referencia);
        return movimiento;
    }

    private ATRIBUTOSMOVIMIENTO movimientoCaja(LocalDate fecha, String tipo, String concepto,
            BigDecimal importe, String referencia, boolean entrada) {
        ATRIBUTOSMOVIMIENTO movimiento = new ATRIBUTOSMOVIMIENTO();
        movimiento.setFecha(fecha);
        movimiento.setTipo(tipo);
        movimiento.setConcepto(concepto);
        movimiento.setImporte(importe);
        movimiento.setReferencia(referencia);
        movimiento.setEntrada(entrada);
        return movimiento;
    }

    private ArrayList<ATRIBUTOSOPERACION> copiarOperaciones(ArrayList<ATRIBUTOSOPERACION> originales) {
        ArrayList<ATRIBUTOSOPERACION> copia = new ArrayList<>();
        for (ATRIBUTOSOPERACION operacion : originales) {
            copia.add(new ATRIBUTOSOPERACION(operacion));
        }
        return copia;
    }
}
