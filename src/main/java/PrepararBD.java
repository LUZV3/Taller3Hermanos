import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import javax.swing.*;

/** Herramienta de instalación local; las acciones requieren confirmación del usuario. */
public class PrepararBD extends JFrame {
    private final JTextField usuario = new JTextField("root");
    private final JPasswordField clave = new JPasswordField();
    private final JCheckBox crearUsuario = new JCheckBox("Crear usuario local taller_app (recomendado)",true);
    private final JPasswordField claveApp = new JPasswordField();
    private final JTextArea salida = new JTextArea(17,85);
    private final JButton preparar = new JButton("Preparar base y cargar datos ficticios");
    private final JButton abrir = new JButton("Abrir taller");
    private ConexionBD conexionTaller;

    public PrepararBD() {
        super("Preparación de MySQL · Taller 3 Hermanos");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel datos = new JPanel(new GridLayout(0,2,10,8));
        datos.add(new JLabel("Administrador MySQL")); datos.add(usuario);
        datos.add(new JLabel("Contraseña del administrador (no se guarda)")); datos.add(clave);
        datos.add(crearUsuario); datos.add(new JLabel("Permisos: SELECT, INSERT y UPDATE en taller3hermanos.*"));
        datos.add(new JLabel("Contraseña nueva para taller_app, si lo creas")); datos.add(claveApp);
        salida.setEditable(false); salida.setLineWrap(true); salida.setWrapStyleWord(true);
        salida.setText("Esta herramienta crea taller3hermanos y seis tablas relacionadas.\n"
                + "Carga 50 productos, 50 proveedores, 50 compras, 150 ventas y 50 gastos ficticios.\n"
                + "Periodo: 18/10/2026 a 18/11/2026. No elimina ni sobrescribe registros existentes.\n"
                + "Las contraseñas se introducen aquí, permanecen en memoria y no se escriben en archivos.\n"
                + "taller_app es una cuenta local opcional para operar la aplicación sin usar root.\n\n");
        JPanel botones = new JPanel(); botones.add(preparar); botones.add(abrir); abrir.setEnabled(false);
        JPanel raiz = new JPanel(new BorderLayout(10,10));
        raiz.setBorder(BorderFactory.createEmptyBorder(15,15,15,15));
        raiz.add(datos,BorderLayout.NORTH); raiz.add(new JScrollPane(salida),BorderLayout.CENTER); raiz.add(botones,BorderLayout.SOUTH);
        setContentPane(raiz); pack(); setLocationRelativeTo(null);
        preparar.addActionListener(e -> preparar());
        abrir.addActionListener(e -> {
            try { new FORMULARIO(conexionTaller).setVisible(true); }
            catch (IllegalStateException ex) { JOptionPane.showMessageDialog(this,ex.getMessage()); }
        });
    }

