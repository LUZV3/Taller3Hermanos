import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Locale;
import javax.swing.table.DefaultTableModel;

/**
 * Altas, bajas, consultas y modificaciones del catálogo.
 * Los datos viven en memoria durante la sesión. No utiliza una base de datos.
 */
public class METODOSPRODUCTO {
    private final ArrayList<ATRIBUTOSPRODUCTO> productos;

    public METODOSPRODUCTO() {
        productos = new ArrayList<>();
    }

    // ALTA: ni siquiera un código desactivado se reutiliza.
    public boolean alta(ATRIBUTOSPRODUCTO producto) {
        ATRIBUTOSPRODUCTO copia = validar(producto);
        if (buscarInterno(copia.getCodigo()) != null) {
            return false;
        }
        copia.setActivo(true);
        productos.add(copia);
        return true;
    }

    public ATRIBUTOSPRODUCTO buscar(String codigo) {
        ATRIBUTOSPRODUCTO producto = buscarInterno(codigo);
        if (producto == null || !producto.getActivo()) {
            return null;
        }
        return new ATRIBUTOSPRODUCTO(producto);
    }

    public ATRIBUTOSPRODUCTO buscarIncluidoInactivo(String codigo) {
        ATRIBUTOSPRODUCTO producto = buscarInterno(codigo);
        return producto == null ? null : new ATRIBUTOSPRODUCTO(producto);
    }

    // La baja es lógica: el producto conserva su historial.
    public boolean baja(String codigo) {
        ATRIBUTOSPRODUCTO producto = buscarInterno(codigo);
        if (producto == null || !producto.getActivo()) {
            return false;
        }
        producto.setActivo(false);
        return true;
    }

    public boolean modificar(ATRIBUTOSPRODUCTO producto) {
        ATRIBUTOSPRODUCTO copia = validar(producto);
        ATRIBUTOSPRODUCTO anterior = buscarInterno(copia.getCodigo());
        if (anterior == null || !anterior.getActivo()) {
            return false;
        }
        if (anterior.esServicio() != copia.esServicio()) {
            throw new IllegalArgumentException("Para cambiar entre producto y servicio, registra un código nuevo.");
        }
        if (anterior.getCantidad() != copia.getCantidad()) {
            throw new IllegalArgumentException("Las existencias se actualizan mediante compras y ventas.");
        }
        copia.setActivo(true);
        productos.set(productos.indexOf(anterior), copia);
        return true;
    }

    public ArrayList<ATRIBUTOSPRODUCTO> listar() {
        ArrayList<ATRIBUTOSPRODUCTO> copia = new ArrayList<>();
        for (ATRIBUTOSPRODUCTO producto : productos) {
            if (producto.getActivo()) {
                copia.add(new ATRIBUTOSPRODUCTO(producto));
            }
        }
        return copia;
    }

    public ArrayList<ATRIBUTOSPRODUCTO> listarTodos() {
        ArrayList<ATRIBUTOSPRODUCTO> copia = new ArrayList<>();
        for (ATRIBUTOSPRODUCTO producto : productos) {
            copia.add(new ATRIBUTOSPRODUCTO(producto));
        }
        return copia;
    }

    public DefaultTableModel mostrarTodos() {
        String[] columnas = {"Código", "Nombre", "Medida", "Marca", "Categoría",
            "Condición", "Precio", "Existencias", "Stock mínimo"};
        DefaultTableModel modelo = new DefaultTableModel(columnas, 0) {
            @Override
            public boolean isCellEditable(int fila, int columna) { return false; }
        };
        for (ATRIBUTOSPRODUCTO producto : listar()) {
            modelo.addRow(new Object[]{producto.getCodigo(), producto.getNombre(),
                producto.getMedida(), producto.getMarca(), producto.getCategoria(),
                producto.getCondicion(), producto.getPrecio(), producto.getCantidad(),
                producto.getStockMinimo()});
        }
        return modelo;
    }

