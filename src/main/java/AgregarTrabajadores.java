import javax.swing.*;
import java.util.Arrays;

/** Alta local de tres trabajadores de demostración. */
public final class AgregarTrabajadores {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(AgregarTrabajadores::abrir);
    }
    private static void abrir() {
        String[] nombres={"Carlos Hernández López","Ana Martínez García","Luis Ramírez Torres"};
        String[] usuarios={"carlos.h","ana.m","luis.r"};
        JPasswordField mysql=new JPasswordField();
        JPasswordField[] claves={new JPasswordField(),new JPasswordField(),new JPasswordField()};
        JPanel panel=new JPanel(new java.awt.GridLayout(0,2,10,12));
        panel.add(new JLabel("Contraseña MySQL de taller_app"));panel.add(mysql);
        for(int i=0;i<3;i++){
            panel.add(new JLabel(nombres[i]+" · "+usuarios[i]));
            panel.add(claves[i]);
        }
        while(JOptionPane.showConfirmDialog(null,panel,"Agregar tres trabajadores · contraseñas de 8 caracteres o más",
                JOptionPane.OK_CANCEL_OPTION,JOptionPane.PLAIN_MESSAGE)==JOptionPane.OK_OPTION){
            char[] db=mysql.getPassword();
            char[][] passwords=new char[3][];
            try {
                for(int i=0;i<3;i++){
                    passwords[i]=claves[i].getPassword();
                    if(passwords[i].length<8) throw new IllegalArgumentException("Asigna al menos 8 caracteres a cada trabajador.");
                }
                var config=ConexionBD.configuracion();
                var conexion=new ConexionBD(config.getProperty("servidor"),Integer.parseInt(config.getProperty("puerto")),
                        config.getProperty("base"),config.getProperty("usuario"),new String(db));
                var cuentas=new CuentasBD(conexion);
                StringBuilder resultado=new StringBuilder();
                for(int i=0;i<3;i++){
                    boolean existe;
                    try(var c=conexion.abrir();var s=c.prepareStatement("SELECT COUNT(*) FROM usuarios WHERE usuario=?")){
                        s.setString(1,usuarios[i]);
                        try(var r=s.executeQuery()){r.next();existe=r.getInt(1)>0;}
                    }
                    if(existe){resultado.append(usuarios[i]).append(" ya existe.\n");continue;}
                    cuentas.registrar(nombres[i],usuarios[i],passwords[i],"Trabajador",null);
                    cuentas.acceder(usuarios[i],passwords[i]);
                    resultado.append(usuarios[i]).append(" creado y acceso comprobado.\n");
                }
                JOptionPane.showMessageDialog(null,resultado.toString());
                return;
            } catch(Exception ex){
                JOptionPane.showMessageDialog(null,ex instanceof java.sql.SQLException sql ? InicioBD.explicar(sql):ex.getMessage());
            } finally {
                Arrays.fill(db,'\0');
                for(char[] p:passwords)if(p!=null)Arrays.fill(p,'\0');
                mysql.setText("");
                for(var p:claves)p.setText("");
            }
        }
    }
}
