import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;

/** Pruebas funcionales de la version en memoria; no requieren MySQL ni JUnit. */
public class PruebasTaller {
    private static int comprobaciones;

    public static void main(String[] args) {
        probarCompraVentaYCaja();
        System.out.println("Compra, venta, existencias y clasificacion de caja: correctos.");
        probarOperacionesAtomicas();
        System.out.println("Operaciones rechazadas sin cambios parciales: correctas.");
        probarCatalogosYEncapsulamiento();
        System.out.println("Catalogos, bajas y encapsulamiento: correctos.");
        probarValidaciones();
        System.out.println("Validaciones de entradas: correctas.");
        probarFoliosEHistorial();
        System.out.println("Folios e historial independiente: correctos.");
        System.out.println("CORRECTO: " + comprobaciones + " comprobaciones funcionales.");
    }

    private static void probarCompraVentaYCaja() {
        Contexto c = new Contexto();
        ATRIBUTOSOPERACION compra = c.taller.registrarCompra(LocalDate.now(), "PR1",
                detalles(detalle("A", 2, "100.00"), detalle("B", 3, "50.00")));
        igualDinero("350.00", compra.getTotal(), "total de compra con dos productos");
        comprobar(c.productos.buscar("A").getCantidad() == 12, "la compra incrementa A");
        comprobar(c.productos.buscar("B").getCantidad() == 8, "la compra incrementa B");
        ATRIBUTOSOPERACION venta = c.taller.registrarVenta(LocalDate.now(), "", "Encargado",
                detalles(detalle("A", 4, "200.00"), detalle("B", 2, "150.00")));
        igualDinero("1100.00", venta.getTotal(), "total de venta con dos productos");
        comprobar(c.productos.buscar("A").getCantidad() == 8, "la venta descuenta A");
        comprobar(c.productos.buscar("B").getCantidad() == 6, "la venta descuenta B");
        comprobar(c.taller.listarCompras().size() == 1, "una compra confirmada");
        comprobar(c.taller.listarVentas().size() == 1, "una venta confirmada");
        comprobar(c.taller.listarCaja().size() == 2, "un solo asiento de caja por operacion");
        comprobar(!c.taller.listarCaja().get(0).getEntrada(), "pago de compra es salida");
        comprobar(c.taller.listarCaja().get(1).getEntrada(), "cobro de venta es entrada");
        c.taller.registrarMovimiento(LocalDate.now(), "Gasto", "Luz", new BigDecimal("120.00"));
        c.taller.registrarMovimiento(LocalDate.now(), "Otra entrada", "Aportacion", new BigDecimal("40.00"));
        c.taller.registrarMovimiento(LocalDate.now(), "Otra salida", "Retiro", new BigDecimal("20.00"));
        BigDecimal saldo = BigDecimal.ZERO;
        BigDecimal gasto = BigDecimal.ZERO;
        for (ATRIBUTOSMOVIMIENTO m : c.taller.listarCaja()) {
            saldo = m.getEntrada() ? saldo.add(m.getImporte()) : saldo.subtract(m.getImporte());
            if ("Gasto".equals(m.getTipo())) gasto = gasto.add(m.getImporte());
        }
        igualDinero("650.00", saldo, "saldo sin sumar dos veces las ventas");
        igualDinero("120.00", gasto, "gastos separados del pago de compras");
        comprobar(!compra.getFolio().equals(venta.getFolio()), "folios diferenciados por operacion");
    }

