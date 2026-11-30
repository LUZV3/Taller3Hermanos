import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

/** Ventana Swing de la versión básica. El diseño se conserva en FORMULARIO.form. */
public class FORMULARIO extends javax.swing.JFrame {

    // Una sola instancia compartida: todas las pestañas ven las mismas existencias.
    private final METODOSPRODUCTO productos;
    private final METODOSTALLER taller;
    private final boolean usaBaseDatos;
    private final ArrayList<ATRIBUTOSDETALLE> detalleCompra = new ArrayList<>();
    private final ArrayList<ATRIBUTOSDETALLE> detalleVenta = new ArrayList<>();
    private final java.text.NumberFormat moneda = java.text.NumberFormat.getCurrencyInstance(
            java.util.Locale.forLanguageTag("es-MX"));

    public FORMULARIO() {
        this(new METODOSPRODUCTO(), null);
    }

    private CuentasBD.Cuenta cuentaActual;
    private final javax.swing.JComboBox<CuentasBD.Cuenta> trabajadoresVenta = new javax.swing.JComboBox<>();

    public FORMULARIO(ConexionBD conexion, CuentasBD.Cuenta cuenta) {
        this(conexion);
        cuentaActual = cuenta;
        try {
            var cuentas = new CuentasBD(conexion);
            for (var trabajador : cuentas.trabajadores()) trabajadoresVenta.addItem(trabajador);
        } catch (java.sql.SQLException ex) {
            dispose();
            throw PRODUCTOSBD.error("consultar las cuentas",ex);
        }
        if (!cuenta.administrador()) {
            trabajadoresVenta.removeAllItems();
            trabajadoresVenta.addItem(cuenta);
            trabajadoresVenta.setEnabled(false);
        }
        txtResponsableVenta.setEditable(false);
        trabajadoresVenta.addActionListener(e -> {
            var seleccionado = (CuentasBD.Cuenta) trabajadoresVenta.getSelectedItem();
            txtResponsableVenta.setText(seleccionado == null ? "" : seleccionado.toString());
        });
        campotxtResponsableVenta.add(trabajadoresVenta, java.awt.BorderLayout.SOUTH);
        var seleccionado = (CuentasBD.Cuenta) trabajadoresVenta.getSelectedItem();
        txtResponsableVenta.setText(seleccionado == null ? "" : seleccionado.toString());
        if (!cuenta.administrador()) {
            for (int i = pestanasPrincipal.getTabCount()-1; i>=0; i--) {
                var componente = pestanasPrincipal.getComponentAt(i);
                if (componente != panelProductos && componente != panelInventario && componente != panelVenta)
                    pestanasPrincipal.removeTabAt(i);
            }
            btnAltaProducto.setEnabled(false);
            btnModificarProducto.setEnabled(false);
            btnBajaProducto.setEnabled(false);
        }
        lblEstado.setText("Sesión de " + cuenta.nombre() + " · " + cuenta.rol() + " · Conectado a MySQL");
    }

    public FORMULARIO(ConexionBD conexion) {
        this(new PRODUCTOSBD(conexion), conexion);
    }

    private FORMULARIO(METODOSPRODUCTO catalogo, ConexionBD conexion) {
        productos = catalogo;
        usaBaseDatos = conexion != null;
        taller = usaBaseDatos ? new TALLERBD((PRODUCTOSBD) catalogo, conexion) : new METODOSTALLER(catalogo);
        initComponents();
        prepararVentana();
        cmbCategoria.addActionListener(evento -> ajustarCamposServicio());
        ajustarCamposServicio();
        actualizarTodo();
        lblEstado.setText(usaBaseDatos ? "Conectado a MySQL · " + conexion.getBase() + " · Los cambios se guardan automáticamente."
                : "Modo de pruebas en memoria · Los registros se pierden al cerrar.");
    }

