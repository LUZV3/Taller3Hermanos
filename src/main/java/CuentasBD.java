import java.sql.*;
import java.util.*;
import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Cuentas del sistema, independientes del usuario de conexión de MySQL. */
public final class CuentasBD {
    public record Cuenta(long id, String nombre, String usuario, String rol) {
        public boolean administrador() { return "Administrador".equals(rol); }
        @Override public String toString() { return nombre + " (" + usuario + ")"; }
    }
    private final ConexionBD conexion;
    public CuentasBD(ConexionBD conexion) { this.conexion = conexion; }

    public static void preparar(Connection c) throws SQLException {
        try (Statement s = c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS usuarios (id BIGINT AUTO_INCREMENT PRIMARY KEY, nombre VARCHAR(160) NOT NULL, usuario VARCHAR(80) NOT NULL UNIQUE, rol VARCHAR(20) NOT NULL, sal VARCHAR(64) NOT NULL, clave VARCHAR(128) NOT NULL, activo BOOLEAN NOT NULL DEFAULT TRUE, CHECK(rol IN ('Administrador','Trabajador'))) ENGINE=InnoDB");
        }
    }

    private static String hash(char[] password, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, 210000, 256);
        try {
            return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
        } finally { spec.clearPassword(); }
    }

    public Cuenta acceder(String usuario, char[] password) throws Exception {
        try (Connection c = conexion.abrir(); PreparedStatement s = c.prepareStatement(
                "SELECT * FROM usuarios WHERE usuario=? AND activo=1")) {
            s.setString(1, usuario.trim());
            try (ResultSet r = s.executeQuery()) {
                if (r.next() && MessageDigest.isEqual(Base64.getDecoder().decode(r.getString("clave")),
                        Base64.getDecoder().decode(hash(password, Base64.getDecoder().decode(r.getString("sal")))))) {
                    return new Cuenta(r.getLong("id"), r.getString("nombre"), r.getString("usuario"), r.getString("rol"));
                }
            }
        }
        throw new IllegalArgumentException("Usuario o contraseña incorrectos.");
    }

    public ArrayList<Cuenta> trabajadores() throws SQLException {
        var lista = new ArrayList<Cuenta>();
        try (Connection c = conexion.abrir(); Statement s = c.createStatement();
                ResultSet r = s.executeQuery("SELECT id,nombre,usuario,rol FROM usuarios WHERE activo=1 AND rol='Trabajador' ORDER BY nombre,usuario")) {
            while (r.next()) lista.add(new Cuenta(r.getLong(1),r.getString(2),r.getString(3),r.getString(4)));
        }
        return lista;
    }

    public void registrar(String nombre, String usuario, char[] password, String rol, Cuenta autorizador) throws Exception {
        if (nombre.isBlank() || nombre.length()>160 || !usuario.matches("[a-zA-Z0-9_.-]{3,80}"))
            throw new IllegalArgumentException("Escribe un nombre y un usuario de 3 a 80 letras, números, puntos o guiones.");
        if (password.length<8) throw new IllegalArgumentException("Usa una contraseña de al menos 8 caracteres.");
        if (!Set.of("Administrador","Trabajador").contains(rol)) throw new IllegalArgumentException("Rol inválido.");
        byte[] sal = new byte[24];
        new SecureRandom().nextBytes(sal);
        String clave = hash(password,sal);
        // El bloqueo del registro de productos serializa también la creación inicial de cuentas.
        try (Connection c = conexion.abrir()) {
            c.setAutoCommit(false);
            try {
                try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT codigo FROM productos ORDER BY codigo FOR UPDATE")) {
                    while (r.next()) { }
                }
                long total;
                try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT COUNT(*) FROM usuarios")) {
                    r.next(); total = r.getLong(1);
                }
                if (total == 0 && !"Administrador".equals(rol))
                    throw new IllegalArgumentException("La primera cuenta debe ser Administrador.");
                if (total > 0 && "Administrador".equals(rol)
                        && (autorizador == null || !autorizador.administrador()))
                    throw new IllegalArgumentException("Para registrar otro administrador, autoriza con una cuenta administradora.");
                try (PreparedStatement s = c.prepareStatement("INSERT INTO usuarios(nombre,usuario,rol,sal,clave) VALUES(?,?,?,?,?)")) {
                    s.setString(1,nombre.trim()); s.setString(2,usuario.trim()); s.setString(3,rol);
                    s.setString(4,Base64.getEncoder().encodeToString(sal)); s.setString(5,clave); s.executeUpdate();
                }
                c.commit();
            } catch (Exception ex) { c.rollback(); throw ex; }
        }
    }
}
