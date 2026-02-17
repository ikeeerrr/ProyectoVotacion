package controlador;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import modelo.Comunidad;
import modelo.HiloVotante;
import vista.Vista;

public class Controlador implements ActionListener, MouseListener {
    private Vista vista;
    private ConnectionHelper connectionHelper;
    private static Connection connection;

    public Controlador(Vista vista) throws ClassNotFoundException, SQLException, IOException {
        this.vista = vista;
        
        // 1. Registro de Listeners de los Mapas
        this.vista.MapaEspania.lblCastillaLaMancha.addMouseListener(this);
        this.vista.MapaEspania.lblCastillaYLeon.addMouseListener(this);
        this.vista.MapaEspania.lblExtremadura.addMouseListener(this);
        this.vista.MapaEspania.lblAragon.addMouseListener(this);
        this.vista.MapaEspania.lblAsturias.addMouseListener(this);
        this.vista.MapaEspania.lblBaleares.addMouseListener(this);
        this.vista.MapaEspania.lblCantabria.addMouseListener(this);
        this.vista.MapaEspania.lblGalicia.addMouseListener(this);
        this.vista.MapaEspania.lblMurcia.addMouseListener(this);
        this.vista.MapaEspania.lblNavarra.addMouseListener(this);
        this.vista.MapaEspania.lblRioja.addMouseListener(this);
        this.vista.MapaEspania.lblValencia.addMouseListener(this);
        this.vista.MapaEspania.lblAndalucia.addMouseListener(this);
        this.vista.MapaEspania.lblPaisVasco.addMouseListener(this);
        this.vista.MapaEspania.lblMadrid.addMouseListener(this);
        this.vista.MapaEspania.lblCataluña.addMouseListener(this);
        this.vista.MapaEspania.lblCanarias.addMouseListener(this);
        this.vista.MapaEspania.lblCeuta.addMouseListener(this);
        this.vista.MapaEspania.lblMelilla.addMouseListener(this);

        // 2. Registro de botones "Volver al Mapa"
        this.vista.MapaExtremadura.btnMapa.addActionListener(this);
        this.vista.MapaMancha.btnMapa.addActionListener(this);
        this.vista.MapaLeon.btnMapa.addActionListener(this);
        this.vista.MapaAragon.btnMapa.addActionListener(this);
        this.vista.MapaAsturias.btnMapa.addActionListener(this);
        this.vista.MapaIslasBaleares.btnMapa.addActionListener(this);
        this.vista.MapaCantabria.btnMapa.addActionListener(this);
        this.vista.MapaGalicia.btnMapa.addActionListener(this);
        this.vista.MapaMurcia.btnMapa.addActionListener(this);
        this.vista.MapaNavarra.btnMapa.addActionListener(this);
        this.vista.MapaRioja.btnMapa.addActionListener(this);
        this.vista.MapaAndalucia.btnMapa.addActionListener(this);
        this.vista.MapaPaisVasco.btnMapa.addActionListener(this);
        this.vista.MapaMadrid.btnMapa.addActionListener(this);
        this.vista.MapaCataluña.btnMapa.addActionListener(this);
        this.vista.MapaComValenciana.btnMapa.addActionListener(this);
        this.vista.MapaCeuta.btnMapa.addActionListener(this);
        this.vista.MapaCanarias.btnMapa.addActionListener(this);
        this.vista.MapaMelilla.btnMapa.addActionListener(this);

        // 3. Conexión a BD
        this.connectionHelper = new ConnectionHelper();
        connection = connectionHelper.createConnection();
        
        System.out.println("Conectado a la BD. Ventana principal cargada.");
    }

    // --- MÉTODOS DE LÓGICA DE NEGOCIO ---

