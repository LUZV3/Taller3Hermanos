public class REGISTRO extends javax.swing.JFrame {
    private CuentasBD cuentas;
    public REGISTRO() {
        initComponents();
        setLocationRelativeTo(null);
        var imagen=getClass().getResource("/IMAGENES/cuenta.png");
        if(imagen!=null) lblCuenta.setIcon(new javax.swing.ImageIcon(new javax.swing.ImageIcon(imagen).getImage().getScaledInstance(40,40,java.awt.Image.SCALE_SMOOTH)));
        btnCancelar.addActionListener(e -> dispose());
        btnGuardar.addActionListener(e -> guardar());
    }
    public REGISTRO(ConexionBD conexion) {this();cuentas=new CuentasBD(conexion);}
    private void guardar() {
        if(cuentas==null) return;
        char[] p=clave.getPassword(), r=repetir.getPassword(), a=claveAdmin.getPassword();
        try {
            if (!java.util.Arrays.equals(p,r)) throw new IllegalArgumentException("Las contraseñas deben coincidir.");
            var autorizador = admin.getText().isBlank() ? null : cuentas.acceder(admin.getText(),a);
            cuentas.registrar(nombre.getText(),usuario.getText(),p,(String)rol.getSelectedItem(),autorizador);
            javax.swing.JOptionPane.showMessageDialog(null,"Cuenta registrada. Ya puedes acceder."); dispose();
        } catch (Exception ex) {
            javax.swing.JOptionPane.showMessageDialog(null,ex instanceof java.sql.SQLException sql
                    ? InicioBD.explicar(sql) : ex.getMessage());
        } finally { java.util.Arrays.fill(p,'\0'); java.util.Arrays.fill(r,'\0'); java.util.Arrays.fill(a,'\0'); }
    }
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        panelContenido = new javax.swing.JPanel();
        lblCuenta = new javax.swing.JLabel();
        panelCampos = new javax.swing.JPanel();
        lblNombre = new javax.swing.JLabel();
        nombre = new javax.swing.JTextField();
        lblUsuario = new javax.swing.JLabel();
        usuario = new javax.swing.JTextField();
        lblClave = new javax.swing.JLabel();
        clave = new javax.swing.JPasswordField();
        lblRepetir = new javax.swing.JLabel();
        repetir = new javax.swing.JPasswordField();
        lblRol = new javax.swing.JLabel();
        rol = new javax.swing.JComboBox();
        lblAdmin = new javax.swing.JLabel();
        admin = new javax.swing.JTextField();
        lblAdminClave = new javax.swing.JLabel();
        claveAdmin = new javax.swing.JPasswordField();
        panelBotones = new javax.swing.JPanel();
        btnGuardar = new javax.swing.JButton();
        btnCancelar = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("REGISTRO Taller 3 Hermanos");
        setPreferredSize(new java.awt.Dimension(620, 560));

        panelContenido.setBackground(new java.awt.Color(153, 153, 0));
        panelContenido.setBorder(javax.swing.BorderFactory.createEmptyBorder(24, 28, 24, 28));
        panelContenido.setLayout(new java.awt.BorderLayout(16, 20));

        lblCuenta.setText("Registro de cuenta");
        lblCuenta.setIcon(new javax.swing.ImageIcon(getClass().getResource("/IMAGENES/cuenta.png"))); // NOI18N
        lblCuenta.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblCuenta.setBackground(new java.awt.Color(22, 73, 70));
        lblCuenta.setForeground(new java.awt.Color(255, 255, 255));
        lblCuenta.setOpaque(true);
        lblCuenta.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblCuenta.setPreferredSize(new java.awt.Dimension(480, 72));
        panelContenido.add(lblCuenta, java.awt.BorderLayout.NORTH);

        panelCampos.setBackground(new java.awt.Color(22, 73, 70));
        panelCampos.setLayout(new java.awt.GridLayout(7, 2, 12, 14));

        lblNombre.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblNombre.setForeground(new java.awt.Color(255, 255, 204));
        lblNombre.setText("Nombre completo");
        panelCampos.add(lblNombre);

        nombre.setBackground(new java.awt.Color(255, 255, 153));
        nombre.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                nombreActionPerformed(evt);
            }
        });
        panelCampos.add(nombre);

        lblUsuario.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblUsuario.setForeground(new java.awt.Color(255, 255, 204));
        lblUsuario.setText("Usuario");
        panelCampos.add(lblUsuario);

        usuario.setBackground(new java.awt.Color(255, 255, 153));
        panelCampos.add(usuario);

        lblClave.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblClave.setForeground(new java.awt.Color(255, 255, 204));
        lblClave.setText("Contraseña de al menos 8 caracteres");
        panelCampos.add(lblClave);

        clave.setBackground(new java.awt.Color(255, 255, 153));
        panelCampos.add(clave);

        lblRepetir.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblRepetir.setForeground(new java.awt.Color(255, 255, 204));
        lblRepetir.setText("Repite la contraseña");
        panelCampos.add(lblRepetir);

        repetir.setBackground(new java.awt.Color(255, 255, 153));
        panelCampos.add(repetir);

        lblRol.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblRol.setForeground(new java.awt.Color(255, 255, 204));
        lblRol.setText("Tipo de cuenta");
        panelCampos.add(lblRol);

        rol.setBackground(new java.awt.Color(255, 255, 153));
        rol.setModel(new javax.swing.DefaultComboBoxModel(new String[] { "Trabajador", "Administrador" }));
        panelCampos.add(rol);

        lblAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblAdmin.setForeground(new java.awt.Color(255, 255, 204));
        lblAdmin.setText("Usuario que autoriza otro administrador");
        panelCampos.add(lblAdmin);

        admin.setBackground(new java.awt.Color(255, 255, 153));
        panelCampos.add(admin);

        lblAdminClave.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblAdminClave.setForeground(new java.awt.Color(255, 255, 204));
        lblAdminClave.setText("Contraseña de quien autoriza");
        panelCampos.add(lblAdminClave);

        claveAdmin.setBackground(new java.awt.Color(255, 255, 153));
        panelCampos.add(claveAdmin);

        panelContenido.add(panelCampos, java.awt.BorderLayout.CENTER);

        panelBotones.setBackground(new java.awt.Color(0, 153, 0));
        panelBotones.setLayout(new java.awt.GridLayout(1, 2, 12, 0));

        btnGuardar.setBackground(new java.awt.Color(0, 153, 0));
        btnGuardar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnGuardar.setForeground(new java.awt.Color(255, 255, 255));
        btnGuardar.setText("Registrar cuenta");
        panelBotones.add(btnGuardar);

        btnCancelar.setBackground(new java.awt.Color(0, 153, 0));
        btnCancelar.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnCancelar.setForeground(new java.awt.Color(255, 255, 255));
        btnCancelar.setText("Cancelar");
        panelBotones.add(btnCancelar);

        panelContenido.add(panelBotones, java.awt.BorderLayout.SOUTH);

        getContentPane().add(panelContenido, java.awt.BorderLayout.CENTER);

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void nombreActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_nombreActionPerformed
        // TODO add your handling code here:
    }//GEN-LAST:event_nombreActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JTextField admin;
    private javax.swing.JButton btnCancelar;
    private javax.swing.JButton btnGuardar;
    private javax.swing.JPasswordField clave;
    private javax.swing.JPasswordField claveAdmin;
    private javax.swing.JLabel lblAdmin;
    private javax.swing.JLabel lblAdminClave;
    private javax.swing.JLabel lblClave;
    private javax.swing.JLabel lblCuenta;
    private javax.swing.JLabel lblNombre;
    private javax.swing.JLabel lblRepetir;
    private javax.swing.JLabel lblRol;
    private javax.swing.JLabel lblUsuario;
    private javax.swing.JTextField nombre;
    private javax.swing.JPanel panelBotones;
    private javax.swing.JPanel panelCampos;
    private javax.swing.JPanel panelContenido;
    private javax.swing.JPasswordField repetir;
    private javax.swing.JComboBox rol;
    private javax.swing.JTextField usuario;
    // End of variables declaration//GEN-END:variables
}