/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

/**
 *
 * @author SALUEL
 */
import java.math.BigDecimal;

public class ATRIBUTOSPRODUCTO {
    

    // ATRIBUTOS
    private String codigo;
    private String nombre;
    private String medida;
    private String marca;
    private String categoria;
    private String condicion;
    private BigDecimal precio;
    private int cantidad;
    private int stockMinimo;
    private boolean activo;

    // CONSTRUCTOR
    public ATRIBUTOSPRODUCTO() {
        codigo = "";
        nombre = "";
        medida = "";
        marca = "";
        categoria = "";
        condicion = "";
        precio = BigDecimal.ZERO;
        cantidad = 0;
        stockMinimo = 0;
        activo = true;
    }

    // COPIA: evita que un formulario cambie el registro sin validar.
    public ATRIBUTOSPRODUCTO(ATRIBUTOSPRODUCTO producto) {
        codigo = producto.getCodigo();
        nombre = producto.getNombre();
        medida = producto.getMedida();
        marca = producto.getMarca();
        categoria = producto.getCategoria();
        condicion = producto.getCondicion();
        precio = producto.getPrecio();
        cantidad = producto.getCantidad();
        stockMinimo = producto.getStockMinimo();
        activo = producto.getActivo();
    }

    // CODIGO
    public void setCodigo(String x) {
        codigo = x;
    }

    public String getCodigo() {
        return codigo;
    }

    // NOMBRE
    public void setNombre(String x) {
        nombre = x;
    }

    public String getNombre() {
        return nombre;
    }

    // MEDIDA
    public void setMedida(String x) {
        medida = x;
    }

    public String getMedida() {
        return medida;
    }

    // MARCA
    public void setMarca(String x) {
        marca = x;
    }

    public String getMarca() {
        return marca;
    }

    // CATEGORIA
    public void setCategoria(String x) {
        categoria = x;
    }

    public String getCategoria() {
        return categoria;
    }

    // CONDICION
    public void setCondicion(String x) {
        condicion = x;
    }

    public String getCondicion() {
        return condicion;
    }

    // PRECIO
    public void setPrecio(BigDecimal x) {
        precio = x;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    // CANTIDAD
    public void setCantidad(int x) {
        cantidad = x;
    }

    public boolean esServicio() {
        return "Servicios".equalsIgnoreCase(categoria);
    }

    public int getCantidad() {
        return cantidad;
    }

    // STOCK MINIMO
    public void setStockMinimo(int x) {
        stockMinimo = x;
    }

    public int getStockMinimo() {
        return stockMinimo;
    }

    // ESTADO DEL PRODUCTO
    public void setActivo(boolean x) {
        activo = x;
    }

    public boolean getActivo() {
        return activo;
    }

    @Override
    public String toString() {
        return codigo + " - " + nombre;
    }
}
