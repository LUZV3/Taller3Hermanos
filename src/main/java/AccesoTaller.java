import javax.swing.*;
import java.util.Arrays;

/** Acceso y registro con la imagen del paquete IMAGENES. */
public final class AccesoTaller {
    private AccesoTaller() { }
    public static void abrir(ConexionBD conexion) {
        var cuentas = new CuentasBD(conexion);
        JTextField usuario = new JTextField();
        JPasswordField clave = new JPasswordField();
        JPanel panel = new JPanel(new java.awt.GridLayout(0,1,8,8));
        var recurso = AccesoTaller.class.getResource("/IMAGENES/cuenta.png");
        JLabel imagen = new JLabel("Taller 3 Hermanos", SwingConstants.CENTER);
        if (recurso != null) imagen.setIcon(new ImageIcon(new ImageIcon(recurso).getImage()
                .getScaledInstance(48,48,java.awt.Image.SCALE_SMOOTH)));
        panel.add(imagen);
        panel.add(new JLabel("Usuario del taller")); panel.add(usuario);
        panel.add(new JLabel("Contraseña")); panel.add(clave);
        while (true) {
            int opcion = JOptionPane.showOptionDialog(null,panel,"Acceso al taller",
                    JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,
                    new String[]{"Acceder","Registrarse","Cancelar"},"Acceder");
            if (opcion<0 || opcion==2) return;
            if (opcion==1) { registrar(cuentas); continue; }
            char[] password = clave.getPassword();
            try {
                var cuenta = cuentas.acceder(usuario.getText(),password);
                new FORMULARIO(conexion,cuenta).setVisible(true);
                return;
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(null,ex instanceof java.sql.SQLException sql
                        ? InicioBD.explicar(sql) : ex.getMessage());
            } finally { Arrays.fill(password,'\0'); clave.setText(""); }
        }
    }
    static void registrar(CuentasBD cuentas) {
        JTextField nombre = new JTextField(), usuario = new JTextField(), admin = new JTextField();
        JPasswordField clave = new JPasswordField(), repetir = new JPasswordField(), claveAdmin = new JPasswordField();
        JComboBox<String> rol = new JComboBox<>(new String[]{"Trabajador","Administrador"});
        JPanel panel = new JPanel(new java.awt.GridLayout(0,1,5,5));
        panel.add(new JLabel("Nombre completo")); panel.add(nombre);
        panel.add(new JLabel("Usuario")); panel.add(usuario);
        panel.add(new JLabel("Contraseña de al menos 8 caracteres")); panel.add(clave);
        panel.add(new JLabel("Repite la contraseña")); panel.add(repetir);
        panel.add(new JLabel("Tipo de cuenta")); panel.add(rol);
        panel.add(new JLabel("Para otro administrador, usuario que autoriza")); panel.add(admin);
        panel.add(new JLabel("Contraseña de quien autoriza")); panel.add(claveAdmin);
        if (JOptionPane.showConfirmDialog(null,panel,"Registrar cuenta",
                JOptionPane.OK_CANCEL_OPTION)!=JOptionPane.OK_OPTION) return;
        char[] p=clave.getPassword(), r=repetir.getPassword(), a=claveAdmin.getPassword();
        try {
            if (!Arrays.equals(p,r)) throw new IllegalArgumentException("Las contraseñas deben coincidir.");
            var autorizador = admin.getText().isBlank() ? null : cuentas.acceder(admin.getText(),a);
            cuentas.registrar(nombre.getText(),usuario.getText(),p,(String)rol.getSelectedItem(),autorizador);
            JOptionPane.showMessageDialog(null,"Cuenta registrada. Ya puedes acceder.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null,ex instanceof java.sql.SQLException sql
                    ? InicioBD.explicar(sql) : ex.getMessage());
        } finally { Arrays.fill(p,'\0'); Arrays.fill(r,'\0'); Arrays.fill(a,'\0'); }
    }
}