    // Uso interno: los métodos de compra/venta validan toda la operación primero.
    void establecerExistencia(String codigo, int cantidad) {
        ATRIBUTOSPRODUCTO producto = buscarInterno(codigo);
        if (producto == null || !producto.getActivo() || cantidad < 0) {
            throw new IllegalArgumentException("No se puede actualizar la existencia del producto.");
        }
        producto.setCantidad(cantidad);
    }

    private ATRIBUTOSPRODUCTO buscarInterno(String codigo) {
        if (codigo == null) {
            return null;
        }
        for (ATRIBUTOSPRODUCTO producto : productos) {
            if (producto.getCodigo().equalsIgnoreCase(codigo.trim())) {
                return producto;
            }
        }
        return null;
    }

    private ATRIBUTOSPRODUCTO validar(ATRIBUTOSPRODUCTO producto) {
        if (producto == null) {
            throw new IllegalArgumentException("Ingrese los datos del producto.");
        }
        ATRIBUTOSPRODUCTO copia = new ATRIBUTOSPRODUCTO(producto);
        copia.setCodigo(texto(producto.getCodigo(), "el código").toUpperCase(Locale.ROOT));
        copia.setNombre(texto(producto.getNombre(), "el nombre"));
        if (copia.esServicio()) {
            copia.setCategoria("Servicios");
            copia.setMedida(producto.getMedida() == null ? "" : producto.getMedida().trim());
            copia.setMarca(producto.getMarca() == null ? "" : producto.getMarca().trim());
            copia.setCondicion("");
            copia.setCantidad(0);
            copia.setStockMinimo(0);
            copia.setPrecio(dinero(producto.getPrecio()));
            return copia;
        }
        copia.setMedida(texto(producto.getMedida(), "la medida"));
        copia.setMarca(texto(producto.getMarca(), "la marca"));
        String categoria = texto(producto.getCategoria(), "la categoría");
        if (categoria.equalsIgnoreCase("Cámaras") || categoria.equalsIgnoreCase("Camaras")) {
            copia.setCategoria("Cámaras");
        } else if (categoria.equalsIgnoreCase("Llantas nuevas")) {
            copia.setCategoria("Llantas nuevas");
        } else if (categoria.equalsIgnoreCase("Llantas usadas")) {
            copia.setCategoria("Llantas usadas");
        } else {
            throw new IllegalArgumentException("Seleccione una categoría válida.");
        }
        String condicion = texto(producto.getCondicion(), "la condición");
        if (condicion.equalsIgnoreCase("Nueva") || condicion.equalsIgnoreCase("Nuevo")) {
            copia.setCondicion("Nueva");
        } else if (condicion.equalsIgnoreCase("Usada") || condicion.equalsIgnoreCase("Usado")) {
            copia.setCondicion("Usada");
        } else {
            throw new IllegalArgumentException("Seleccione la condición Nueva o Usada.");
        }
        if (copia.getCategoria().equals("Llantas usadas") != copia.getCondicion().equals("Usada")) {
            throw new IllegalArgumentException("La condición debe corresponder a la categoría del producto.");
        }
        copia.setPrecio(dinero(producto.getPrecio()));
        if (producto.getCantidad() < 0 || producto.getStockMinimo() < 0) {
            throw new IllegalArgumentException("Las existencias y el stock mínimo no pueden ser negativos.");
        }
        return copia;
    }

    static String texto(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("Ingrese " + campo + ".");
        }
        return valor.trim();
    }

    static BigDecimal dinero(BigDecimal importe) {
        if (importe == null || importe.signum() <= 0) {
            throw new IllegalArgumentException("El precio o importe debe ser mayor que cero.");
        }
        BigDecimal valor = importe.setScale(2, RoundingMode.HALF_UP);
        if (valor.signum() == 0) {
            throw new IllegalArgumentException("El importe mínimo es de 0.01.");
        }
        return valor;
    }
}