    public Comunidad obtenerComunidad(String nombreComunidad) {
        Comunidad comunidad = null;
        String sql = "SELECT * FROM PORCENTAJES_RANGOEDAD WHERE NOMBRE_COMUNIDAD = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, nombreComunidad);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                comunidad = new Comunidad(
                    rs.getString("NOMBRE_COMUNIDAD"), rs.getInt("RANGO_1_9"),
                    rs.getInt("RANGO_10_17"), rs.getInt("RANGO_18_25"),
                    rs.getInt("RANGO_26_40"), rs.getInt("RANGO_41_65"),
                    rs.getInt("RANGO_MAS_66"), rs.getInt("TOTAL_HABITANTES")
                );
            }
        } catch (SQLException e) { e.printStackTrace(); }
        return comunidad;
    }

    public void limpiarVotos() {
        try (Statement st = connection.createStatement()) {
            st.executeUpdate("DELETE FROM VOTOS");
            System.out.println("Urna vaciada. Empezando nuevo recuento...");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public synchronized void insertarVoto(String comunidad, String rango, String partido) {
        String sql = "INSERT INTO VOTOS (NOMBRE_COMUNIDAD, RANGO_EDAD, PARTIDO) VALUES (?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, comunidad);
            ps.setString(2, rango);
            ps.setString(3, partido);
            ps.executeUpdate();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    public void iniciarVotacion(Comunidad comunidadObj) {
        String nombreComunidad = comunidadObj.getNombre();
        int totalHabitantes = comunidadObj.getTotalHabitantes();

        String[] rangos = {"1-9", "10-17", "18-25", "26-40", "41-65", "Mas 66"};
        int[] porcentajes = {
            comunidadObj.getRango1_9(), comunidadObj.getRango10_17(),
            comunidadObj.getRango18_25(), comunidadObj.getRango26_40(),
            comunidadObj.getRango41_65(), comunidadObj.getRangoMas66()
        };

        System.out.println("\nIniciando votación para: " + nombreComunidad);
        int sumaTotalHilos = 0;

        for (int i = 0; i < rangos.length; i++) {
            double habEnRango = (totalHabitantes * porcentajes[i]) / 100.0;
            int numHilos = (int) Math.round(habEnRango / 100000.0);

            // Forzamos al menos 1 hilo si hay porcentaje pero el cálculo da 0 por redondeo
            if (numHilos == 0 && porcentajes[i] > 0) numHilos = 1;

            if (numHilos > 0) {
                // Mensaje específico para menores
                if (rangos[i].equals("1-9") || rangos[i].equals("10-17")) {
                    System.out.println("Rango " + rangos[i] + " (" + porcentajes[i] + "%): lanzando " + numHilos + " hilos. (Menores de edad. No votan).");
                } else {
                    System.out.println("Rango " + rangos[i] + " (" + porcentajes[i] + "%): lanzando " + numHilos + " hilos.");
                }

                // LANZAMOS EL HILO (La clase HiloVotante decidirá si inserta en BD o no)
                for (int j = 0; j < numHilos; j++) {
                    new HiloVotante(nombreComunidad, rangos[i], this).start();
                    sumaTotalHilos++;
                }
            }
        }
        System.out.println("Total hilos lanzados en " + nombreComunidad + ": " + sumaTotalHilos);
    }

    public void mostrarEscrutinioReal() {
        String sql = "SELECT PARTIDO, COUNT(*) as TOTAL FROM VOTOS GROUP BY PARTIDO ORDER BY TOTAL DESC";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ResultSet rs = ps.executeQuery();
            System.out.println("\n--- RESULTADOS ACTUALES ---");
            while (rs.next()) {
                System.out.println("Partido " + rs.getString("PARTIDO") + ": " + rs.getInt("TOTAL") + " votos");
            }
            System.out.println("---------------------------\n");
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // --- EVENTOS ---

    @Override
    public void mouseClicked(MouseEvent e) {
        // Ejemplo con Castilla La Mancha (repite esta lógica para los demás si es necesario)
        // 1. CASTILLA LA MANCHA

        if (e.getSource() == vista.MapaEspania.lblCastillaLaMancha) {
            vista.MapaEspania.setVisible(false);
            vista.MapaMancha.setVisible(true);

            Comunidad com = obtenerComunidad("Castilla La Mancha");
            if (com != null) {
                new Thread(() -> {
                    limpiarVotos();
                    iniciarVotacion(com);
                    try { Thread.sleep(3000); } catch (InterruptedException ex) {}
                    mostrarEscrutinioReal();
                }).start();
            }
        }
    	
        

        // 2. CASTILLA Y LEÓN
        if (e.getSource() == vista.MapaEspania.lblCastillaYLeon) {
            vista.MapaEspania.setVisible(false);
            vista.MapaLeon.setVisible(true);    
        }

        // 3. EXTREMADURA  
        if (e.getSource() == vista.MapaEspania.lblExtremadura) {
            vista.MapaEspania.setVisible(false);
            vista.MapaExtremadura.setVisible(true);

          
        }

        // 4. GALICIA  
        if (e.getSource() == vista.MapaEspania.lblGalicia) {
            vista.MapaEspania.setVisible(false);
            vista.MapaGalicia.setVisible(true);

           
        }

        // 5. ARAGÓN  
        if (e.getSource() == vista.MapaEspania.lblAragon) {
            vista.MapaEspania.setVisible(false);
            vista.MapaAragon.setVisible(true);

        }

        // 6. ASTURIAS  
        if (e.getSource() == vista.MapaEspania.lblAsturias) {
            vista.MapaEspania.setVisible(false);
            vista.MapaAsturias.setVisible(true);

            
        }

        // 7. CANTABRIA  
        if (e.getSource() == vista.MapaEspania.lblCantabria) {
            vista.MapaEspania.setVisible(false);
            vista.MapaCantabria.setVisible(true);

           
        }

        // 8. ISLAS BALEARES  
        if (e.getSource() == vista.MapaEspania.lblBaleares) {
            vista.MapaEspania.setVisible(false);
            vista.MapaIslasBaleares.setVisible(true);

           
        }

        // 9. LA RIOJA  
        if (e.getSource() == vista.MapaEspania.lblRioja) {
            vista.MapaEspania.setVisible(false);
            vista.MapaRioja.setVisible(true);

           
        }

        // 10. MURCIA  
        if (e.getSource() == vista.MapaEspania.lblMurcia) {
            vista.MapaEspania.setVisible(false);
            vista.MapaMurcia.setVisible(true);

        }

        // 11. NAVARRA  
        if (e.getSource() == vista.MapaEspania.lblNavarra) {
            vista.MapaEspania.setVisible(false);
            vista.MapaNavarra.setVisible(true);

            
        }

        // 12. COMUNIDAD VALENCIANA  
        if (e.getSource() == vista.MapaEspania.lblValencia) {
            vista.MapaEspania.setVisible(false);
            vista.MapaComValenciana.setVisible(true);

          

        }

        // 13. ANDALUCÍA  
        if (e.getSource() == vista.MapaEspania.lblAndalucia) {
            vista.MapaEspania.setVisible(false);
            vista.MapaAndalucia.setVisible(true);

           
        }

        // 14. PAIS VASCO  
        if (e.getSource() == vista.MapaEspania.lblPaisVasco) {
            vista.MapaEspania.setVisible(false);
            vista.MapaPaisVasco.setVisible(true);

        }

        // 15. MADRID  
        if (e.getSource() == vista.MapaEspania.lblMadrid) {
            vista.MapaEspania.setVisible(false);
            vista.MapaMadrid.setVisible(true);

            
        }

        // 16. CATALUÑA  
        if (e.getSource() == vista.MapaEspania.lblCataluña) {
            vista.MapaEspania.setVisible(false);
            vista.MapaCataluña.setVisible(true);

        }
        
        //17.CEUTA
        if (e.getSource() == vista.MapaEspania.lblCeuta) {
            vista.MapaEspania.setVisible(false);
            vista.MapaCeuta.setVisible(true);

        }
        //18.MELILLA
        if (e.getSource() == vista.MapaEspania.lblMelilla) {
            vista.MapaEspania.setVisible(false);
            vista.MapaMelilla.setVisible(true);

        }
        //19.CANARIAS
        if (e.getSource() == vista.MapaEspania.lblCanarias) {
            vista.MapaEspania.setVisible(false);
            vista.MapaCanarias.setVisible(true);

        }
    }


    @Override
    public void actionPerformed(ActionEvent e) {
        // Lógica de los botones "Volver"
        if (e.getSource() == vista.MapaMancha.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaMancha.setVisible(false);
        }
    
        
    	if (e.getSource() == vista.MapaExtremadura.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaExtremadura.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaLeon.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaLeon.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaMancha.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaMancha.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaAragon.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaAragon.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaAsturias.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaAsturias.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaIslasBaleares.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaIslasBaleares.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaCantabria.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaCantabria.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaGalicia.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaGalicia.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaMurcia.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaMurcia.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaNavarra.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaNavarra.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaRioja.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaRioja.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaComValenciana.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaComValenciana.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaAndalucia.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaAndalucia.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaPaisVasco.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaPaisVasco.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaMadrid.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaMadrid.setVisible(false); 
        }
        else if (e.getSource() == vista.MapaCataluña.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaCataluña.setVisible(false); 
        }
    	
        else if (e.getSource() == vista.MapaMelilla.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaMelilla.setVisible(false); 
        } else if (e.getSource() == vista.MapaCeuta.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaCeuta.setVisible(false); 
        } else if (e.getSource() == vista.MapaCanarias.btnMapa) {
            vista.MapaEspania.setVisible(true);
            vista.MapaCanarias.setVisible(false); 
        }
    }

    // Métodos obligatorios vacíos
    @Override public void mousePressed(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
}