    private static void probarOperacionesAtomicas() {
        Contexto c = new Contexto();
        int movimientosIniciales = c.taller.listarInventario().size();
        rechaza(() -> c.taller.registrarVenta(LocalDate.now(), "Cliente", "Encargado",
                detalles(detalle("A", 2, "200"), detalle("B", 6, "150"))),
                "stock insuficiente en segundo renglon");
        comprobar(c.productos.buscar("A").getCantidad() == 10, "venta fallida no descuenta primer renglon");
        comprobar(c.productos.buscar("B").getCantidad() == 5, "venta fallida no descuenta segundo renglon");
        comprobar(c.taller.listarVentas().isEmpty(), "venta fallida no genera cabecera");
        comprobar(c.taller.listarCaja().isEmpty(), "venta fallida no genera cobro");
        comprobar(c.taller.listarInventario().size() == movimientosIniciales,
                "venta fallida no genera movimientos de inventario");
        rechaza(() -> c.taller.registrarCompra(LocalDate.now(), "PR1",
                detalles(detalle("A", 2, "100"), detalle("NO-EXISTE", 1, "10"))),
                "compra con un producto inexistente");
        comprobar(c.productos.buscar("A").getCantidad() == 10, "compra fallida no ingresa primer renglon");
        comprobar(c.taller.listarCompras().isEmpty(), "compra fallida no genera cabecera");
        comprobar(c.taller.listarCaja().isEmpty(), "compra fallida no genera pago");
        rechaza(() -> c.taller.registrarVenta(LocalDate.now(), "", "Encargado",
                detalles(detalle("A", 6, "200"), detalle("A", 6, "200"))),
                "renglones repetidos no permiten exceder stock acumulado");
        comprobar(c.productos.buscar("A").getCantidad() == 10, "repetidos rechazados no afectan stock");
        rechaza(() -> c.taller.registrarCompra(LocalDate.now(), "INEXISTENTE",
                detalles(detalle("A", 1, "100"))), "compra exige proveedor registrado");
        rechaza(() -> c.taller.registrarCompra(LocalDate.now(), "PR1",
                detalles(detalle("B", 1, "50"), detalle("A", Integer.MAX_VALUE, "100"))),
                "compra que desborda capacidad de existencias");
        comprobar(c.productos.buscar("A").getCantidad() == 10, "desbordamiento no cambia A");
        comprobar(c.productos.buscar("B").getCantidad() == 5, "desbordamiento no cambia B");
        rechaza(() -> c.taller.registrarVenta(LocalDate.now(), "", "Encargado", new ArrayList<>()),
                "venta vacia");
    }

    private static void probarCatalogosYEncapsulamiento() {
        Contexto c = new Contexto();
        comprobar(!c.taller.registrarProducto(producto("a", 1)), "codigo de producto duplicado sin distinguir mayusculas");
        comprobar(c.productos.listar().size() == 2, "duplicado no altera catalogo");
        ATRIBUTOSPRODUCTO recibido = producto("D", 3);
        comprobar(c.taller.registrarProducto(recibido), "alta mediante objeto externo");
        recibido.setCantidad(777);
        comprobar(c.productos.buscar("D").getCantidad() == 3, "alta copia el objeto recibido");
        ATRIBUTOSPRODUCTO copia = c.productos.buscar("A");
        copia.setCantidad(999);
        comprobar(c.productos.buscar("A").getCantidad() == 10, "buscar devuelve copia de producto");
        copia = c.productos.buscar("A");
        copia.setNombre("Camara actualizada");
        copia.setCantidad(999);
        final ATRIBUTOSPRODUCTO intento = copia;
        rechaza(() -> c.productos.modificar(intento), "modificar no permite cambiar stock directamente");
        copia = c.productos.buscar("A");
        copia.setNombre("Camara actualizada");
        comprobar(c.productos.modificar(copia), "modificar producto existente");
        comprobar(c.productos.buscar("A").getCantidad() == 10, "modificar ficha conserva stock");
        comprobar("Camara actualizada".equals(c.productos.buscar("A").getNombre()), "modificar actualiza descripcion");
        ArrayList<ATRIBUTOSPRODUCTO> lista = c.productos.listar();
        lista.get(0).setNombre("Cambio externo");
        lista.clear();
        comprobar(c.productos.listar().size() == 3, "lista de productos es independiente");
        comprobar(!"Cambio externo".equals(c.productos.buscar("A").getNombre()), "objetos de lista son copias");
        comprobar(c.taller.registrarProducto(producto("C", 0)), "registrar producto para baja");
        comprobar(c.productos.baja("C"), "baja logica del producto");
        comprobar(c.productos.buscar("C") == null, "producto inactivo fuera de busqueda activa");
        comprobar(c.productos.buscarIncluidoInactivo("C") != null, "producto inactivo conservado");
        comprobar(!c.productos.buscarIncluidoInactivo("C").getActivo(), "baja marca inactivo");
        comprobar(!c.taller.registrarProducto(producto("C", 1)), "no reutiliza codigo inactivo");
        rechaza(() -> c.taller.registrarCompra(LocalDate.now(), "PR1",
                detalles(detalle("C", 1, "100"))), "no compra producto inactivo");
        comprobar(!c.taller.altaProveedor(proveedor("pr1")), "codigo proveedor duplicado");
        ATRIBUTOSPROVEEDOR p = c.taller.buscarProveedor("PR1");
        p.setNombre("Proveedor editado");
        comprobar(c.taller.modificarProveedor(p), "modificacion de proveedor");
        c.taller.listarProveedores().get(0).setNombre("Cambio externo");
        comprobar("Proveedor editado".equals(c.taller.buscarProveedor("PR1").getNombre()), "proveedor encapsulado");
        comprobar(c.taller.bajaProveedor("PR1"), "baja logica de proveedor");
        rechaza(() -> c.taller.registrarCompra(LocalDate.now(), "PR1",
                detalles(detalle("A", 1, "100"))), "no compra a proveedor inactivo");
    }

