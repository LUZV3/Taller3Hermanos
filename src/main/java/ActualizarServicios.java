import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.*;

public final class ActualizarServicios {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(ActualizarServicios::actualizar);
    }

    private static void actualizar() {
        JTextField usuario = new JTextField("root");
        JPasswordField clave = new JPasswordField();
        JPanel panel = new JPanel(new java.awt.GridLayout(0, 1, 8, 8));
        panel.add(new JLabel("Habilitar servicios en la base local taller3hermanos"));
        panel.add(new JLabel("Usuario administrador de MySQL"));
        panel.add(usuario);
        panel.add(new JLabel("Contraseña"));
        panel.add(clave);
        if (JOptionPane.showConfirmDialog(null, panel, "Actualizar catálogo",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;
        char[] password = clave.getPassword();
        var config = ConexionBD.configuracion();
        try {
            var conexion = new ConexionBD(config.getProperty("servidor"),
                    Integer.parseInt(config.getProperty("puerto")), config.getProperty("base"),
                    usuario.getText().trim(), new String(password));
            try (Connection c = conexion.abrir(); Statement s = c.createStatement()) {
                String esquema = c.getCatalog();
                boolean actualizado;
                try (var ps = c.prepareStatement("SELECT COUNT(*) FROM information_schema.table_constraints WHERE constraint_schema=? AND table_name='productos' AND constraint_name='chk_producto_categoria_servicios'")) {
                    ps.setString(1, esquema);
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        actualizado = rs.getInt(1) > 0;
                    }
                }
                CuentasBD.preparar(c);
                if (!actualizado) {
                    if (!"taller3hermanos".equals(esquema))
                        throw new IllegalStateException("Selecciona la base local taller3hermanos.");
                    String sql = Files.readString(Path.of("database", "05-habilitar-servicios.sql"));
                    s.execute(sql.substring(sql.indexOf("ALTER TABLE")).trim());
                }
            }
            if (JOptionPane.showConfirmDialog(null,
                    "¿Cargar la muestra escolar del 23 al 26 de noviembre? Incluye 20 productos, proveedores, compras, ventas y gastos.",
                    "Datos de esta semana", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                try (Connection datos = conexion.abrir(); Statement comando = datos.createStatement()) {
                    for (String instruccion : ScriptSQL.separar(Files.readString(
                            Path.of("database", "06-datos-semana-20261126.sql")))) {
                        comando.execute(instruccion);
                    }
                }
            }
            JOptionPane.showMessageDialog(null,
                    "Servicios y cuentas habilitados. Vuelve a abrir el taller y registra la primera cuenta como Administrador.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "La actualización no terminó. " + ex.getMessage(),
                    "Revisar actualización", JOptionPane.ERROR_MESSAGE);
        } finally {
            java.util.Arrays.fill(password, '\0');
            clave.setText("");
        }
    }
}
