import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Datos de conexión. La contraseña vive solamente en memoria durante la ejecución. */
public class ConexionBD {
    private final String servidor;
    private final int puerto;
    private final String base;
    private final String usuario;
    private final String contrasena;

    public ConexionBD(String servidor, int puerto, String base, String usuario, String contrasena) {
        if (servidor == null || !servidor.matches("[a-zA-Z0-9.:-]+")) throw new IllegalArgumentException("Servidor inválido.");
        if (puerto < 1 || puerto > 65535) throw new IllegalArgumentException("Puerto inválido.");
        if (base == null || !base.matches("[a-zA-Z0-9_]*")) throw new IllegalArgumentException("Nombre de base inválido.");
        if (usuario == null || usuario.isBlank()) throw new IllegalArgumentException("Ingresa el usuario de MySQL.");
        this.servidor = servidor;
        this.puerto = puerto;
        this.base = base;
        this.usuario = usuario;
        this.contrasena = contrasena == null ? "" : contrasena;
    }

    public Connection abrir() throws SQLException {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); }
        catch (ClassNotFoundException ex) { throw new SQLException("No se encontró MySQL Connector/J. Ejecuta Compilar.cmd y conserva la carpeta lib.", ex); }
        Properties p = new Properties();
        p.setProperty("user", usuario); p.setProperty("password", contrasena);
        p.setProperty("connectTimeout", "5000"); p.setProperty("socketTimeout", "15000");
        p.setProperty("characterEncoding", "UTF-8");
        // TLS requerido. No se habilita la recuperación de claves RSA ni se desactiva TLS.
        p.setProperty("sslMode", "REQUIRED");
        return DriverManager.getConnection("jdbc:mysql://" + servidor + ":" + puerto + "/" + base, p);
    }

    public static Properties configuracion() {
        Properties p = new Properties();
        p.setProperty("servidor", "127.0.0.1"); p.setProperty("puerto", "3306");
        p.setProperty("base", "taller3hermanos"); p.setProperty("usuario", "taller_app");
        Path archivo = Path.of("config", "conexion.properties");
        if (Files.isRegularFile(archivo)) {
            try (var lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) { p.load(lector); }
            catch (java.io.IOException ex) { throw new IllegalStateException("No se pudo leer config/conexion.properties.",ex); }
        }
        return p;
    }

    public void comprobar() throws SQLException {
        try (Connection cn = abrir(); var ps = cn.prepareStatement("SELECT codigo FROM productos LIMIT 1"); var rs = ps.executeQuery()) { }
    }
    public String getBase() { return base; }
    public String getUsuario() { return usuario; }
    public String getServidor() { return servidor; }
}
