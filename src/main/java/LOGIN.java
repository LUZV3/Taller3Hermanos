/** Acceso al taller. Componentes editables en el diseñador de NetBeans. */
public class LOGIN extends javax.swing.JFrame {
    private ConexionBD conexion;

    public LOGIN() {
        initComponents();
        setLocationRelativeTo(null);
        var imagen = getClass().getResource("/IMAGENES/cuenta.png");
        if (imagen != null) lblCuenta.setIcon(new javax.swing.ImageIcon(new javax.swing.ImageIcon(imagen)
                .getImage().getScaledInstance(48,48,java.awt.Image.SCALE_SMOOTH)));
        btnAcceder.addActionListener(e -> acceder());
        btnRegistro.addActionListener(e -> {
            if (conexion != null) new REGISTRO(conexion).setVisible(true);
        });
        getRootPane().setDefaultButton(btnAcceder);
    }

    public LOGIN(ConexionBD conexion) {
        this();
        this.conexion = conexion;
    }

    private void acceder() {
        if (conexion == null) {
            dispose();
            InicioBD.abrir();
            return;
        }
        char[] password = txtClave.getPassword();
        btnAcceder.setEnabled(false);
        new javax.swing.SwingWorker<CuentasBD.Cuenta,Void>() {
            protected CuentasBD.Cuenta doInBackground() throws Exception {
                try { return new CuentasBD(conexion).acceder(txtUsuario.getText(),password); }
                finally { java.util.Arrays.fill(password,'\0'); }
            }
            protected void done() {
                try {
                    var cuenta = get();
                    new FORMULARIO(conexion,cuenta).setVisible(true);
                    dispose();
                } catch (Exception ex) {
                    Throwable causa = ex.getCause() == null ? ex : ex.getCause();
                    javax.swing.JOptionPane.showMessageDialog(LOGIN.this,
                            causa instanceof java.sql.SQLException sql ? InicioBD.explicar(sql) : causa.getMessage(),
                            "Revisar acceso",javax.swing.JOptionPane.ERROR_MESSAGE);
                } finally { btnAcceder.setEnabled(true); txtClave.setText(""); }
            }
        }.execute();
    }

    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        panelContenido = new javax.swing.JPanel();
        lblCuenta = new javax.swing.JLabel();
        panelCampos = new javax.swing.JPanel();
        lblUsuario = new javax.swing.JLabel();
        txtUsuario = new javax.swing.JTextField();
        lblClave = new javax.swing.JLabel();
        txtClave = new javax.swing.JPasswordField();
        panelBotones = new javax.swing.JPanel();
        btnAcceder = new javax.swing.JButton();
        btnRegistro = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("LOGIN Taller 3 Hermanos");
        setPreferredSize(new java.awt.Dimension(620, 300));

        panelContenido.setBackground(new java.awt.Color(153, 153, 0));
        panelContenido.setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        panelContenido.setLayout(new java.awt.BorderLayout(16, 20));

        lblCuenta.setBackground(new java.awt.Color(22, 73, 70));
        lblCuenta.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblCuenta.setForeground(new java.awt.Color(255, 255, 255));
        lblCuenta.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblCuenta.setIcon(new javax.swing.ImageIcon(getClass().getResource("/IMAGENES/cuenta.png"))); // NOI18N
        lblCuenta.setText("TALLER 3 HERMANOS");
        lblCuenta.setOpaque(true);
        lblCuenta.setPreferredSize(new java.awt.Dimension(480, 72));
        panelContenido.add(lblCuenta, java.awt.BorderLayout.NORTH);

        panelCampos.setBackground(new java.awt.Color(22, 73, 70));
        panelCampos.setLayout(new java.awt.GridLayout(2, 2, 12, 14));

        lblUsuario.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblUsuario.setForeground(new java.awt.Color(255, 255, 204));
        lblUsuario.setText("Usuario del taller");
        panelCampos.add(lblUsuario);

        txtUsuario.setBackground(new java.awt.Color(255, 255, 153));
        panelCampos.add(txtUsuario);

        lblClave.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblClave.setForeground(new java.awt.Color(255, 255, 204));
        lblClave.setText("Contraseña");
        panelCampos.add(lblClave);

        txtClave.setBackground(new java.awt.Color(255, 255, 153));
        panelCampos.add(txtClave);

        panelContenido.add(panelCampos, java.awt.BorderLayout.CENTER);

        panelBotones.setBackground(new java.awt.Color(0, 153, 0));
        panelBotones.setLayout(new java.awt.GridLayout(1, 2, 12, 0));

        btnAcceder.setBackground(new java.awt.Color(0, 153, 0));
        btnAcceder.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnAcceder.setForeground(new java.awt.Color(255, 255, 255));
        btnAcceder.setText("Acceder");
        panelBotones.add(btnAcceder);

        btnRegistro.setBackground(new java.awt.Color(0, 153, 0));
        btnRegistro.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRegistro.setForeground(new java.awt.Color(255, 255, 255));
        btnRegistro.setText("Registrar cuenta");
        panelBotones.add(btnRegistro);

        panelContenido.add(panelBotones, java.awt.BorderLayout.SOUTH);

        getContentPane().add(panelContenido, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents
    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(InicioBD::abrir);
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAcceder;
    private javax.swing.JButton btnRegistro;
    private javax.swing.JLabel lblClave;
    private javax.swing.JLabel lblCuenta;
    private javax.swing.JLabel lblUsuario;
    private javax.swing.JPanel panelBotones;
    private javax.swing.JPanel panelCampos;
    private javax.swing.JPanel panelContenido;
    private javax.swing.JPasswordField txtClave;
    private javax.swing.JTextField txtUsuario;
    // End of variables declaration//GEN-END:variables
}