    private void preparar() {
        if (crearUsuario.isSelected() && claveApp.getPassword().length < 12) {
            JOptionPane.showMessageDialog(this,"Para taller_app elige una contraseña de al menos 12 caracteres."); return;
        }
        String mensaje = "¿Autorizar la creación de taller3hermanos y cargar los datos ficticios indicados?";
        if (crearUsuario.isSelected()) mensaje += "\nTambién se creará taller_app@localhost con SELECT, INSERT y UPDATE solo en esta base.";
        if (JOptionPane.showConfirmDialog(this,mensaje,"Autorizar preparación local",JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        char[] charsRoot = clave.getPassword(), charsApp = claveApp.getPassword();
        String contrasenaRoot = new String(charsRoot), contrasenaApp = new String(charsApp);
        Arrays.fill(charsRoot,'\0'); Arrays.fill(charsApp,'\0'); clave.setText(""); claveApp.setText("");
        boolean conUsuario = crearUsuario.isSelected(); String admin = usuario.getText().trim();
        preparar.setEnabled(false); crearUsuario.setEnabled(false);
        new SwingWorker<String,String>() {
            @Override protected String doInBackground() throws Exception {
                ConexionBD administrador = new ConexionBD("127.0.0.1",3306,"",admin,contrasenaRoot);
                try (Connection c = administrador.abrir()) {
                    publish("Conexión al servidor local: correcta.");
                    // Rechaza bases que ya tienen objetos, en vez de modificar una estructura desconocida.
                    try (PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='taller3hermanos'"); ResultSet rs=ps.executeQuery()) {
                        rs.next(); if(rs.getLong(1)>0) throw new IllegalStateException("taller3hermanos ya tiene tablas. No se cambió su contenido. Revísala en Workbench antes de cargar el ejemplo.");
                    }
                    if(conUsuario) {
                        try(PreparedStatement ps=c.prepareStatement("SELECT COUNT(*) FROM mysql.user WHERE User='taller_app' AND Host='localhost'"); ResultSet rs=ps.executeQuery()) {
                            rs.next(); if(rs.getInt(1)>0) throw new IllegalStateException("taller_app@localhost ya existe. No se modificó su contraseña ni sus permisos.");
                        }
                    }
                    ejecutarScript(c,"database/01-esquema.sql"); CuentasBD.preparar(c); publish("Base y seis tablas: creadas.");
                    ejecutarScript(c,"database/02-datos-demostracion.sql"); publish("Datos ficticios: cargados en una sola transacción.");
                }
                ConexionBD bdAdmin = new ConexionBD("127.0.0.1",3306,"taller3hermanos",admin,contrasenaRoot);
                String reporte = verificar(bdAdmin); publish(reporte);
                if(conUsuario) {
                    try(Connection c=administrador.abrir()) {
                        try(PreparedStatement ps=c.prepareStatement("CREATE USER 'taller_app'@'localhost' IDENTIFIED BY ?")) {
                            ps.setString(1,contrasenaApp); ps.executeUpdate();
                        }
                        try(Statement s=c.createStatement()) { s.execute("GRANT SELECT, INSERT, UPDATE ON taller3hermanos.* TO 'taller_app'@'localhost'"); }
                    }
                    conexionTaller = new ConexionBD("127.0.0.1",3306,"taller3hermanos","taller_app",contrasenaApp);
                    conexionTaller.comprobar(); publish("Usuario local taller_app creado y conexión de aplicación comprobada.");
                } else conexionTaller=bdAdmin;
                Files.createDirectories(Path.of("verificacion"));
                Files.writeString(Path.of("verificacion","resultado-bd-real.txt"),reporte+"\nConexión de la aplicación: comprobada.\n",StandardCharsets.UTF_8);
                return "Preparación completada. Conserva tus contraseñas y pulsa Abrir taller. Los datos persistirán al cerrar.";
            }
            @Override protected void process(java.util.List<String> mensajes) { for(String m:mensajes) salida.append(m+"\n"); }
            @Override protected void done() {
                try { salida.append(get()+"\n"); abrir.setEnabled(true); }
                catch(Exception ex) {
                    Throwable causa=ex.getCause()==null?ex:ex.getCause();
                    salida.append("Preparación detenida: "+(causa instanceof SQLException s ? InicioBD.explicar(s) : causa.getMessage())+"\n");
                    salida.append("Los pasos ya terminados se indican arriba. No repitas ni borres tablas para resolverlo; informa del resultado.\n");
                    preparar.setEnabled(true); crearUsuario.setEnabled(true);
                }
            }
        }.execute();
    }

    private static void ejecutarScript(Connection c,String archivo) throws Exception {
        String texto=Files.readString(Path.of(archivo),StandardCharsets.UTF_8);
        for(String sentencia:ScriptSQL.separar(texto)) {
            try(Statement s=c.createStatement()) { s.execute(sentencia); }
        }
    }

    private static String verificar(ConexionBD bd) throws Exception {
        StringBuilder reporte=new StringBuilder("Verificación de MySQL · 18/10/2026 al 18/11/2026\n");
        String[] tablas={"productos","proveedores","operaciones","detalles","caja","inventario"};
        int[] esperados={50,50,200,399,251,449};
        try(Connection c=bd.abrir()) {
            for(int i=0;i<tablas.length;i++) {
                try(Statement s=c.createStatement();ResultSet rs=s.executeQuery("SELECT COUNT(*) FROM "+tablas[i])) {
                    rs.next();long n=rs.getLong(1);reporte.append(tablas[i]).append(": ").append(n).append('\n');
                    if(n!=esperados[i]) throw new IllegalStateException("El conteo de "+tablas[i]+" no coincide con la carga esperada.");
                }
            }
        }
        try {
            Class<?> pruebas=Class.forName("PruebasBD");
            reporte.append(pruebas.getMethod("verificar",ConexionBD.class).invoke(null,bd));
        } catch(ClassNotFoundException ex) { reporte.append("Conteos correctos. Para verificaciones detalladas ejecuta database/03-verificar.sql en Workbench.\n"); }
        return reporte.toString();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new PrepararBD().setVisible(true));
    }
}