    private void prepararVentana() {
        // Los controles están en el diseñador. Aquí se configura su comportamiento.
        setMinimumSize(new java.awt.Dimension(1000, 680));
        setSize(1200, 780);
        setLocationRelativeTo(null);
        String hoy = LocalDate.now().toString();
        for (JTextField campo : new JTextField[] {txtFechaCompra, txtFechaVenta,
                txtFechaCaja, txtInicioDesde, txtInicioHasta, txtReporteHasta}) {
            campo.setText(hoy);
        }
        txtReporteDesde.setText(LocalDate.now().minusMonths(1).toString());
        txtInicioDesde.setText(LocalDate.now().minusMonths(1).toString());
        txtCantidadCompra.setColumns(4);
        txtCantidadVenta.setColumns(4);
        txtCostoCompra.setColumns(7);
        cmbProductoCompra.setPreferredSize(new java.awt.Dimension(300, 28));
        cmbProductoVenta.setPreferredSize(new java.awt.Dimension(300, 28));
        txtFiltroInventario.setColumns(12);
        txtInicioDesde.setColumns(9);
        txtInicioHasta.setColumns(9);
        cmbCategoria.addActionListener(e -> cmbCondicion.setSelectedItem(
                "Llantas usadas".equals(cmbCategoria.getSelectedItem()) ? "Usada" : "Nueva"));
        tablaProductos.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tablaProductos.getSelectedRow() >= 0) {
                String codigo = tablaProductos.getValueAt(tablaProductos.getSelectedRow(), 0).toString();
                mostrarProducto(productos.buscar(codigo));
            }
        });
        tablaProveedores.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && tablaProveedores.getSelectedRow() >= 0) {
                String codigo = tablaProveedores.getValueAt(tablaProveedores.getSelectedRow(), 0).toString();
                mostrarProveedor(taller.buscarProveedor(codigo));
            }
        });
        pestanasPrincipal.addChangeListener(e -> actualizarTodo());
        tablaReporte.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
    }

    // Los manejadores de botones capturan errores de validación sin cerrar la ventana.
    private void ejecutar(Runnable accion) {
        try {
            accion.run();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Revisa los datos", JOptionPane.WARNING_MESSAGE);
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "No se pudo completar la operación", JOptionPane.ERROR_MESSAGE);
        }
    }

    private DefaultTableModel modelo(String... columnas) {
        return new DefaultTableModel(columnas, 0) {
            @Override public boolean isCellEditable(int fila, int columna) { return false; }
        };
    }

    private void ponerModelo(JTable tabla, DefaultTableModel modelo) {
        tabla.setModel(modelo);
        tabla.setRowHeight(26);
        tabla.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tabla.getTableHeader().setReorderingAllowed(false);
        tabla.setAutoCreateRowSorter(true);
        // Evita truncar los reportes con muchas columnas: tienen desplazamiento horizontal.
        if (tabla == tablaReporte) {
            for (int i = 0; i < tabla.getColumnCount(); i++) {
                tabla.getColumnModel().getColumn(i).setPreferredWidth(i == 2 ? 190 : 135);
            }
        }
    }

    private String valor(JTextField campo) { return campo.getText().trim(); }
    private String elegido(javax.swing.JComboBox<String> combo) {
        Object v = combo.getSelectedItem();
        return v == null ? "" : v.toString();
    }
    private int entero(JTextField campo, String nombre) {
        try { return Integer.parseInt(valor(campo)); }
        catch (NumberFormatException ex) { throw new IllegalArgumentException(nombre + ": escribe un número entero válido."); }
    }
    private BigDecimal importe(JTextField campo, String nombre) {
        try {
            if (!valor(campo).matches("[0-9]+([.][0-9]{1,2})?")) throw new NumberFormatException();
            return new BigDecimal(valor(campo)).setScale(2);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(nombre + ": usa un importe positivo con hasta dos decimales (ejemplo: 150.00).");
        }
    }
    private LocalDate fecha(JTextField campo) {
        try { return LocalDate.parse(valor(campo)); }
        catch (DateTimeParseException ex) { throw new IllegalArgumentException("Fecha inválida. Usa aaaa-mm-dd, por ejemplo 2026-11-12."); }
    }
    private boolean confirmar(String mensaje) {
        return JOptionPane.showConfirmDialog(this, mensaje, "Confirmar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }
    private void aviso(String mensaje) { JOptionPane.showMessageDialog(this, mensaje); }

    // PRODUCTOS: encapsulamiento mediante los métodos set/get de ATRIBUTOSPRODUCTO.
    private void ajustarCamposServicio() {
        boolean servicio = "Servicios".equals(elegido(cmbCategoria));
        cmbCondicion.setEnabled(!servicio);
        txtCantidad.setEnabled(!servicio);
        txtMinimo.setEnabled(!servicio);
        lbltxtMedida.setText(servicio ? "Medida (opcional)" : "Medida");
        lbltxtMarca.setText(servicio ? "Marca (opcional)" : "Marca");
    }

    private ATRIBUTOSPRODUCTO leerProducto(boolean nuevo) {
        ATRIBUTOSPRODUCTO p = new ATRIBUTOSPRODUCTO();
        p.setCodigo(valor(txtCodigo)); p.setNombre(valor(txtNombre));
        p.setMedida(valor(txtMedida)); p.setMarca(valor(txtMarca));
        p.setCategoria(elegido(cmbCategoria)); p.setCondicion(elegido(cmbCondicion));
        p.setPrecio(importe(txtPrecio, "Precio"));
        p.setStockMinimo(p.esServicio() ? 0 : entero(txtMinimo, "Stock mínimo"));
        ATRIBUTOSPRODUCTO existente = productos.buscar(valor(txtCodigo));
        p.setCantidad(p.esServicio() ? 0 : nuevo ? entero(txtCantidad, "Existencia inicial") : existente == null ? 0 : existente.getCantidad());
        return p;
    }
    private void altaProducto() { exigirAdministrador();
        if (!taller.registrarProducto(leerProducto(true))) throw new IllegalArgumentException("El código ya está registrado, incluso si fue desactivado.");
        limpiarProducto(); actualizarTodo(); aviso("Producto registrado.");
    }
    private void buscarProducto() {
        ATRIBUTOSPRODUCTO p = productos.buscar(valor(txtCodigo));
        if (p == null) throw new IllegalArgumentException("No se encontró un producto activo con ese código.");
        mostrarProducto(p);
    }
    private void mostrarProducto(ATRIBUTOSPRODUCTO p) {
        if (p == null) return;
        txtCodigo.setText(p.getCodigo()); txtNombre.setText(p.getNombre());
        txtMedida.setText(p.getMedida()); txtMarca.setText(p.getMarca());
        cmbCategoria.setSelectedItem(p.getCategoria()); cmbCondicion.setSelectedItem(p.getCondicion());
        txtPrecio.setText(p.getPrecio().toPlainString()); txtCantidad.setText(String.valueOf(p.getCantidad()));
        txtMinimo.setText(String.valueOf(p.getStockMinimo())); txtCantidad.setEditable(false);
    }
    private void modificarProducto() { exigirAdministrador();
        if (!productos.modificar(leerProducto(false))) throw new IllegalArgumentException("Busca un producto activo para modificarlo.");
        actualizarTodo(); buscarProducto(); aviso("Producto actualizado. Se conservaron sus existencias.");
    }
    private void bajaProducto() { exigirAdministrador();
        if (productos.buscar(valor(txtCodigo)) == null) throw new IllegalArgumentException("Busca un producto activo para desactivarlo.");
        if (confirmar("¿Desactivar este producto? Su historial se conservará.")) {
            productos.baja(valor(txtCodigo)); limpiarProducto(); actualizarTodo();
        }
    }
    private void limpiarProducto() {
        for (JTextField c : new JTextField[] {txtCodigo,txtNombre,txtMedida,txtMarca}) c.setText("");
        txtPrecio.setText("0.00"); txtCantidad.setText("0"); txtCantidad.setEditable(true);
        txtMinimo.setText("0"); cmbCategoria.setSelectedIndex(0); cmbCondicion.setSelectedIndex(0);
        tablaProductos.clearSelection(); txtCodigo.requestFocusInWindow();
    }
    private DefaultTableModel tablaProductos(java.util.List<ATRIBUTOSPRODUCTO> lista) {
        DefaultTableModel m = modelo("Código","Nombre","Medida","Marca","Categoría","Condición","Precio ($)","Existencias","Mínimo","Estado");
        for (ATRIBUTOSPRODUCTO p : lista) m.addRow(new Object[] {p.getCodigo(),p.getNombre(),p.getMedida(),p.getMarca(),p.getCategoria(),p.esServicio() ? "—" : p.getCondicion(),p.getPrecio(),p.esServicio() ? "—" : p.getCantidad(),p.esServicio() ? "—" : p.getStockMinimo(),p.getActivo() ? "Activo" : "Inactivo"});
        return m;
    }

    // PROVEEDORES
    private ATRIBUTOSPROVEEDOR leerProveedor() {
        ATRIBUTOSPROVEEDOR p = new ATRIBUTOSPROVEEDOR();
        p.setCodigo(valor(txtProveedorCodigo)); p.setNombre(valor(txtProveedorNombre));
        p.setTelefono(valor(txtProveedorTelefono)); p.setDireccion(valor(txtProveedorDireccion));
        return p;
    }
    private void altaProveedor() {
        if (!taller.altaProveedor(leerProveedor())) throw new IllegalArgumentException("El código de proveedor ya existe.");
        limpiarProveedor(); actualizarTodo(); aviso("Proveedor registrado.");
    }
    private void buscarProveedor() {
        ATRIBUTOSPROVEEDOR p = taller.buscarProveedor(valor(txtProveedorCodigo));
        if (p == null) throw new IllegalArgumentException("No se encontró un proveedor activo con ese código.");
        mostrarProveedor(p);
    }
    private void mostrarProveedor(ATRIBUTOSPROVEEDOR p) {
        if (p == null) return;
        txtProveedorCodigo.setText(p.getCodigo()); txtProveedorNombre.setText(p.getNombre());
        txtProveedorTelefono.setText(p.getTelefono()); txtProveedorDireccion.setText(p.getDireccion());
    }
    private void modificarProveedor() {
        if (!taller.modificarProveedor(leerProveedor())) throw new IllegalArgumentException("Busca un proveedor activo para modificarlo.");
        actualizarTodo(); aviso("Proveedor actualizado.");
    }
    private void bajaProveedor() {
        if (taller.buscarProveedor(valor(txtProveedorCodigo)) == null) throw new IllegalArgumentException("Busca un proveedor activo para desactivarlo.");
        if (confirmar("¿Desactivar este proveedor? Las compras registradas se conservarán.")) {
            taller.bajaProveedor(valor(txtProveedorCodigo)); limpiarProveedor(); actualizarTodo();
        }
    }
    private void limpiarProveedor() {
        for (JTextField c : new JTextField[] {txtProveedorCodigo,txtProveedorNombre,txtProveedorTelefono,txtProveedorDireccion}) c.setText("");
        tablaProveedores.clearSelection(); txtProveedorCodigo.requestFocusInWindow();
    }

    // COMPRAS Y VENTAS: cada lista es un detalle pendiente de confirmación.
    private String codigoSeleccionado(javax.swing.JComboBox<String> combo) {
        int indice = combo.getSelectedIndex();
        if (indice < 0) throw new IllegalArgumentException("Primero registra y selecciona un producto o proveedor.");
        // El código se obtiene del catálogo, no se recorta del texto de presentación.
        return combo == cmbProveedorCompra ? taller.listarProveedores().get(indice).getCodigo()
                : combo == cmbProductoCompra
                        ? productos.listar().stream().filter(p -> !p.esServicio()).toList().get(indice).getCodigo()
                        : productos.listar().get(indice).getCodigo();
    }
    private void agregarDetalle(boolean compra) {
        String codigo = codigoSeleccionado(compra ? cmbProductoCompra : cmbProductoVenta);
        ATRIBUTOSPRODUCTO p = productos.buscar(codigo);
        if (p == null) throw new IllegalArgumentException("El producto seleccionado ya no está activo.");
        int cantidad = entero(compra ? txtCantidadCompra : txtCantidadVenta, "Cantidad");
        if (cantidad <= 0) throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        BigDecimal precio = compra ? importe(txtCostoCompra, "Costo unitario") : p.getPrecio();
        if (precio.signum() <= 0) throw new IllegalArgumentException("El costo o precio debe ser mayor que cero.");
        ArrayList<ATRIBUTOSDETALLE> lista = compra ? detalleCompra : detalleVenta;
        long acumulada = cantidad;
        for (ATRIBUTOSDETALLE d : lista) if (d.getCodigo().equalsIgnoreCase(codigo)) acumulada += d.getCantidad();
        if (acumulada > Integer.MAX_VALUE) throw new IllegalArgumentException("La cantidad supera el límite permitido.");
        if (!compra && !p.esServicio() && acumulada > p.getCantidad()) throw new IllegalArgumentException("Existencias insuficientes. Disponibles: " + p.getCantidad());
        ATRIBUTOSDETALLE d = new ATRIBUTOSDETALLE();
        d.setCodigo(p.getCodigo()); d.setNombre(p.getNombre()); d.setCategoria(p.getCategoria());
        d.setCantidad(cantidad); d.setPrecio(precio); lista.add(d);
        actualizarDetalles();
        (compra ? pestanasCompra : pestanasVenta).setSelectedIndex(0);
    }
    private void agregarCompra() { agregarDetalle(true); }
    private void agregarVenta() { agregarDetalle(false); }
    private void quitarDetalle(boolean compra) {
        JTable tabla = compra ? tablaDetalleCompra : tablaDetalleVenta;
        if (tabla.getSelectedRow() < 0) throw new IllegalArgumentException("Selecciona el renglón que deseas quitar.");
        (compra ? detalleCompra : detalleVenta).remove(tabla.convertRowIndexToModel(tabla.getSelectedRow()));
        actualizarDetalles();
    }
    private void quitarCompra() { quitarDetalle(true); }
    private void quitarVenta() { quitarDetalle(false); }
    private void vaciarCompra() { if (detalleCompra.isEmpty() || confirmar("¿Vaciar los productos de esta compra pendiente?")) { detalleCompra.clear(); actualizarDetalles(); } }
    private void vaciarVenta() { if (detalleVenta.isEmpty() || confirmar("¿Vaciar los productos de esta venta pendiente?")) { detalleVenta.clear(); actualizarDetalles(); } }
    private void confirmarCompra() {
        LocalDate f = fecha(txtFechaCompra);
        String proveedor = codigoSeleccionado(cmbProveedorCompra);
        if (detalleCompra.isEmpty()) throw new IllegalArgumentException("Agrega al menos un producto a la compra.");
        if (!confirmar("¿Confirmar la recepción y el pago de esta compra? Aumentará el inventario y registrará una salida de caja.")) return;
        ATRIBUTOSOPERACION o = taller.registrarCompra(f, proveedor, detalleCompra);
        detalleCompra.clear(); actualizarTodo(); aviso("Compra recibida: " + o.getFolio() + "\nTotal: " + moneda.format(o.getTotal()));
    }
    private void exigirAdministrador() {
        if (cuentaActual != null && !cuentaActual.administrador())
            throw new IllegalStateException("Esta operación requiere una cuenta administradora.");
    }

    private void confirmarVenta() {
        if (cuentaActual != null && trabajadoresVenta.getSelectedItem() == null)
            throw new IllegalArgumentException("Registra una cuenta de trabajador y selecciónala para la venta.");
        LocalDate f = fecha(txtFechaVenta);
        if (valor(txtResponsableVenta).isEmpty()) throw new IllegalArgumentException("Escribe el nombre del trabajador responsable.");
        if (detalleVenta.isEmpty()) throw new IllegalArgumentException("Agrega al menos un producto a la venta.");
        if (!confirmar("¿Confirmar la venta y su cobro de contado? Se descontarán las existencias.")) return;
        ATRIBUTOSOPERACION o = taller.registrarVenta(f, valor(txtClienteVenta), valor(txtResponsableVenta), detalleVenta);
        detalleVenta.clear(); txtClienteVenta.setText(""); actualizarTodo(); aviso("Venta registrada: " + o.getFolio() + "\nTotal: " + moneda.format(o.getTotal()));
    }
    private BigDecimal totalDetalle(ArrayList<ATRIBUTOSDETALLE> lista) {
        BigDecimal total = BigDecimal.ZERO;
        for (ATRIBUTOSDETALLE d : lista) total = total.add(d.getImporte());
        return total;
    }
    private void actualizarDetalles() {
        for (boolean compra : new boolean[] {true,false}) {
            ArrayList<ATRIBUTOSDETALLE> lista = compra ? detalleCompra : detalleVenta;
            DefaultTableModel m = modelo("Código","Producto","Categoría","Cantidad","Precio unitario ($)","Importe ($)");
            for (ATRIBUTOSDETALLE d : lista) m.addRow(new Object[] {d.getCodigo(),d.getNombre(),d.getCategoria(),d.getCantidad(),d.getPrecio(),d.getImporte()});
            ponerModelo(compra ? tablaDetalleCompra : tablaDetalleVenta, m);
            (compra ? lblTotalCompra : lblTotalVenta).setText("Total: " + moneda.format(totalDetalle(lista)));
        }
    }
    private DefaultTableModel historial(java.util.List<ATRIBUTOSOPERACION> lista) {
        DefaultTableModel m = modelo("Folio","Fecha","Cliente / proveedor","Responsable","Renglones","Total ($)");
        for (ATRIBUTOSOPERACION o : lista) m.addRow(new Object[] {o.getFolio(),o.getFecha(),o.getTercero(),o.getResponsable(),o.getDetalles().size(),o.getTotal()});
        return m;
    }

    // INVENTARIO Y CAJA
    private boolean coincide(ATRIBUTOSPRODUCTO p, String filtro, String categoria) {
        return (p.getCodigo().toLowerCase(java.util.Locale.ROOT).contains(filtro) || p.getNombre().toLowerCase(java.util.Locale.ROOT).contains(filtro))
                && ("Todas".equals(categoria) || categoria.equals(p.getCategoria()));
    }
    private void actualizarInventario() {
        String filtro = valor(txtFiltroInventario).toLowerCase(java.util.Locale.ROOT);
        String categoria = elegido(cmbFiltroInventario);
        ArrayList<ATRIBUTOSPRODUCTO> lista = new ArrayList<>();
        long unidades = 0;
        for (ATRIBUTOSPRODUCTO p : productos.listar()) {
            if (!p.esServicio() && coincide(p, filtro, categoria) && (!chkMinimo.isSelected() || p.getCantidad() <= p.getStockMinimo())) { lista.add(p); unidades += p.getCantidad(); }
        }
        ponerModelo(tablaInventario, tablaProductos(lista));
        DefaultTableModel m = modelo("Fecha","Código","Movimiento","Cantidad","Existencia posterior","Referencia");
        java.util.Map<String, ATRIBUTOSPRODUCTO> catalogo = new java.util.HashMap<>();
        for (ATRIBUTOSPRODUCTO p : productos.listarTodos()) catalogo.put(p.getCodigo(),p);
        for (ATRIBUTOSINVENTARIO mov : taller.listarInventario()) {
            ATRIBUTOSPRODUCTO p = catalogo.get(mov.getCodigo());
            if (p != null && coincide(p, filtro, categoria) && (!chkMinimo.isSelected() || (p.getActivo() && p.getCantidad() <= p.getStockMinimo()))) {
                m.addRow(new Object[] {mov.getFecha(),mov.getCodigo(),mov.getTipo(),mov.getCantidad(),mov.getExistencia(),mov.getReferencia()});
            }
        }
        ponerModelo(tablaMovInventario,m);
        lblResumenInventario.setText(lista.size() + " productos activos · " + unidades + " unidades en la consulta. El historial conserva movimientos de productos desactivados.");
    }
    private void registrarCaja() {
        taller.registrarMovimiento(fecha(txtFechaCaja), elegido(cmbTipoCaja), valor(txtConceptoCaja), importe(txtImporteCaja,"Importe"));
        txtConceptoCaja.setText(""); txtImporteCaja.setText("0.00"); actualizarTodo(); aviso("Movimiento de caja registrado.");
    }
    private BigDecimal saldoCaja() {
        BigDecimal saldo = BigDecimal.ZERO;
        for (ATRIBUTOSMOVIMIENTO m : taller.listarCaja()) saldo = m.getEntrada() ? saldo.add(m.getImporte()) : saldo.subtract(m.getImporte());
        return saldo;
    }
    private DefaultTableModel tablaCaja(java.util.List<ATRIBUTOSMOVIMIENTO> lista) {
        DefaultTableModel m = modelo("Fecha","Tipo","Concepto","Entrada ($)","Salida ($)","Referencia");
        for (ATRIBUTOSMOVIMIENTO c : lista) m.addRow(new Object[] {c.getFecha(),c.getTipo(),c.getConcepto(),c.getEntrada() ? c.getImporte() : BigDecimal.ZERO,c.getEntrada() ? BigDecimal.ZERO : c.getImporte(),c.getReferencia()});
        return m;
    }

    private void rellenarCombo(javax.swing.JComboBox<String> combo, ArrayList<String> valores) {
        String anterior = elegido(combo);
        combo.setModel(new javax.swing.DefaultComboBoxModel<>(valores.toArray(new String[0])));
        if (valores.contains(anterior)) combo.setSelectedItem(anterior);
    }
    private void actualizarTodo() {
        ponerModelo(tablaProductos,tablaProductos(productos.listar()));
        DefaultTableModel proveedores = modelo("Código","Nombre","Teléfono","Dirección");
        ArrayList<String> opcionesProveedor = new ArrayList<>();
        for (ATRIBUTOSPROVEEDOR p : taller.listarProveedores()) {
            proveedores.addRow(new Object[] {p.getCodigo(),p.getNombre(),p.getTelefono(),p.getDireccion()});
            opcionesProveedor.add(p.getCodigo() + " · " + p.getNombre());
        }
        ponerModelo(tablaProveedores,proveedores); rellenarCombo(cmbProveedorCompra,opcionesProveedor);
        ArrayList<String> opcionesProducto = new ArrayList<>();
        ArrayList<String> opcionesCompra = new ArrayList<>();
        for (ATRIBUTOSPRODUCTO p : productos.listar()) {
            String opcion = p.getCodigo() + " · " + p.getNombre();
            opcionesProducto.add(opcion);
            if (!p.esServicio()) opcionesCompra.add(opcion);
        }
        rellenarCombo(cmbProductoCompra,opcionesCompra); rellenarCombo(cmbProductoVenta,opcionesProducto);
        actualizarDetalles(); actualizarInventario();
        ponerModelo(tablaHistorialCompra,historial(taller.listarCompras()));
        ponerModelo(tablaHistorialVenta,historial(taller.listarVentas()));
        ponerModelo(tablaCaja,tablaCaja(taller.listarCaja()));
        lblSaldoCaja.setText("Saldo registrado: " + moneda.format(saldoCaja()) + " · Compras y ventas de contado generan sus movimientos automáticamente.");
        // No interrumpir otra pestaña mientras se está escribiendo un filtro de fecha.
        try { actualizarInicio(); } catch (IllegalArgumentException ex) { }
        // Quita resultados anteriores para no mostrar una consulta desactualizada.
        ponerModelo(tablaReporte,modelo("Consulta pendiente"));
        lblResumenReporte.setText("Selecciona los filtros y pulsa Consultar." + (usaBaseDatos ? " Datos guardados en MySQL." : " Datos temporales de prueba."));
    }

    // PANEL DE CONTROL: importes comerciales separados del flujo de caja.
    private boolean enPeriodo(LocalDate fecha, LocalDate desde, LocalDate hasta) { return !fecha.isBefore(desde) && !fecha.isAfter(hasta); }
    private void validarPeriodo(LocalDate desde, LocalDate hasta) { if (desde.isAfter(hasta)) throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final."); }
    private void actualizarInicio() {
        LocalDate desde = fecha(txtInicioDesde), hasta = fecha(txtInicioHasta); validarPeriodo(desde,hasta);
        BigDecimal ventas = BigDecimal.ZERO, compras = BigDecimal.ZERO, gastos = BigDecimal.ZERO, flujo = BigDecimal.ZERO;
        ArrayList<ATRIBUTOSOPERACION> ventasRegistradas = taller.listarVentas();
        for (ATRIBUTOSOPERACION o : ventasRegistradas) if (enPeriodo(o.getFecha(),desde,hasta)) ventas = ventas.add(o.getTotal());
        for (ATRIBUTOSOPERACION o : taller.listarCompras()) if (enPeriodo(o.getFecha(),desde,hasta)) compras = compras.add(o.getTotal());
        for (ATRIBUTOSMOVIMIENTO m : taller.listarCaja()) if (enPeriodo(m.getFecha(),desde,hasta)) {
            flujo = m.getEntrada() ? flujo.add(m.getImporte()) : flujo.subtract(m.getImporte());
            if (m.getTipo().equals("Gasto")) gastos = gastos.add(m.getImporte());
        }
        valorVentas.setText(moneda.format(ventas)); valorCompras.setText(moneda.format(compras));
        valorGastos.setText(moneda.format(gastos)); valorSaldo.setText(moneda.format(flujo));
        long unidades = 0; ArrayList<ATRIBUTOSPRODUCTO> bajas = new ArrayList<>();
        var mercancia = productos.listar().stream().filter(p -> !p.esServicio()).toList();
        for (ATRIBUTOSPRODUCTO p : mercancia) { unidades += p.getCantidad(); if (p.getCantidad() <= p.getStockMinimo()) bajas.add(p); }
        valorProductos.setText(mercancia.size() + " / " + unidades);
        valorBajo.setText(String.valueOf(bajas.size()));
        DefaultTableModel alertas = modelo("Código","Producto","Existencias","Mínimo");
        for (ATRIBUTOSPRODUCTO p : bajas) alertas.addRow(new Object[] {p.getCodigo(),p.getNombre(),p.getCantidad(),p.getStockMinimo()});
        ponerModelo(tablaAlertas,alertas);
        javax.swing.JLabel[] etiquetas = {lblDia0,lblDia1,lblDia2,lblDia3,lblDia4,lblDia5,lblDia6};
        javax.swing.JProgressBar[] barras = {barra0,barra1,barra2,barra3,barra4,barra5,barra6};
        BigDecimal[] montos = new BigDecimal[7]; BigDecimal maximo = BigDecimal.ZERO;
        for (int i=0;i<7;i++) {
            LocalDate dia = hasta.minusDays(6-i); montos[i] = BigDecimal.ZERO;
            for (ATRIBUTOSOPERACION o : ventasRegistradas) if (o.getFecha().equals(dia) && enPeriodo(dia,desde,hasta)) montos[i] = montos[i].add(o.getTotal());
            maximo = maximo.max(montos[i]); etiquetas[i].setText(dia.toString());
        }
        for (int i=0;i<7;i++) { barras[i].setValue(maximo.signum() == 0 ? 0 : montos[i].multiply(new BigDecimal("100")).divide(maximo,0,java.math.RoundingMode.HALF_UP).intValue()); barras[i].setString(moneda.format(montos[i])); }
    }

    // CONSULTAS: las operaciones se muestran por renglón para filtrar por producto.
    private boolean filtroProducto(String codigo, String categoria, String filtro, String seleccion) {
        return (filtro.isEmpty() || codigo.equalsIgnoreCase(filtro)) && (seleccion.equals("Todas") || categoria.equals(seleccion));
    }
    private void consultarReporte() {
        String tipo = elegido(cmbReporte), codigo = valor(txtReporteCodigo), categoria = elegido(cmbReporteCategoria);
        LocalDate desde = fecha(txtReporteDesde), hasta = fecha(txtReporteHasta); validarPeriodo(desde,hasta);
        DefaultTableModel m; BigDecimal total = BigDecimal.ZERO;
        if (tipo.equals("Productos")) {
            ArrayList<ATRIBUTOSPRODUCTO> lista = new ArrayList<>();
            for (ATRIBUTOSPRODUCTO p : productos.listarTodos()) if (filtroProducto(p.getCodigo(),p.getCategoria(),codigo,categoria)) lista.add(p);
            m = tablaProductos(lista);
        } else if (tipo.equals("Compras") || tipo.equals("Ventas")) {
            m = modelo("Folio","Fecha","Cliente / proveedor","Responsable","Código","Producto","Categoría","Cantidad","Precio ($)","Importe ($)");
            for (ATRIBUTOSOPERACION o : tipo.equals("Compras") ? taller.listarCompras() : taller.listarVentas()) {
                if (!enPeriodo(o.getFecha(),desde,hasta)) continue;
                for (ATRIBUTOSDETALLE d : o.getDetalles()) if (filtroProducto(d.getCodigo(),d.getCategoria(),codigo,categoria)) {
                    m.addRow(new Object[] {o.getFolio(),o.getFecha(),o.getTercero(),o.getResponsable(),d.getCodigo(),d.getNombre(),d.getCategoria(),d.getCantidad(),d.getPrecio(),d.getImporte()}); total = total.add(d.getImporte());
                }
            }
        } else if (tipo.equals("Inventario")) {
            m = modelo("Fecha","Código","Producto","Categoría","Movimiento","Cantidad","Existencia posterior","Referencia");
            java.util.Map<String, ATRIBUTOSPRODUCTO> catalogo = new java.util.HashMap<>();
            for (ATRIBUTOSPRODUCTO p : productos.listarTodos()) catalogo.put(p.getCodigo(),p);
            for (ATRIBUTOSINVENTARIO v : taller.listarInventario()) {
                ATRIBUTOSPRODUCTO p = catalogo.get(v.getCodigo());
                if (p != null && enPeriodo(v.getFecha(),desde,hasta) && filtroProducto(v.getCodigo(),p.getCategoria(),codigo,categoria)) m.addRow(new Object[] {v.getFecha(),v.getCodigo(),p.getNombre(),p.getCategoria(),v.getTipo(),v.getCantidad(),v.getExistencia(),v.getReferencia()});
            }
        } else {
            if (!codigo.isEmpty() || !categoria.equals("Todas")) throw new IllegalArgumentException("Los reportes de caja y gastos se filtran por fechas. Deja el código vacío y selecciona Todas las categorías.");
            ArrayList<ATRIBUTOSMOVIMIENTO> lista = new ArrayList<>();
            for (ATRIBUTOSMOVIMIENTO c : taller.listarCaja()) if (enPeriodo(c.getFecha(),desde,hasta) && (!tipo.equals("Gastos") || c.getTipo().equals("Gasto"))) {
                lista.add(c); total = tipo.equals("Gastos") || c.getEntrada() ? total.add(c.getImporte()) : total.subtract(c.getImporte());
            }
            m = tablaCaja(lista);
        }
        ponerModelo(tablaReporte,m);
        lblResumenReporte.setText(m.getRowCount() + " registros" + (tipo.equals("Productos") ? " · Catálogo actual; no aplica filtro de fechas." : tipo.equals("Inventario") ? " · Movimientos del periodo." : " · " + (tipo.equals("Caja") ? "Flujo neto: " : "Total consultado: ") + moneda.format(total)));
    }
    private void imprimirReporte() {
        if (tablaReporte.getRowCount() == 0) throw new IllegalArgumentException("Primero genera una consulta con resultados.");
        try { tablaReporte.print(JTable.PrintMode.FIT_WIDTH,new java.text.MessageFormat("Taller 3 Hermanos · " + elegido(cmbReporte)),new java.text.MessageFormat("Página {0}")); }
        catch (java.awt.print.PrinterException ex) { aviso("No se pudo imprimir: " + ex.getMessage()); }
    }
    private void salir() {
        if (confirmar(usaBaseDatos ? "Los cambios confirmados están guardados en MySQL. ¿Salir del sistema?"
                : "Los datos de prueba son temporales y se perderán al cerrar. ¿Salir del sistema?")) dispose();
    }
    public static void main(String[] args) {
        try { javax.swing.UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel"); }
        catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ex) { java.util.logging.Logger.getLogger(FORMULARIO.class.getName()).log(java.util.logging.Level.FINE,"Estilo predeterminado",ex); }
        java.awt.EventQueue.invokeLater(() -> InicioBD.abrir());
    }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        panelPrincipal = new javax.swing.JPanel();
        cabecera = new javax.swing.JPanel();
        marca = new javax.swing.JPanel();
        lblMarca = new javax.swing.JLabel();
        lblSubtitulo = new javax.swing.JLabel();
        btnSalir = new javax.swing.JButton();
        pestanasPrincipal = new javax.swing.JTabbedPane();
        panelInicio = new javax.swing.JPanel();
        filtrosInicio = new javax.swing.JPanel();
        lblInicio = new javax.swing.JLabel();
        lblDesdeInicio = new javax.swing.JLabel();
        txtInicioDesde = new javax.swing.JTextField();
        lblHastaInicio = new javax.swing.JLabel();
        txtInicioHasta = new javax.swing.JTextField();
        btnInicio = new javax.swing.JButton();
        contenidoInicio = new javax.swing.JPanel();
        indicadores = new javax.swing.JPanel();
        tarjetaVentas = new javax.swing.JPanel();
        tituloVentas = new javax.swing.JLabel();
        valorVentas = new javax.swing.JLabel();
        tarjetaCompras = new javax.swing.JPanel();
        tituloCompras = new javax.swing.JLabel();
        valorCompras = new javax.swing.JLabel();
        tarjetaGastos = new javax.swing.JPanel();
        tituloGastos = new javax.swing.JLabel();
        valorGastos = new javax.swing.JLabel();
        tarjetaSaldo = new javax.swing.JPanel();
        tituloSaldo = new javax.swing.JLabel();
        valorSaldo = new javax.swing.JLabel();
        tarjetaProductos = new javax.swing.JPanel();
        tituloProductos = new javax.swing.JLabel();
        valorProductos = new javax.swing.JLabel();
        tarjetaBajo = new javax.swing.JPanel();
        tituloBajo = new javax.swing.JLabel();
        valorBajo = new javax.swing.JLabel();
        resumenInicio = new javax.swing.JPanel();
        grafica = new javax.swing.JPanel();
        tituloGrafica = new javax.swing.JLabel();
        barras = new javax.swing.JPanel();
        dia0 = new javax.swing.JPanel();
        lblDia0 = new javax.swing.JLabel();
        barra0 = new javax.swing.JProgressBar();
        dia1 = new javax.swing.JPanel();
        lblDia1 = new javax.swing.JLabel();
        barra1 = new javax.swing.JProgressBar();
        dia2 = new javax.swing.JPanel();
        lblDia2 = new javax.swing.JLabel();
        barra2 = new javax.swing.JProgressBar();
        dia3 = new javax.swing.JPanel();
        lblDia3 = new javax.swing.JLabel();
        barra3 = new javax.swing.JProgressBar();
        dia4 = new javax.swing.JPanel();
        lblDia4 = new javax.swing.JLabel();
        barra4 = new javax.swing.JProgressBar();
        dia5 = new javax.swing.JPanel();
        lblDia5 = new javax.swing.JLabel();
        barra5 = new javax.swing.JProgressBar();
        dia6 = new javax.swing.JPanel();
        lblDia6 = new javax.swing.JLabel();
        barra6 = new javax.swing.JProgressBar();
        alertasInicio = new javax.swing.JPanel();
        tituloAlertas = new javax.swing.JLabel();
        scrolltablaAlertas = new javax.swing.JScrollPane();
        tablaAlertas = new javax.swing.JTable();
        ayudaInicio = new javax.swing.JLabel();
        panelProductos = new javax.swing.JPanel();
        superiorpanelProductos = new javax.swing.JPanel();
        titulopanelProductos = new javax.swing.JLabel();
        campospanelProductos = new javax.swing.JPanel();
        campotxtCodigo = new javax.swing.JPanel();
        lbltxtCodigo = new javax.swing.JLabel();
        txtCodigo = new javax.swing.JTextField();
        campotxtNombre = new javax.swing.JPanel();
        lbltxtNombre = new javax.swing.JLabel();
        txtNombre = new javax.swing.JTextField();
        campotxtMedida = new javax.swing.JPanel();
        lbltxtMedida = new javax.swing.JLabel();
        txtMedida = new javax.swing.JTextField();
        campotxtMarca = new javax.swing.JPanel();
        lbltxtMarca = new javax.swing.JLabel();
        txtMarca = new javax.swing.JTextField();
        campocmbCategoria = new javax.swing.JPanel();
        lblcmbCategoria = new javax.swing.JLabel();
        cmbCategoria = new javax.swing.JComboBox();
        campocmbCondicion = new javax.swing.JPanel();
        lblcmbCondicion = new javax.swing.JLabel();
        cmbCondicion = new javax.swing.JComboBox();
        campotxtPrecio = new javax.swing.JPanel();
        lbltxtPrecio = new javax.swing.JLabel();
        txtPrecio = new javax.swing.JTextField();
        campotxtCantidad = new javax.swing.JPanel();
        lbltxtCantidad = new javax.swing.JLabel();
        txtCantidad = new javax.swing.JTextField();
        campotxtMinimo = new javax.swing.JPanel();
        lbltxtMinimo = new javax.swing.JLabel();
        txtMinimo = new javax.swing.JTextField();
        accionespanelProductos = new javax.swing.JPanel();
        btnAltaProducto = new javax.swing.JButton();
        btnBuscarProducto = new javax.swing.JButton();
        btnModificarProducto = new javax.swing.JButton();
        btnBajaProducto = new javax.swing.JButton();
        btnLimpiarProducto = new javax.swing.JButton();
        scrolltablaProductos = new javax.swing.JScrollPane();
        tablaProductos = new javax.swing.JTable();
        ayudaProductos = new javax.swing.JLabel();
        panelInventario = new javax.swing.JPanel();
        filtrosInventario = new javax.swing.JPanel();
        tituloInventario = new javax.swing.JLabel();
        lblFiltroCodigo = new javax.swing.JLabel();
        txtFiltroInventario = new javax.swing.JTextField();
        cmbFiltroInventario = new javax.swing.JComboBox();
        chkMinimo = new javax.swing.JCheckBox();
        btnInventario = new javax.swing.JButton();
        pestanasInventario = new javax.swing.JTabbedPane();
        listaExistencias = new javax.swing.JPanel();
        scrolltablaInventario = new javax.swing.JScrollPane();
        tablaInventario = new javax.swing.JTable();
        listaMovimientos = new javax.swing.JPanel();
        scrolltablaMovInventario = new javax.swing.JScrollPane();
        tablaMovInventario = new javax.swing.JTable();
        lblResumenInventario = new javax.swing.JLabel();
        panelProveedores = new javax.swing.JPanel();
        superiorpanelProveedores = new javax.swing.JPanel();
        titulopanelProveedores = new javax.swing.JLabel();
        campospanelProveedores = new javax.swing.JPanel();
        campotxtProveedorCodigo = new javax.swing.JPanel();
        lbltxtProveedorCodigo = new javax.swing.JLabel();
        txtProveedorCodigo = new javax.swing.JTextField();
        campotxtProveedorNombre = new javax.swing.JPanel();
        lbltxtProveedorNombre = new javax.swing.JLabel();
        txtProveedorNombre = new javax.swing.JTextField();
        campotxtProveedorTelefono = new javax.swing.JPanel();
        lbltxtProveedorTelefono = new javax.swing.JLabel();
        txtProveedorTelefono = new javax.swing.JTextField();
        campotxtProveedorDireccion = new javax.swing.JPanel();
        lbltxtProveedorDireccion = new javax.swing.JLabel();
        txtProveedorDireccion = new javax.swing.JTextField();
        accionespanelProveedores = new javax.swing.JPanel();
        btnAltaProveedor = new javax.swing.JButton();
        btnBuscarProveedor = new javax.swing.JButton();
        btnModificarProveedor = new javax.swing.JButton();
        btnBajaProveedor = new javax.swing.JButton();
        btnLimpiarProveedor = new javax.swing.JButton();
        scrolltablaProveedores = new javax.swing.JScrollPane();
        tablaProveedores = new javax.swing.JTable();
        panelCompra = new javax.swing.JPanel();
        superiorpanelCompra = new javax.swing.JPanel();
        titulopanelCompra = new javax.swing.JLabel();
        campospanelCompra = new javax.swing.JPanel();
        campotxtFechaCompra = new javax.swing.JPanel();
        lbltxtFechaCompra = new javax.swing.JLabel();
        txtFechaCompra = new javax.swing.JTextField();
        campocmbProveedorCompra = new javax.swing.JPanel();
        lblcmbProveedorCompra = new javax.swing.JLabel();
        cmbProveedorCompra = new javax.swing.JComboBox();
        renglonCompra = new javax.swing.JPanel();
        lblProductoCompra = new javax.swing.JLabel();
        cmbProductoCompra = new javax.swing.JComboBox();
        lblCantidadCompra = new javax.swing.JLabel();
        txtCantidadCompra = new javax.swing.JTextField();
        lblCostoCompra = new javax.swing.JLabel();
        txtCostoCompra = new javax.swing.JTextField();
        btnAgregarCompra = new javax.swing.JButton();
        pestanasCompra = new javax.swing.JTabbedPane();
        panelDetalleCompra = new javax.swing.JPanel();
        scrolltablaDetalleCompra = new javax.swing.JScrollPane();
        tablaDetalleCompra = new javax.swing.JTable();
        historialCompra = new javax.swing.JPanel();
        scrolltablaHistorialCompra = new javax.swing.JScrollPane();
        tablaHistorialCompra = new javax.swing.JTable();
        confirmacionCompra = new javax.swing.JPanel();
        lblTotalCompra = new javax.swing.JLabel();
        btnConfirmarCompra = new javax.swing.JButton();
        btnQuitarCompra = new javax.swing.JButton();
        btnCancelarCompra = new javax.swing.JButton();
        panelVenta = new javax.swing.JPanel();
        superiorpanelVenta = new javax.swing.JPanel();
        titulopanelVenta = new javax.swing.JLabel();
        campospanelVenta = new javax.swing.JPanel();
        campotxtFechaVenta = new javax.swing.JPanel();
        lbltxtFechaVenta = new javax.swing.JLabel();
        txtFechaVenta = new javax.swing.JTextField();
        campotxtClienteVenta = new javax.swing.JPanel();
        lbltxtClienteVenta = new javax.swing.JLabel();
        txtClienteVenta = new javax.swing.JTextField();
        campotxtResponsableVenta = new javax.swing.JPanel();
        lbltxtResponsableVenta = new javax.swing.JLabel();
        txtResponsableVenta = new javax.swing.JTextField();
        renglonVenta = new javax.swing.JPanel();
        lblProductoVenta = new javax.swing.JLabel();
        cmbProductoVenta = new javax.swing.JComboBox();
        lblCantidadVenta = new javax.swing.JLabel();
        txtCantidadVenta = new javax.swing.JTextField();
        btnAgregarVenta = new javax.swing.JButton();
        pestanasVenta = new javax.swing.JTabbedPane();
        panelDetalleVenta = new javax.swing.JPanel();
        scrolltablaDetalleVenta = new javax.swing.JScrollPane();
        tablaDetalleVenta = new javax.swing.JTable();
        historialVenta = new javax.swing.JPanel();
        scrolltablaHistorialVenta = new javax.swing.JScrollPane();
        tablaHistorialVenta = new javax.swing.JTable();
        confirmacionVenta = new javax.swing.JPanel();
        lblTotalVenta = new javax.swing.JLabel();
        btnConfirmarVenta = new javax.swing.JButton();
        btnQuitarVenta = new javax.swing.JButton();
        btnCancelarVenta = new javax.swing.JButton();
        panelCaja = new javax.swing.JPanel();
        superiorpanelCaja = new javax.swing.JPanel();
        titulopanelCaja = new javax.swing.JLabel();
        campospanelCaja = new javax.swing.JPanel();
        campotxtFechaCaja = new javax.swing.JPanel();
        lbltxtFechaCaja = new javax.swing.JLabel();
        txtFechaCaja = new javax.swing.JTextField();
        campocmbTipoCaja = new javax.swing.JPanel();
        lblcmbTipoCaja = new javax.swing.JLabel();
        cmbTipoCaja = new javax.swing.JComboBox();
        campotxtConceptoCaja = new javax.swing.JPanel();
        lbltxtConceptoCaja = new javax.swing.JLabel();
        txtConceptoCaja = new javax.swing.JTextField();
        campotxtImporteCaja = new javax.swing.JPanel();
        lbltxtImporteCaja = new javax.swing.JLabel();
        txtImporteCaja = new javax.swing.JTextField();
        accionespanelCaja = new javax.swing.JPanel();
        btnCaja = new javax.swing.JButton();
        scrolltablaCaja = new javax.swing.JScrollPane();
        tablaCaja = new javax.swing.JTable();
        lblSaldoCaja = new javax.swing.JLabel();
        panelReportes = new javax.swing.JPanel();
        cabeceraReportes = new javax.swing.JPanel();
        tituloReportes = new javax.swing.JLabel();
        filtrosReportes = new javax.swing.JPanel();
        campocmbReporte = new javax.swing.JPanel();
        lblcmbReporte = new javax.swing.JLabel();
        cmbReporte = new javax.swing.JComboBox();
        campotxtReporteDesde = new javax.swing.JPanel();
        lbltxtReporteDesde = new javax.swing.JLabel();
        txtReporteDesde = new javax.swing.JTextField();
        campotxtReporteHasta = new javax.swing.JPanel();
        lbltxtReporteHasta = new javax.swing.JLabel();
        txtReporteHasta = new javax.swing.JTextField();
        campotxtReporteCodigo = new javax.swing.JPanel();
        lbltxtReporteCodigo = new javax.swing.JLabel();
        txtReporteCodigo = new javax.swing.JTextField();
        campocmbReporteCategoria = new javax.swing.JPanel();
        lblcmbReporteCategoria = new javax.swing.JLabel();
        cmbReporteCategoria = new javax.swing.JComboBox();
        botonesReporte = new javax.swing.JPanel();
        btnReporte = new javax.swing.JButton();
        btnImprimir = new javax.swing.JButton();
        scrolltablaReporte = new javax.swing.JScrollPane();
        tablaReporte = new javax.swing.JTable();
        lblResumenReporte = new javax.swing.JLabel();
        lblEstado = new javax.swing.JLabel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);
        setTitle("Taller 3 Hermanos");
        addWindowListener(new java.awt.event.WindowAdapter() {
            public void windowClosing(java.awt.event.WindowEvent evt) {
                formWindowClosing(evt);
            }
        });

        panelPrincipal.setLayout(new java.awt.BorderLayout(10, 10));

        cabecera.setBackground(new java.awt.Color(22, 73, 70));
        cabecera.setBorder(javax.swing.BorderFactory.createEmptyBorder(16, 16, 16, 16));
        cabecera.setLayout(new java.awt.BorderLayout(10, 10));

        marca.setBackground(new java.awt.Color(22, 73, 70));
        marca.setLayout(new java.awt.BorderLayout(10, 10));

        lblMarca.setFont(new java.awt.Font("SansSerif", 1, 26)); // NOI18N
        lblMarca.setForeground(new java.awt.Color(255, 255, 255));
        lblMarca.setText("TALLER 3 HERMANOS");
        marca.add(lblMarca, java.awt.BorderLayout.PAGE_START);

        lblSubtitulo.setForeground(new java.awt.Color(215, 235, 232));
        lblSubtitulo.setText("Llantas y cámaras | ADMINISTRACION DEL TALLER");
        marca.add(lblSubtitulo, java.awt.BorderLayout.SOUTH);

        cabecera.add(marca, java.awt.BorderLayout.CENTER);

        btnSalir.setText("SALIR");
        btnSalir.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                salir(evt);
            }
        });
        cabecera.add(btnSalir, java.awt.BorderLayout.EAST);

        panelPrincipal.add(cabecera, java.awt.BorderLayout.NORTH);

        pestanasPrincipal.setBackground(new java.awt.Color(0, 153, 0));

        panelInicio.setBackground(new java.awt.Color(255, 255, 153));
        panelInicio.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelInicio.setLayout(new java.awt.BorderLayout(10, 10));

        filtrosInicio.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        lblInicio.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblInicio.setText("Panel de control");
        filtrosInicio.add(lblInicio);

        lblDesdeInicio.setText("Desde");
        filtrosInicio.add(lblDesdeInicio);

        txtInicioDesde.setColumns(12);
        filtrosInicio.add(txtInicioDesde);

        lblHastaInicio.setText("Hasta");
        filtrosInicio.add(lblHastaInicio);

        txtInicioHasta.setColumns(12);
        filtrosInicio.add(txtInicioHasta);

        btnInicio.setText("Actualizar");
        btnInicio.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                actualizarInicio(evt);
            }
        });
        filtrosInicio.add(btnInicio);

        panelInicio.add(filtrosInicio, java.awt.BorderLayout.NORTH);

        contenidoInicio.setLayout(new java.awt.BorderLayout(10, 10));

        indicadores.setLayout(new java.awt.GridLayout(2, 3, 12, 10));

        tarjetaVentas.setBackground(new java.awt.Color(232, 242, 241));
        tarjetaVentas.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tarjetaVentas.setLayout(new java.awt.BorderLayout(10, 10));

        tituloVentas.setText("Ventas del periodo");
        tarjetaVentas.add(tituloVentas, java.awt.BorderLayout.NORTH);

        valorVentas.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        valorVentas.setText("0");
        tarjetaVentas.add(valorVentas, java.awt.BorderLayout.CENTER);

        indicadores.add(tarjetaVentas);

        tarjetaCompras.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tarjetaCompras.setBackground(new java.awt.Color(232, 242, 241));
        tarjetaCompras.setLayout(new java.awt.BorderLayout(10, 10));

        tituloCompras.setText("Compras recibidas");
        tarjetaCompras.add(tituloCompras, java.awt.BorderLayout.NORTH);

        valorCompras.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        valorCompras.setText("0");
        tarjetaCompras.add(valorCompras, java.awt.BorderLayout.CENTER);

        indicadores.add(tarjetaCompras);

        tarjetaGastos.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tarjetaGastos.setBackground(new java.awt.Color(232, 242, 241));
        tarjetaGastos.setLayout(new java.awt.BorderLayout(10, 10));

        tituloGastos.setText("Gastos del periodo");
        tarjetaGastos.add(tituloGastos, java.awt.BorderLayout.NORTH);

        valorGastos.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        valorGastos.setText("0");
        tarjetaGastos.add(valorGastos, java.awt.BorderLayout.CENTER);

        indicadores.add(tarjetaGastos);

        tarjetaSaldo.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tarjetaSaldo.setBackground(new java.awt.Color(232, 242, 241));
        tarjetaSaldo.setLayout(new java.awt.BorderLayout(10, 10));

        tituloSaldo.setText("Flujo de caja del periodo");
        tarjetaSaldo.add(tituloSaldo, java.awt.BorderLayout.NORTH);

        valorSaldo.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        valorSaldo.setText("0");
        tarjetaSaldo.add(valorSaldo, java.awt.BorderLayout.CENTER);

        indicadores.add(tarjetaSaldo);

        tarjetaProductos.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tarjetaProductos.setBackground(new java.awt.Color(232, 242, 241));
        tarjetaProductos.setLayout(new java.awt.BorderLayout(10, 10));

        tituloProductos.setText("Productos activos / unidades");
        tarjetaProductos.add(tituloProductos, java.awt.BorderLayout.NORTH);

        valorProductos.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        valorProductos.setText("0");
        tarjetaProductos.add(valorProductos, java.awt.BorderLayout.CENTER);

        indicadores.add(tarjetaProductos);

        tarjetaBajo.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        tarjetaBajo.setBackground(new java.awt.Color(232, 242, 241));
        tarjetaBajo.setLayout(new java.awt.BorderLayout(10, 10));

        tituloBajo.setText("Productos en stock mínimo");
        tarjetaBajo.add(tituloBajo, java.awt.BorderLayout.NORTH);

        valorBajo.setFont(new java.awt.Font("SansSerif", 1, 24)); // NOI18N
        valorBajo.setText("0");
        tarjetaBajo.add(valorBajo, java.awt.BorderLayout.CENTER);

        indicadores.add(tarjetaBajo);

        contenidoInicio.add(indicadores, java.awt.BorderLayout.NORTH);

        resumenInicio.setLayout(new java.awt.GridLayout(1, 2, 12, 10));

        grafica.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        grafica.setLayout(new java.awt.BorderLayout(10, 10));

        tituloGrafica.setText("Ventas de los últimos 7 días del periodo");
        grafica.add(tituloGrafica, java.awt.BorderLayout.NORTH);

        barras.setLayout(new java.awt.GridLayout(7, 1, 12, 10));

        dia0.setLayout(new java.awt.BorderLayout(10, 10));

        lblDia0.setText("Día");
        dia0.add(lblDia0, java.awt.BorderLayout.WEST);

        barra0.setStringPainted(true);
        dia0.add(barra0, java.awt.BorderLayout.CENTER);

        barras.add(dia0);

        dia1.setLayout(new java.awt.BorderLayout(10, 10));

        lblDia1.setText("Día");
        dia1.add(lblDia1, java.awt.BorderLayout.WEST);

        barra1.setStringPainted(true);
        dia1.add(barra1, java.awt.BorderLayout.CENTER);

        barras.add(dia1);

        dia2.setLayout(new java.awt.BorderLayout(10, 10));

        lblDia2.setText("Día");
        dia2.add(lblDia2, java.awt.BorderLayout.WEST);

        barra2.setStringPainted(true);
        dia2.add(barra2, java.awt.BorderLayout.CENTER);

        barras.add(dia2);

        dia3.setLayout(new java.awt.BorderLayout(10, 10));

        lblDia3.setText("Día");
        dia3.add(lblDia3, java.awt.BorderLayout.WEST);

        barra3.setStringPainted(true);
        dia3.add(barra3, java.awt.BorderLayout.CENTER);

        barras.add(dia3);

        dia4.setLayout(new java.awt.BorderLayout(10, 10));

        lblDia4.setText("Día");
        dia4.add(lblDia4, java.awt.BorderLayout.WEST);

        barra4.setStringPainted(true);
        dia4.add(barra4, java.awt.BorderLayout.CENTER);

        barras.add(dia4);

        dia5.setLayout(new java.awt.BorderLayout(10, 10));

        lblDia5.setText("Día");
        dia5.add(lblDia5, java.awt.BorderLayout.WEST);

        barra5.setStringPainted(true);
        dia5.add(barra5, java.awt.BorderLayout.CENTER);

        barras.add(dia5);

        dia6.setLayout(new java.awt.BorderLayout(10, 10));

        lblDia6.setText("Día");
        dia6.add(lblDia6, java.awt.BorderLayout.WEST);

        barra6.setStringPainted(true);
        dia6.add(barra6, java.awt.BorderLayout.CENTER);

        barras.add(dia6);

        grafica.add(barras, java.awt.BorderLayout.CENTER);

        resumenInicio.add(grafica);

        alertasInicio.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        alertasInicio.setLayout(new java.awt.BorderLayout(10, 10));

        tituloAlertas.setText("Productos que necesitan reabastecimiento");
        alertasInicio.add(tituloAlertas, java.awt.BorderLayout.NORTH);

        scrolltablaAlertas.setViewportView(tablaAlertas);

        alertasInicio.add(scrolltablaAlertas, java.awt.BorderLayout.CENTER);

        resumenInicio.add(alertasInicio);

        contenidoInicio.add(resumenInicio, java.awt.BorderLayout.CENTER);

        panelInicio.add(contenidoInicio, java.awt.BorderLayout.CENTER);
        panelInicio.add(ayudaInicio, java.awt.BorderLayout.SOUTH);

        pestanasPrincipal.addTab("INICIO", panelInicio);

        panelProductos.setBackground(new java.awt.Color(102, 255, 102));
        panelProductos.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelProductos.setLayout(new java.awt.BorderLayout(10, 10));

        superiorpanelProductos.setLayout(new java.awt.BorderLayout(10, 10));

        titulopanelProductos.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        titulopanelProductos.setText("Catálogo de productos");
        superiorpanelProductos.add(titulopanelProductos, java.awt.BorderLayout.NORTH);

        campospanelProductos.setLayout(new java.awt.GridLayout(0, 3, 12, 10));

        campotxtCodigo.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtCodigo.setText("Código");
        campotxtCodigo.add(lbltxtCodigo, java.awt.BorderLayout.NORTH);

        txtCodigo.setColumns(12);
        campotxtCodigo.add(txtCodigo, java.awt.BorderLayout.CENTER);

        campospanelProductos.add(campotxtCodigo);

        campotxtNombre.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtNombre.setText("Nombre / descripción");
        campotxtNombre.add(lbltxtNombre, java.awt.BorderLayout.NORTH);

        txtNombre.setColumns(12);
        campotxtNombre.add(txtNombre, java.awt.BorderLayout.CENTER);

        campospanelProductos.add(campotxtNombre);

        campotxtMedida.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtMedida.setText("Medida");
        campotxtMedida.add(lbltxtMedida, java.awt.BorderLayout.NORTH);

        txtMedida.setColumns(12);
        campotxtMedida.add(txtMedida, java.awt.BorderLayout.CENTER);

        campospanelProductos.add(campotxtMedida);

        campotxtMarca.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtMarca.setText("Marca");
        campotxtMarca.add(lbltxtMarca, java.awt.BorderLayout.NORTH);

        txtMarca.setColumns(12);
        campotxtMarca.add(txtMarca, java.awt.BorderLayout.CENTER);

        campospanelProductos.add(campotxtMarca);

        campocmbCategoria.setLayout(new java.awt.BorderLayout(10, 10));

        lblcmbCategoria.setText("Categoría");
        campocmbCategoria.add(lblcmbCategoria, java.awt.BorderLayout.NORTH);

        cmbCategoria.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Cámaras", "Llantas nuevas", "Llantas usadas", "Servicios" }));
        campocmbCategoria.add(cmbCategoria, java.awt.BorderLayout.CENTER);

        campospanelProductos.add(campocmbCategoria);

        campocmbCondicion.setLayout(new java.awt.BorderLayout(10, 10));

        lblcmbCondicion.setText("Condición");
        campocmbCondicion.add(lblcmbCondicion, java.awt.BorderLayout.NORTH);

        cmbCondicion.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Nueva", "Usada" }));
        campocmbCondicion.add(cmbCondicion, java.awt.BorderLayout.CENTER);

        campospanelProductos.add(campocmbCondicion);

        campotxtPrecio.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtPrecio.setText("Precio de venta ($)");
        campotxtPrecio.add(lbltxtPrecio, java.awt.BorderLayout.NORTH);

        txtPrecio.setColumns(12);
        txtPrecio.setText("0.00");
        campotxtPrecio.add(txtPrecio, java.awt.BorderLayout.CENTER);

        campospanelProductos.add(campotxtPrecio);

        campotxtCantidad.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtCantidad.setText("Existencia inicial (solo al registrar)");
        campotxtCantidad.add(lbltxtCantidad, java.awt.BorderLayout.NORTH);

        txtCantidad.setColumns(12);
        txtCantidad.setText("0");
        campotxtCantidad.add(txtCantidad, java.awt.BorderLayout.CENTER);

        campospanelProductos.add(campotxtCantidad);

        campotxtMinimo.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtMinimo.setText("Stock mínimo");
        campotxtMinimo.add(lbltxtMinimo, java.awt.BorderLayout.NORTH);

        txtMinimo.setColumns(12);
        txtMinimo.setText("0");
        campotxtMinimo.add(txtMinimo, java.awt.BorderLayout.CENTER);

        campospanelProductos.add(campotxtMinimo);

        superiorpanelProductos.add(campospanelProductos, java.awt.BorderLayout.CENTER);

        accionespanelProductos.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        btnAltaProducto.setText("Registrar");
        btnAltaProducto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                altaProducto(evt);
            }
        });
        accionespanelProductos.add(btnAltaProducto);

        btnBuscarProducto.setText("Buscar código");
        btnBuscarProducto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                buscarProducto(evt);
            }
        });
        accionespanelProductos.add(btnBuscarProducto);

        btnModificarProducto.setText("Modificar");
        btnModificarProducto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                modificarProducto(evt);
            }
        });
        accionespanelProductos.add(btnModificarProducto);

        btnBajaProducto.setText("Desactivar");
        btnBajaProducto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bajaProducto(evt);
            }
        });
        accionespanelProductos.add(btnBajaProducto);

        btnLimpiarProducto.setText("Limpiar");
        btnLimpiarProducto.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                limpiarProducto(evt);
            }
        });
        accionespanelProductos.add(btnLimpiarProducto);

        superiorpanelProductos.add(accionespanelProductos, java.awt.BorderLayout.SOUTH);

        panelProductos.add(superiorpanelProductos, java.awt.BorderLayout.NORTH);

        scrolltablaProductos.setViewportView(tablaProductos);

        panelProductos.add(scrolltablaProductos, java.awt.BorderLayout.CENTER);
        panelProductos.add(ayudaProductos, java.awt.BorderLayout.SOUTH);

        pestanasPrincipal.addTab("PRODUCTOS", panelProductos);

        panelInventario.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelInventario.setLayout(new java.awt.BorderLayout(10, 10));

        filtrosInventario.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        tituloInventario.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        tituloInventario.setText("Inventario");
        filtrosInventario.add(tituloInventario);

        lblFiltroCodigo.setText("Código / nombre");
        filtrosInventario.add(lblFiltroCodigo);

        txtFiltroInventario.setColumns(12);
        filtrosInventario.add(txtFiltroInventario);

        cmbFiltroInventario.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Todas", "Cámaras", "Llantas nuevas", "Llantas usadas" }));
        filtrosInventario.add(cmbFiltroInventario);

        chkMinimo.setText("Solo bajo stock");
        filtrosInventario.add(chkMinimo);

        btnInventario.setText("Consultar");
        btnInventario.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                actualizarInventario(evt);
            }
        });
        filtrosInventario.add(btnInventario);

        panelInventario.add(filtrosInventario, java.awt.BorderLayout.NORTH);

        pestanasInventario.setBackground(new java.awt.Color(102, 255, 102));

        listaExistencias.setLayout(new java.awt.BorderLayout(10, 10));

        scrolltablaInventario.setViewportView(tablaInventario);

        listaExistencias.add(scrolltablaInventario, java.awt.BorderLayout.CENTER);

        pestanasInventario.addTab("Existencias", listaExistencias);

        listaMovimientos.setLayout(new java.awt.BorderLayout(10, 10));

        scrolltablaMovInventario.setViewportView(tablaMovInventario);

        listaMovimientos.add(scrolltablaMovInventario, java.awt.BorderLayout.CENTER);

        pestanasInventario.addTab("Historial de movimientos", listaMovimientos);

        panelInventario.add(pestanasInventario, java.awt.BorderLayout.CENTER);

        lblResumenInventario.setText("Sin productos registrados.");
        panelInventario.add(lblResumenInventario, java.awt.BorderLayout.SOUTH);

        pestanasPrincipal.addTab("INVENTARIO", panelInventario);

        panelProveedores.setBackground(new java.awt.Color(0, 204, 204));
        panelProveedores.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelProveedores.setLayout(new java.awt.BorderLayout(10, 10));

        superiorpanelProveedores.setLayout(new java.awt.BorderLayout(10, 10));

        titulopanelProveedores.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        titulopanelProveedores.setText("Proveedores");
        superiorpanelProveedores.add(titulopanelProveedores, java.awt.BorderLayout.NORTH);

        campospanelProveedores.setLayout(new java.awt.GridLayout(0, 3, 12, 10));

        campotxtProveedorCodigo.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtProveedorCodigo.setText("Código");
        campotxtProveedorCodigo.add(lbltxtProveedorCodigo, java.awt.BorderLayout.NORTH);

        txtProveedorCodigo.setColumns(12);
        campotxtProveedorCodigo.add(txtProveedorCodigo, java.awt.BorderLayout.CENTER);

        campospanelProveedores.add(campotxtProveedorCodigo);

        campotxtProveedorNombre.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtProveedorNombre.setText("Nombre / razón social");
        campotxtProveedorNombre.add(lbltxtProveedorNombre, java.awt.BorderLayout.NORTH);

        txtProveedorNombre.setColumns(12);
        campotxtProveedorNombre.add(txtProveedorNombre, java.awt.BorderLayout.CENTER);

        campospanelProveedores.add(campotxtProveedorNombre);

        campotxtProveedorTelefono.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtProveedorTelefono.setText("Teléfono (opcional)");
        campotxtProveedorTelefono.add(lbltxtProveedorTelefono, java.awt.BorderLayout.NORTH);

        txtProveedorTelefono.setColumns(12);
        campotxtProveedorTelefono.add(txtProveedorTelefono, java.awt.BorderLayout.CENTER);

        campospanelProveedores.add(campotxtProveedorTelefono);

        campotxtProveedorDireccion.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtProveedorDireccion.setText("Dirección (opcional)");
        campotxtProveedorDireccion.add(lbltxtProveedorDireccion, java.awt.BorderLayout.NORTH);

        txtProveedorDireccion.setColumns(12);
        campotxtProveedorDireccion.add(txtProveedorDireccion, java.awt.BorderLayout.CENTER);

        campospanelProveedores.add(campotxtProveedorDireccion);

        superiorpanelProveedores.add(campospanelProveedores, java.awt.BorderLayout.CENTER);

        accionespanelProveedores.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        btnAltaProveedor.setText("Registrar");
        btnAltaProveedor.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                altaProveedor(evt);
            }
        });
        accionespanelProveedores.add(btnAltaProveedor);

        btnBuscarProveedor.setText("Buscar código");
        btnBuscarProveedor.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                buscarProveedor(evt);
            }
        });
        accionespanelProveedores.add(btnBuscarProveedor);

        btnModificarProveedor.setText("Modificar");
        btnModificarProveedor.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                modificarProveedor(evt);
            }
        });
        accionespanelProveedores.add(btnModificarProveedor);

        btnBajaProveedor.setText("Desactivar");
        btnBajaProveedor.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                bajaProveedor(evt);
            }
        });
        accionespanelProveedores.add(btnBajaProveedor);

        btnLimpiarProveedor.setText("Limpiar");
        btnLimpiarProveedor.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                limpiarProveedor(evt);
            }
        });
        accionespanelProveedores.add(btnLimpiarProveedor);

        superiorpanelProveedores.add(accionespanelProveedores, java.awt.BorderLayout.SOUTH);

        panelProveedores.add(superiorpanelProveedores, java.awt.BorderLayout.NORTH);

        scrolltablaProveedores.setViewportView(tablaProveedores);

        panelProveedores.add(scrolltablaProveedores, java.awt.BorderLayout.CENTER);

        pestanasPrincipal.addTab("PROVEEDORES", panelProveedores);

        panelCompra.setBackground(new java.awt.Color(255, 153, 153));
        panelCompra.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelCompra.setLayout(new java.awt.BorderLayout(10, 10));

        superiorpanelCompra.setLayout(new java.awt.BorderLayout(10, 10));

        titulopanelCompra.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        titulopanelCompra.setText("Compras de mercancía · recepción y pago de contado");
        superiorpanelCompra.add(titulopanelCompra, java.awt.BorderLayout.NORTH);

        campospanelCompra.setLayout(new java.awt.GridLayout(0, 3, 12, 10));

        campotxtFechaCompra.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtFechaCompra.setText("Fecha (aaaa-mm-dd)");
        campotxtFechaCompra.add(lbltxtFechaCompra, java.awt.BorderLayout.NORTH);

        txtFechaCompra.setColumns(12);
        campotxtFechaCompra.add(txtFechaCompra, java.awt.BorderLayout.CENTER);

        campospanelCompra.add(campotxtFechaCompra);

        campocmbProveedorCompra.setLayout(new java.awt.BorderLayout(10, 10));

        lblcmbProveedorCompra.setText("Proveedor");
        campocmbProveedorCompra.add(lblcmbProveedorCompra, java.awt.BorderLayout.NORTH);

        campocmbProveedorCompra.add(cmbProveedorCompra, java.awt.BorderLayout.CENTER);

        campospanelCompra.add(campocmbProveedorCompra);

        superiorpanelCompra.add(campospanelCompra, java.awt.BorderLayout.CENTER);

        renglonCompra.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        lblProductoCompra.setText("Producto");
        renglonCompra.add(lblProductoCompra);

        renglonCompra.add(cmbProductoCompra);

        lblCantidadCompra.setText("Cantidad");
        renglonCompra.add(lblCantidadCompra);

        txtCantidadCompra.setColumns(12);
        txtCantidadCompra.setText("1");
        renglonCompra.add(txtCantidadCompra);

        lblCostoCompra.setText("Costo unitario ($)");
        renglonCompra.add(lblCostoCompra);

        txtCostoCompra.setColumns(12);
        txtCostoCompra.setText("0.00");
        renglonCompra.add(txtCostoCompra);

        btnAgregarCompra.setText("Agregar producto");
        btnAgregarCompra.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                agregarCompra(evt);
            }
        });
        renglonCompra.add(btnAgregarCompra);

        superiorpanelCompra.add(renglonCompra, java.awt.BorderLayout.SOUTH);

        panelCompra.add(superiorpanelCompra, java.awt.BorderLayout.NORTH);

        panelDetalleCompra.setLayout(new java.awt.BorderLayout(10, 10));

        scrolltablaDetalleCompra.setViewportView(tablaDetalleCompra);

        panelDetalleCompra.add(scrolltablaDetalleCompra, java.awt.BorderLayout.CENTER);

        pestanasCompra.addTab("Detalle por confirmar", panelDetalleCompra);

        historialCompra.setLayout(new java.awt.BorderLayout(10, 10));

        scrolltablaHistorialCompra.setViewportView(tablaHistorialCompra);

        historialCompra.add(scrolltablaHistorialCompra, java.awt.BorderLayout.CENTER);

        pestanasCompra.addTab("Historial", historialCompra);

        panelCompra.add(pestanasCompra, java.awt.BorderLayout.CENTER);

        confirmacionCompra.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        lblTotalCompra.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblTotalCompra.setText("Total: $0.00");
        confirmacionCompra.add(lblTotalCompra);

        btnConfirmarCompra.setText("Confirmar compra recibida");
        btnConfirmarCompra.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                confirmarCompra(evt);
            }
        });
        confirmacionCompra.add(btnConfirmarCompra);

        btnQuitarCompra.setText("Quitar seleccionado");
        btnQuitarCompra.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                quitarCompra(evt);
            }
        });
        confirmacionCompra.add(btnQuitarCompra);

        btnCancelarCompra.setText("Vaciar detalle");
        btnCancelarCompra.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                vaciarCompra(evt);
            }
        });
        confirmacionCompra.add(btnCancelarCompra);

        panelCompra.add(confirmacionCompra, java.awt.BorderLayout.SOUTH);

        pestanasPrincipal.addTab("COMPRAS", panelCompra);

        panelVenta.setBackground(new java.awt.Color(0, 204, 51));
        panelVenta.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelVenta.setLayout(new java.awt.BorderLayout(10, 10));

        superiorpanelVenta.setLayout(new java.awt.BorderLayout(10, 10));

        titulopanelVenta.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        titulopanelVenta.setText("Ventas · cobro de contado y salida de inventario");
        superiorpanelVenta.add(titulopanelVenta, java.awt.BorderLayout.NORTH);

        campospanelVenta.setLayout(new java.awt.GridLayout(0, 3, 12, 10));

        campotxtFechaVenta.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtFechaVenta.setText("Fecha (aaaa-mm-dd)");
        campotxtFechaVenta.add(lbltxtFechaVenta, java.awt.BorderLayout.NORTH);

        txtFechaVenta.setColumns(12);
        campotxtFechaVenta.add(txtFechaVenta, java.awt.BorderLayout.CENTER);

        campospanelVenta.add(campotxtFechaVenta);

        campotxtClienteVenta.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtClienteVenta.setText("Cliente (opcional)");
        campotxtClienteVenta.add(lbltxtClienteVenta, java.awt.BorderLayout.NORTH);

        txtClienteVenta.setColumns(12);
        campotxtClienteVenta.add(txtClienteVenta, java.awt.BorderLayout.CENTER);

        campospanelVenta.add(campotxtClienteVenta);

        campotxtResponsableVenta.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtResponsableVenta.setText("Trabajador responsable");
        campotxtResponsableVenta.add(lbltxtResponsableVenta, java.awt.BorderLayout.NORTH);

        txtResponsableVenta.setColumns(12);
        campotxtResponsableVenta.add(txtResponsableVenta, java.awt.BorderLayout.CENTER);

        campospanelVenta.add(campotxtResponsableVenta);

        superiorpanelVenta.add(campospanelVenta, java.awt.BorderLayout.CENTER);

        renglonVenta.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        lblProductoVenta.setText("Producto");
        renglonVenta.add(lblProductoVenta);

        renglonVenta.add(cmbProductoVenta);

        lblCantidadVenta.setText("Cantidad");
        renglonVenta.add(lblCantidadVenta);

        txtCantidadVenta.setColumns(12);
        txtCantidadVenta.setText("1");
        renglonVenta.add(txtCantidadVenta);

        btnAgregarVenta.setText("Agregar producto");
        btnAgregarVenta.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                agregarVenta(evt);
            }
        });
        renglonVenta.add(btnAgregarVenta);

        superiorpanelVenta.add(renglonVenta, java.awt.BorderLayout.SOUTH);

        panelVenta.add(superiorpanelVenta, java.awt.BorderLayout.NORTH);

        panelDetalleVenta.setLayout(new java.awt.BorderLayout(10, 10));

        scrolltablaDetalleVenta.setViewportView(tablaDetalleVenta);

        panelDetalleVenta.add(scrolltablaDetalleVenta, java.awt.BorderLayout.CENTER);

        pestanasVenta.addTab("Detalle por confirmar", panelDetalleVenta);

        historialVenta.setLayout(new java.awt.BorderLayout(10, 10));

        scrolltablaHistorialVenta.setViewportView(tablaHistorialVenta);

        historialVenta.add(scrolltablaHistorialVenta, java.awt.BorderLayout.CENTER);

        pestanasVenta.addTab("Historial", historialVenta);

        panelVenta.add(pestanasVenta, java.awt.BorderLayout.CENTER);

        confirmacionVenta.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        lblTotalVenta.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        lblTotalVenta.setText("Total: $0.00");
        confirmacionVenta.add(lblTotalVenta);

        btnConfirmarVenta.setText("Confirmar venta");
        btnConfirmarVenta.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                confirmarVenta(evt);
            }
        });
        confirmacionVenta.add(btnConfirmarVenta);

        btnQuitarVenta.setText("Quitar seleccionado");
        btnQuitarVenta.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                quitarVenta(evt);
            }
        });
        confirmacionVenta.add(btnQuitarVenta);

        btnCancelarVenta.setText("Vaciar detalle");
        btnCancelarVenta.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                vaciarVenta(evt);
            }
        });
        confirmacionVenta.add(btnCancelarVenta);

        panelVenta.add(confirmacionVenta, java.awt.BorderLayout.SOUTH);

        pestanasPrincipal.addTab("VENTAS", panelVenta);

        panelCaja.setBackground(new java.awt.Color(153, 153, 153));
        panelCaja.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelCaja.setLayout(new java.awt.BorderLayout(10, 10));

        superiorpanelCaja.setLayout(new java.awt.BorderLayout(10, 10));

        titulopanelCaja.setBackground(new java.awt.Color(0, 255, 102));
        titulopanelCaja.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        titulopanelCaja.setText("Caja y gastos");
        superiorpanelCaja.add(titulopanelCaja, java.awt.BorderLayout.NORTH);

        campospanelCaja.setLayout(new java.awt.GridLayout(0, 3, 12, 10));

        campotxtFechaCaja.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtFechaCaja.setText("Fecha (aaaa-mm-dd)");
        campotxtFechaCaja.add(lbltxtFechaCaja, java.awt.BorderLayout.NORTH);

        txtFechaCaja.setColumns(12);
        campotxtFechaCaja.add(txtFechaCaja, java.awt.BorderLayout.CENTER);

        campospanelCaja.add(campotxtFechaCaja);

        campocmbTipoCaja.setLayout(new java.awt.BorderLayout(10, 10));

        lblcmbTipoCaja.setText("Tipo de movimiento");
        campocmbTipoCaja.add(lblcmbTipoCaja, java.awt.BorderLayout.NORTH);

        cmbTipoCaja.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Gasto", "Otra entrada", "Otra salida" }));
        campocmbTipoCaja.add(cmbTipoCaja, java.awt.BorderLayout.CENTER);

        campospanelCaja.add(campocmbTipoCaja);

        campotxtConceptoCaja.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtConceptoCaja.setText("Concepto");
        campotxtConceptoCaja.add(lbltxtConceptoCaja, java.awt.BorderLayout.NORTH);

        txtConceptoCaja.setColumns(12);
        campotxtConceptoCaja.add(txtConceptoCaja, java.awt.BorderLayout.CENTER);

        campospanelCaja.add(campotxtConceptoCaja);

        campotxtImporteCaja.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtImporteCaja.setText("Importe ($)");
        campotxtImporteCaja.add(lbltxtImporteCaja, java.awt.BorderLayout.NORTH);

        txtImporteCaja.setColumns(12);
        txtImporteCaja.setText("0.00");
        campotxtImporteCaja.add(txtImporteCaja, java.awt.BorderLayout.CENTER);

        campospanelCaja.add(campotxtImporteCaja);

        superiorpanelCaja.add(campospanelCaja, java.awt.BorderLayout.CENTER);

        accionespanelCaja.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        btnCaja.setText("Registrar movimiento");
        btnCaja.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                registrarCaja(evt);
            }
        });
        accionespanelCaja.add(btnCaja);

        superiorpanelCaja.add(accionespanelCaja, java.awt.BorderLayout.SOUTH);

        panelCaja.add(superiorpanelCaja, java.awt.BorderLayout.NORTH);

        scrolltablaCaja.setViewportView(tablaCaja);

        panelCaja.add(scrolltablaCaja, java.awt.BorderLayout.CENTER);
        panelCaja.add(lblSaldoCaja, java.awt.BorderLayout.SOUTH);

        pestanasPrincipal.addTab("CAJA Y GASTOS", panelCaja);

        panelReportes.setBackground(new java.awt.Color(153, 153, 255));
        panelReportes.setBorder(javax.swing.BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panelReportes.setLayout(new java.awt.BorderLayout(10, 10));

        cabeceraReportes.setBackground(new java.awt.Color(0, 204, 153));
        cabeceraReportes.setLayout(new java.awt.BorderLayout(10, 10));

        tituloReportes.setFont(new java.awt.Font("SansSerif", 1, 18)); // NOI18N
        tituloReportes.setText("Consultas y reportes");
        cabeceraReportes.add(tituloReportes, java.awt.BorderLayout.NORTH);

        filtrosReportes.setLayout(new java.awt.GridLayout(2, 3, 12, 10));

        campocmbReporte.setLayout(new java.awt.BorderLayout(10, 10));

        lblcmbReporte.setText("Reporte");
        campocmbReporte.add(lblcmbReporte, java.awt.BorderLayout.NORTH);

        cmbReporte.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Productos", "Compras", "Ventas", "Gastos", "Caja", "Inventario" }));
        campocmbReporte.add(cmbReporte, java.awt.BorderLayout.CENTER);

        filtrosReportes.add(campocmbReporte);

        campotxtReporteDesde.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtReporteDesde.setText("Desde (aaaa-mm-dd)");
        campotxtReporteDesde.add(lbltxtReporteDesde, java.awt.BorderLayout.NORTH);

        txtReporteDesde.setColumns(12);
        campotxtReporteDesde.add(txtReporteDesde, java.awt.BorderLayout.CENTER);

        filtrosReportes.add(campotxtReporteDesde);

        campotxtReporteHasta.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtReporteHasta.setText("Hasta (aaaa-mm-dd)");
        campotxtReporteHasta.add(lbltxtReporteHasta, java.awt.BorderLayout.NORTH);

        txtReporteHasta.setColumns(12);
        campotxtReporteHasta.add(txtReporteHasta, java.awt.BorderLayout.CENTER);

        filtrosReportes.add(campotxtReporteHasta);

        campotxtReporteCodigo.setLayout(new java.awt.BorderLayout(10, 10));

        lbltxtReporteCodigo.setText("Código de producto (opcional)");
        campotxtReporteCodigo.add(lbltxtReporteCodigo, java.awt.BorderLayout.NORTH);

        txtReporteCodigo.setColumns(12);
        campotxtReporteCodigo.add(txtReporteCodigo, java.awt.BorderLayout.CENTER);

        filtrosReportes.add(campotxtReporteCodigo);

        campocmbReporteCategoria.setLayout(new java.awt.BorderLayout(10, 10));

        lblcmbReporteCategoria.setText("Categoría");
        campocmbReporteCategoria.add(lblcmbReporteCategoria, java.awt.BorderLayout.NORTH);

        cmbReporteCategoria.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Todas", "Cámaras", "Llantas nuevas", "Llantas usadas", "Servicios" }));
        campocmbReporteCategoria.add(cmbReporteCategoria, java.awt.BorderLayout.CENTER);

        filtrosReportes.add(campocmbReporteCategoria);

        botonesReporte.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 8, 8));

        btnReporte.setText("Consultar");
        btnReporte.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                consultarReporte(evt);
            }
        });
        botonesReporte.add(btnReporte);

        btnImprimir.setText("Imprimir tabla");
        btnImprimir.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                imprimirReporte(evt);
            }
        });
        botonesReporte.add(btnImprimir);

        filtrosReportes.add(botonesReporte);

        cabeceraReportes.add(filtrosReportes, java.awt.BorderLayout.CENTER);

        panelReportes.add(cabeceraReportes, java.awt.BorderLayout.NORTH);

        scrolltablaReporte.setViewportView(tablaReporte);

        panelReportes.add(scrolltablaReporte, java.awt.BorderLayout.CENTER);
        panelReportes.add(lblResumenReporte, java.awt.BorderLayout.SOUTH);

        pestanasPrincipal.addTab("CONSULTAS", panelReportes);

        panelPrincipal.add(pestanasPrincipal, java.awt.BorderLayout.CENTER);

        lblEstado.setBorder(javax.swing.BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panelPrincipal.add(lblEstado, java.awt.BorderLayout.SOUTH);

        getContentPane().add(panelPrincipal, java.awt.BorderLayout.CENTER);

        pack();
        setLocationRelativeTo(null);
    }// </editor-fold>//GEN-END:initComponents

    private void actualizarInicio(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_actualizarInicio
        ejecutar(() -> actualizarInicio());
    }//GEN-LAST:event_actualizarInicio

    private void altaProducto(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_altaProducto
        ejecutar(() -> altaProducto());
    }//GEN-LAST:event_altaProducto

    private void buscarProducto(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_buscarProducto
        ejecutar(() -> buscarProducto());
    }//GEN-LAST:event_buscarProducto

    private void modificarProducto(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_modificarProducto
        ejecutar(() -> modificarProducto());
    }//GEN-LAST:event_modificarProducto

    private void bajaProducto(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bajaProducto
        ejecutar(() -> bajaProducto());
    }//GEN-LAST:event_bajaProducto

    private void limpiarProducto(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_limpiarProducto
        ejecutar(() -> limpiarProducto());
    }//GEN-LAST:event_limpiarProducto

    private void actualizarInventario(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_actualizarInventario
        ejecutar(() -> actualizarInventario());
    }//GEN-LAST:event_actualizarInventario

    private void altaProveedor(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_altaProveedor
        ejecutar(() -> altaProveedor());
    }//GEN-LAST:event_altaProveedor

    private void buscarProveedor(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_buscarProveedor
        ejecutar(() -> buscarProveedor());
    }//GEN-LAST:event_buscarProveedor

    private void modificarProveedor(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_modificarProveedor
        ejecutar(() -> modificarProveedor());
    }//GEN-LAST:event_modificarProveedor

    private void bajaProveedor(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_bajaProveedor
        ejecutar(() -> bajaProveedor());
    }//GEN-LAST:event_bajaProveedor

    private void limpiarProveedor(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_limpiarProveedor
        ejecutar(() -> limpiarProveedor());
    }//GEN-LAST:event_limpiarProveedor

    private void agregarCompra(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_agregarCompra
        ejecutar(() -> agregarCompra());
    }//GEN-LAST:event_agregarCompra

    private void confirmarCompra(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_confirmarCompra
        ejecutar(() -> confirmarCompra());
    }//GEN-LAST:event_confirmarCompra

    private void quitarCompra(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_quitarCompra
        ejecutar(() -> quitarCompra());
    }//GEN-LAST:event_quitarCompra

    private void vaciarCompra(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_vaciarCompra
        ejecutar(() -> vaciarCompra());
    }//GEN-LAST:event_vaciarCompra

    private void agregarVenta(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_agregarVenta
        ejecutar(() -> agregarVenta());
    }//GEN-LAST:event_agregarVenta

    private void confirmarVenta(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_confirmarVenta
        ejecutar(() -> confirmarVenta());
    }//GEN-LAST:event_confirmarVenta

    private void quitarVenta(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_quitarVenta
        ejecutar(() -> quitarVenta());
    }//GEN-LAST:event_quitarVenta

    private void vaciarVenta(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_vaciarVenta
        ejecutar(() -> vaciarVenta());
    }//GEN-LAST:event_vaciarVenta

    private void registrarCaja(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_registrarCaja
        ejecutar(() -> registrarCaja());
    }//GEN-LAST:event_registrarCaja

    private void consultarReporte(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_consultarReporte
        ejecutar(() -> consultarReporte());
    }//GEN-LAST:event_consultarReporte

    private void imprimirReporte(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_imprimirReporte
        ejecutar(() -> imprimirReporte());
    }//GEN-LAST:event_imprimirReporte

    private void salir(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_salir
        ejecutar(() -> salir());
    }//GEN-LAST:event_salir

    private void formWindowClosing(java.awt.event.WindowEvent evt) {//GEN-FIRST:event_formWindowClosing
        salir();
    }//GEN-LAST:event_formWindowClosing

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPanel accionespanelCaja;
    private javax.swing.JPanel accionespanelProductos;
    private javax.swing.JPanel accionespanelProveedores;
    private javax.swing.JPanel alertasInicio;
    private javax.swing.JLabel ayudaInicio;
    private javax.swing.JLabel ayudaProductos;
    private javax.swing.JProgressBar barra0;
    private javax.swing.JProgressBar barra1;
    private javax.swing.JProgressBar barra2;
    private javax.swing.JProgressBar barra3;
    private javax.swing.JProgressBar barra4;
    private javax.swing.JProgressBar barra5;
    private javax.swing.JProgressBar barra6;
    private javax.swing.JPanel barras;
    private javax.swing.JPanel botonesReporte;
    private javax.swing.JButton btnAgregarCompra;
    private javax.swing.JButton btnAgregarVenta;
    private javax.swing.JButton btnAltaProducto;
    private javax.swing.JButton btnAltaProveedor;
    private javax.swing.JButton btnBajaProducto;
    private javax.swing.JButton btnBajaProveedor;
    private javax.swing.JButton btnBuscarProducto;
    private javax.swing.JButton btnBuscarProveedor;
    private javax.swing.JButton btnCaja;
    private javax.swing.JButton btnCancelarCompra;
    private javax.swing.JButton btnCancelarVenta;
    private javax.swing.JButton btnConfirmarCompra;
    private javax.swing.JButton btnConfirmarVenta;
    private javax.swing.JButton btnImprimir;
    private javax.swing.JButton btnInicio;
    private javax.swing.JButton btnInventario;
    private javax.swing.JButton btnLimpiarProducto;
    private javax.swing.JButton btnLimpiarProveedor;
    private javax.swing.JButton btnModificarProducto;
    private javax.swing.JButton btnModificarProveedor;
    private javax.swing.JButton btnQuitarCompra;
    private javax.swing.JButton btnQuitarVenta;
    private javax.swing.JButton btnReporte;
    private javax.swing.JButton btnSalir;
    private javax.swing.JPanel cabecera;
    private javax.swing.JPanel cabeceraReportes;
    private javax.swing.JPanel campocmbCategoria;
    private javax.swing.JPanel campocmbCondicion;
    private javax.swing.JPanel campocmbProveedorCompra;
    private javax.swing.JPanel campocmbReporte;
    private javax.swing.JPanel campocmbReporteCategoria;
    private javax.swing.JPanel campocmbTipoCaja;
    private javax.swing.JPanel campospanelCaja;
    private javax.swing.JPanel campospanelCompra;
    private javax.swing.JPanel campospanelProductos;
    private javax.swing.JPanel campospanelProveedores;
    private javax.swing.JPanel campospanelVenta;
    private javax.swing.JPanel campotxtCantidad;
    private javax.swing.JPanel campotxtClienteVenta;
    private javax.swing.JPanel campotxtCodigo;
    private javax.swing.JPanel campotxtConceptoCaja;
    private javax.swing.JPanel campotxtFechaCaja;
    private javax.swing.JPanel campotxtFechaCompra;
    private javax.swing.JPanel campotxtFechaVenta;
    private javax.swing.JPanel campotxtImporteCaja;
    private javax.swing.JPanel campotxtMarca;
    private javax.swing.JPanel campotxtMedida;
    private javax.swing.JPanel campotxtMinimo;
    private javax.swing.JPanel campotxtNombre;
    private javax.swing.JPanel campotxtPrecio;
    private javax.swing.JPanel campotxtProveedorCodigo;
    private javax.swing.JPanel campotxtProveedorDireccion;
    private javax.swing.JPanel campotxtProveedorNombre;
    private javax.swing.JPanel campotxtProveedorTelefono;
    private javax.swing.JPanel campotxtReporteCodigo;
    private javax.swing.JPanel campotxtReporteDesde;
    private javax.swing.JPanel campotxtReporteHasta;
    private javax.swing.JPanel campotxtResponsableVenta;
    private javax.swing.JCheckBox chkMinimo;
    private javax.swing.JComboBox cmbCategoria;
    private javax.swing.JComboBox cmbCondicion;
    private javax.swing.JComboBox cmbFiltroInventario;
    private javax.swing.JComboBox cmbProductoCompra;
    private javax.swing.JComboBox cmbProductoVenta;
    private javax.swing.JComboBox cmbProveedorCompra;
    private javax.swing.JComboBox cmbReporte;
    private javax.swing.JComboBox cmbReporteCategoria;
    private javax.swing.JComboBox cmbTipoCaja;
    private javax.swing.JPanel confirmacionCompra;
    private javax.swing.JPanel confirmacionVenta;
    private javax.swing.JPanel contenidoInicio;
    private javax.swing.JPanel dia0;
    private javax.swing.JPanel dia1;
    private javax.swing.JPanel dia2;
    private javax.swing.JPanel dia3;
    private javax.swing.JPanel dia4;
    private javax.swing.JPanel dia5;
    private javax.swing.JPanel dia6;
    private javax.swing.JPanel filtrosInicio;
    private javax.swing.JPanel filtrosInventario;
    private javax.swing.JPanel filtrosReportes;
    private javax.swing.JPanel grafica;
    private javax.swing.JPanel historialCompra;
    private javax.swing.JPanel historialVenta;
    private javax.swing.JPanel indicadores;
    private javax.swing.JLabel lblCantidadCompra;
    private javax.swing.JLabel lblCantidadVenta;
    private javax.swing.JLabel lblCostoCompra;
    private javax.swing.JLabel lblDesdeInicio;
    private javax.swing.JLabel lblDia0;
    private javax.swing.JLabel lblDia1;
    private javax.swing.JLabel lblDia2;
    private javax.swing.JLabel lblDia3;
    private javax.swing.JLabel lblDia4;
    private javax.swing.JLabel lblDia5;
    private javax.swing.JLabel lblDia6;
    private javax.swing.JLabel lblEstado;
    private javax.swing.JLabel lblFiltroCodigo;
    private javax.swing.JLabel lblHastaInicio;
    private javax.swing.JLabel lblInicio;
    private javax.swing.JLabel lblMarca;
    private javax.swing.JLabel lblProductoCompra;
    private javax.swing.JLabel lblProductoVenta;
    private javax.swing.JLabel lblResumenInventario;
    private javax.swing.JLabel lblResumenReporte;
    private javax.swing.JLabel lblSaldoCaja;
    private javax.swing.JLabel lblSubtitulo;
    private javax.swing.JLabel lblTotalCompra;
    private javax.swing.JLabel lblTotalVenta;
    private javax.swing.JLabel lblcmbCategoria;
    private javax.swing.JLabel lblcmbCondicion;
    private javax.swing.JLabel lblcmbProveedorCompra;
    private javax.swing.JLabel lblcmbReporte;
    private javax.swing.JLabel lblcmbReporteCategoria;
    private javax.swing.JLabel lblcmbTipoCaja;
    private javax.swing.JLabel lbltxtCantidad;
    private javax.swing.JLabel lbltxtClienteVenta;
    private javax.swing.JLabel lbltxtCodigo;
    private javax.swing.JLabel lbltxtConceptoCaja;
    private javax.swing.JLabel lbltxtFechaCaja;
    private javax.swing.JLabel lbltxtFechaCompra;
    private javax.swing.JLabel lbltxtFechaVenta;
    private javax.swing.JLabel lbltxtImporteCaja;
    private javax.swing.JLabel lbltxtMarca;
    private javax.swing.JLabel lbltxtMedida;
    private javax.swing.JLabel lbltxtMinimo;
    private javax.swing.JLabel lbltxtNombre;
    private javax.swing.JLabel lbltxtPrecio;
    private javax.swing.JLabel lbltxtProveedorCodigo;
    private javax.swing.JLabel lbltxtProveedorDireccion;
    private javax.swing.JLabel lbltxtProveedorNombre;
    private javax.swing.JLabel lbltxtProveedorTelefono;
    private javax.swing.JLabel lbltxtReporteCodigo;
    private javax.swing.JLabel lbltxtReporteDesde;
    private javax.swing.JLabel lbltxtReporteHasta;
    private javax.swing.JLabel lbltxtResponsableVenta;
    private javax.swing.JPanel listaExistencias;
    private javax.swing.JPanel listaMovimientos;
    private javax.swing.JPanel marca;
    private javax.swing.JPanel panelCaja;
    private javax.swing.JPanel panelCompra;
    private javax.swing.JPanel panelDetalleCompra;
    private javax.swing.JPanel panelDetalleVenta;
    private javax.swing.JPanel panelInicio;
    private javax.swing.JPanel panelInventario;
    private javax.swing.JPanel panelPrincipal;
    private javax.swing.JPanel panelProductos;
    private javax.swing.JPanel panelProveedores;
    private javax.swing.JPanel panelReportes;
    private javax.swing.JPanel panelVenta;
    private javax.swing.JTabbedPane pestanasCompra;
    private javax.swing.JTabbedPane pestanasInventario;
    private javax.swing.JTabbedPane pestanasPrincipal;
    private javax.swing.JTabbedPane pestanasVenta;
    private javax.swing.JPanel renglonCompra;
    private javax.swing.JPanel renglonVenta;
    private javax.swing.JPanel resumenInicio;
    private javax.swing.JScrollPane scrolltablaAlertas;
    private javax.swing.JScrollPane scrolltablaCaja;
    private javax.swing.JScrollPane scrolltablaDetalleCompra;
    private javax.swing.JScrollPane scrolltablaDetalleVenta;
    private javax.swing.JScrollPane scrolltablaHistorialCompra;
    private javax.swing.JScrollPane scrolltablaHistorialVenta;
    private javax.swing.JScrollPane scrolltablaInventario;
    private javax.swing.JScrollPane scrolltablaMovInventario;
    private javax.swing.JScrollPane scrolltablaProductos;
    private javax.swing.JScrollPane scrolltablaProveedores;
    private javax.swing.JScrollPane scrolltablaReporte;
    private javax.swing.JPanel superiorpanelCaja;
    private javax.swing.JPanel superiorpanelCompra;
    private javax.swing.JPanel superiorpanelProductos;
    private javax.swing.JPanel superiorpanelProveedores;
    private javax.swing.JPanel superiorpanelVenta;
    private javax.swing.JTable tablaAlertas;
    private javax.swing.JTable tablaCaja;
    private javax.swing.JTable tablaDetalleCompra;
    private javax.swing.JTable tablaDetalleVenta;
    private javax.swing.JTable tablaHistorialCompra;
    private javax.swing.JTable tablaHistorialVenta;
    private javax.swing.JTable tablaInventario;
    private javax.swing.JTable tablaMovInventario;
    private javax.swing.JTable tablaProductos;
    private javax.swing.JTable tablaProveedores;
    private javax.swing.JTable tablaReporte;
    private javax.swing.JPanel tarjetaBajo;
    private javax.swing.JPanel tarjetaCompras;
    private javax.swing.JPanel tarjetaGastos;
    private javax.swing.JPanel tarjetaProductos;
    private javax.swing.JPanel tarjetaSaldo;
    private javax.swing.JPanel tarjetaVentas;
    private javax.swing.JLabel tituloAlertas;
    private javax.swing.JLabel tituloBajo;
    private javax.swing.JLabel tituloCompras;
    private javax.swing.JLabel tituloGastos;
    private javax.swing.JLabel tituloGrafica;
    private javax.swing.JLabel tituloInventario;
    private javax.swing.JLabel tituloProductos;
    private javax.swing.JLabel tituloReportes;
    private javax.swing.JLabel tituloSaldo;
    private javax.swing.JLabel tituloVentas;
    private javax.swing.JLabel titulopanelCaja;
    private javax.swing.JLabel titulopanelCompra;
    private javax.swing.JLabel titulopanelProductos;
    private javax.swing.JLabel titulopanelProveedores;
    private javax.swing.JLabel titulopanelVenta;
    private javax.swing.JTextField txtCantidad;
    private javax.swing.JTextField txtCantidadCompra;
    private javax.swing.JTextField txtCantidadVenta;
    private javax.swing.JTextField txtClienteVenta;
    private javax.swing.JTextField txtCodigo;
    private javax.swing.JTextField txtConceptoCaja;
    private javax.swing.JTextField txtCostoCompra;
    private javax.swing.JTextField txtFechaCaja;
    private javax.swing.JTextField txtFechaCompra;
    private javax.swing.JTextField txtFechaVenta;
    private javax.swing.JTextField txtFiltroInventario;
    private javax.swing.JTextField txtImporteCaja;
    private javax.swing.JTextField txtInicioDesde;
    private javax.swing.JTextField txtInicioHasta;
    private javax.swing.JTextField txtMarca;
    private javax.swing.JTextField txtMedida;
    private javax.swing.JTextField txtMinimo;
    private javax.swing.JTextField txtNombre;
    private javax.swing.JTextField txtPrecio;
    private javax.swing.JTextField txtProveedorCodigo;
    private javax.swing.JTextField txtProveedorDireccion;
    private javax.swing.JTextField txtProveedorNombre;
    private javax.swing.JTextField txtProveedorTelefono;
    private javax.swing.JTextField txtReporteCodigo;
    private javax.swing.JTextField txtReporteDesde;
    private javax.swing.JTextField txtReporteHasta;
    private javax.swing.JTextField txtResponsableVenta;
    private javax.swing.JLabel valorBajo;
    private javax.swing.JLabel valorCompras;
    private javax.swing.JLabel valorGastos;
    private javax.swing.JLabel valorProductos;
    private javax.swing.JLabel valorSaldo;
    private javax.swing.JLabel valorVentas;
    // End of variables declaration//GEN-END:variables
}