    private static void probarValidaciones() {
        Contexto c = new Contexto();
        ATRIBUTOSPRODUCTO negativo = producto("N", -1);
        rechaza(() -> c.taller.registrarProducto(negativo), "stock inicial negativo");
        ATRIBUTOSPRODUCTO precio = producto("P", 0);
        precio.setPrecio(new BigDecimal("-0.01"));
        rechaza(() -> c.taller.registrarProducto(precio), "precio de producto negativo");
        ATRIBUTOSPRODUCTO minimo = producto("M", 0);
        minimo.setStockMinimo(-1);
        rechaza(() -> c.taller.registrarProducto(minimo), "stock minimo negativo");
        ATRIBUTOSPRODUCTO sinCodigo = producto("   ", 0);
        rechaza(() -> c.taller.registrarProducto(sinCodigo), "codigo vacio");
        rechaza(() -> c.taller.registrarCompra(LocalDate.now(), "PR1",
                detalles(detalle("A", 0, "100"))), "cantidad cero en compra");
        rechaza(() -> c.taller.registrarVenta(LocalDate.now(), "", "Encargado",
                detalles(detalle("A", -1, "200"))), "cantidad negativa en venta");
        rechaza(() -> c.taller.registrarVenta(LocalDate.now(), "", "Encargado",
                detalles(detalle("A", 1, "-10"))), "importe negativo en venta");
        rechaza(() -> c.taller.registrarMovimiento(LocalDate.now(), "Gasto", "Luz", BigDecimal.ZERO),
                "gasto cero");
        rechaza(() -> c.taller.registrarMovimiento(LocalDate.now(), "Gasto", "Luz", new BigDecimal("-5")),
                "gasto negativo");
        rechaza(() -> c.taller.registrarMovimiento(LocalDate.now(), "Tipo inventado", "X", BigDecimal.ONE),
                "tipo de caja desconocido");
        rechaza(() -> c.taller.registrarMovimiento(LocalDate.now(), "Gasto", "   ", BigDecimal.ONE),
                "concepto de caja obligatorio");
        comprobar(c.taller.listarCaja().isEmpty(), "validaciones no dejan movimientos de caja");
    }

