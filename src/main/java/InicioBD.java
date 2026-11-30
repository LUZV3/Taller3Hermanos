import java.sql.SQLException;
import java.util.Arrays;
import java.util.Properties;
import javax.swing.*;

/** Solicita la contraseña en el equipo; nunca se guarda en el proyecto. */
public final class InicioBD {
    private InicioBD() { }

    public static void abrir() {
        Properties p = ConexionBD.configuracion();
        JTextField servidor = new JTextField(p.getProperty("servidor"),20);
        JTextField puerto = new JTextField(p.getProperty("puerto"));
        JTextField base = new JTextField(p.getProperty("base"));
        JTextField usuario = new JTextField(p.getProperty("usuario"));
        JPasswordField clave = new JPasswordField();
        JPanel panel = new JPanel(new java.awt.GridLayout(0,2,10,10));
        panel.add(new JLabel("Servidor")); panel.add(servidor);
        panel.add(new JLabel("Puerto")); panel.add(puerto);
        panel.add(new JLabel("Base de datos")); panel.add(base);
        panel.add(new JLabel("Usuario MySQL")); panel.add(usuario);
        panel.add(new JLabel("Contraseña (no se guarda)")); panel.add(clave);
        int opcion = JOptionPane.showConfirmDialog(null,panel,"Conectar Taller 3 Hermanos a MySQL",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE);
        if (opcion != JOptionPane.OK_OPTION) return;
        char[] caracteres = clave.getPassword();
        final ConexionBD conexion;
        try {
            conexion = new ConexionBD(servidor.getText().trim(),Integer.parseInt(puerto.getText().trim()),
                    base.getText().trim(),usuario.getText().trim(),new String(caracteres));
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(null,"Revisa el servidor, puerto y usuario."); abrir(); return;
        } finally { Arrays.fill(caracteres,'\0'); clave.setText(""); }
        JDialog espera = new JDialog((java.awt.Frame)null,"Conectando",true);
        espera.add(new JLabel("Conectando con MySQL y leyendo los registros...",SwingConstants.CENTER));
        espera.setSize(470,110); espera.setLocationRelativeTo(null);
        espera.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        new SwingWorker<Void,Void>() {
            @Override protected Void doInBackground() throws Exception { conexion.comprobar(); return null; }
            @Override protected void done() {
                espera.dispose();
                try { get(); new LOGIN(conexion).setVisible(true); }
                catch (Exception ex) {
                    Throwable causa = ex.getCause() == null ? ex : ex.getCause();
                    String mensaje = causa instanceof SQLException s ? explicar(s) : "No se pudieron leer los datos del taller. Comprueba el esquema y los permisos.";
                    JOptionPane.showMessageDialog(null,mensaje,"Conexión pendiente",JOptionPane.ERROR_MESSAGE);
                    abrir();
                }
            }
        }.execute();
        espera.setVisible(true);
    }

    static String explicar(SQLException ex) {
        if (ex.getErrorCode() == 1146) return "Falta preparar la tabla de cuentas. Abre ActualizarServicios.cmd con tu cuenta administradora de MySQL.";
        if (ex.getErrorCode() == 0) {
            Throwable causa = ex;
            while (causa.getCause() != null) causa = causa.getCause();
            return "No se pudo completar la conexión. Estado SQL: " + ex.getSQLState()
                    + ". Detalle: " + causa.getMessage();
        }
        if (ex.getErrorCode() == 1045) return "MySQL rechazó el usuario o la contraseña. Introdúcelos de nuevo.";
        if (ex.getErrorCode() == 1049 || ex.getErrorCode() == 1146) return "La base o sus tablas todavía no están preparadas. Ejecuta PrepararBD.cmd después de configurar MySQL.";
        if (ex.getErrorCode() == 1142 || ex.getErrorCode() == 1044) return "El usuario no tiene permisos para consultar la base del taller.";
        if (ex.getSQLState() != null && ex.getSQLState().startsWith("08")) return "No fue posible conectar con MySQL. Comprueba que MySQL84 esté iniciado y escucha en el puerto configurado.";
        return "No se pudo establecer la conexión. Revisa el controlador, el servidor y su configuración TLS. Código: " + ex.getErrorCode();
    }
}