    private static void probarFoliosEHistorial() {
        Contexto c = new Contexto();
        ATRIBUTOSDETALLE original = detalle("A", 2, "100");
        ArrayList<ATRIBUTOSDETALLE> renglones = detalles(original);
        ATRIBUTOSOPERACION compra = c.taller.registrarCompra(LocalDate.now(), "PR1", renglones);
        original.setCantidad(1000);
        renglones.clear();
        igualDinero("200.00", c.taller.listarCompras().get(0).getTotal(), "historial no depende del carrito original");
        compra.getDetalles().get(0).setPrecio(new BigDecimal("9999"));
        compra.setTercero("Cambio externo");
        igualDinero("200.00", c.taller.listarCompras().get(0).getTotal(), "operacion devuelta es copia profunda");
        comprobar(!"Cambio externo".equals(c.taller.listarCompras().get(0).getTercero()), "cabecera devuelta es copia");
        ArrayList<ATRIBUTOSOPERACION> compras = c.taller.listarCompras();
        compras.get(0).getDetalles().get(0).setCantidad(999);
        compras.clear();
        comprobar(c.taller.listarCompras().size() == 1, "lista de compras independiente");
        igualDinero("200.00", c.taller.listarCompras().get(0).getTotal(), "detalle de historial es copia");
        c.taller.listarCaja().get(0).setImporte(BigDecimal.ZERO);
        igualDinero("200.00", c.taller.listarCaja().get(0).getImporte(), "asiento de caja es copia");
        c.taller.listarInventario().get(0).setCantidad(999);
        comprobar(c.taller.listarInventario().get(0).getCantidad() != 999, "movimiento de inventario es copia");
        ATRIBUTOSOPERACION siguiente = c.taller.registrarCompra(LocalDate.now(), "PR1", detalles(detalle("B", 1, "50")));
        comprobar(!compra.getFolio().equals(siguiente.getFolio()), "folios de compras consecutivas son unicos");
        ATRIBUTOSOPERACION venta1 = c.taller.registrarVenta(LocalDate.now(), "Cliente", "Encargado", detalles(detalle("A", 1, "200")));
        ATRIBUTOSOPERACION venta2 = c.taller.registrarVenta(LocalDate.now(), "Cliente", "Encargado", detalles(detalle("A", 1, "200")));
        comprobar(!venta1.getFolio().equals(venta2.getFolio()), "folios de ventas consecutivas son unicos");
        comprobar(c.taller.listarCaja().size() == 4, "dos compras y dos ventas generan cuatro asientos");
        ATRIBUTOSPRODUCTO editado = c.productos.buscar("A");
        editado.setPrecio(new BigDecimal("500"));
        c.productos.modificar(editado);
        igualDinero("200.00", c.taller.listarVentas().get(0).getTotal(), "cambio de precio no altera ventas historicas");
    }

    private static ATRIBUTOSPRODUCTO producto(String codigo, int cantidad) {
        ATRIBUTOSPRODUCTO p = new ATRIBUTOSPRODUCTO();
        p.setCodigo(codigo); p.setNombre("Camara " + codigo); p.setMedida("90/90-18");
        p.setMarca("Marca de prueba"); p.setCategoria("Cámaras"); p.setCondicion("Nueva");
        p.setPrecio(new BigDecimal("200.00")); p.setCantidad(cantidad); p.setStockMinimo(2);
        return p;
    }

    private static ATRIBUTOSPROVEEDOR proveedor(String codigo) {
        ATRIBUTOSPROVEEDOR p = new ATRIBUTOSPROVEEDOR();
        p.setCodigo(codigo); p.setNombre("Proveedor de prueba");
        p.setTelefono("9381234567"); p.setDireccion("Calle de prueba");
        return p;
    }

    private static ATRIBUTOSDETALLE detalle(String codigo, int cantidad, String precio) {
        ATRIBUTOSDETALLE d = new ATRIBUTOSDETALLE();
        d.setCodigo(codigo); d.setCantidad(cantidad); d.setPrecio(new BigDecimal(precio));
        return d;
    }

    private static ArrayList<ATRIBUTOSDETALLE> detalles(ATRIBUTOSDETALLE... filas) {
        ArrayList<ATRIBUTOSDETALLE> lista = new ArrayList<>();
        for (ATRIBUTOSDETALLE d : filas) lista.add(d);
        return lista;
    }

    private static void comprobar(boolean resultado, String mensaje) {
        if (!resultado) throw new AssertionError(mensaje);
        comprobaciones++;
    }

    private static void igualDinero(String esperado, BigDecimal actual, String mensaje) {
        comprobar(actual != null && new BigDecimal(esperado).compareTo(actual) == 0,
                mensaje + ": esperado " + esperado + ", recibido " + actual);
    }

    private static void rechaza(Runnable accion, String mensaje) {
        try { accion.run(); }
        catch (IllegalArgumentException ex) { comprobaciones++; return; }
        throw new AssertionError("Debio rechazar: " + mensaje);
    }

    private static class Contexto {
        private final METODOSPRODUCTO productos = new METODOSPRODUCTO();
        private final METODOSTALLER taller = new METODOSTALLER(productos);
        private Contexto() {
            comprobar(taller.registrarProducto(producto("A", 10)), "alta inicial A");
            comprobar(taller.registrarProducto(producto("B", 5)), "alta inicial B");
            comprobar(taller.altaProveedor(proveedor("PR1")), "alta inicial proveedor");
        }
    }
}
