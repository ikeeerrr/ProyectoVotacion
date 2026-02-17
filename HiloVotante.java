package modelo;

import java.util.Random;
import controlador.Controlador;

public class HiloVotante extends Thread {

    private String comunidad;
    private String rangoEdad;
    private Controlador controlador;

    public HiloVotante(String comunidad, String rangoEdad, Controlador controlador) {
        this.comunidad = comunidad;
        this.rangoEdad = rangoEdad;
        this.controlador = controlador;
    }

    @Override
    public void run() {
        try {
            // 1. Intentar generar un voto
            String partidoVotado = generarVoto();

            // 2. Si el partido es distinto de null, se registra en la BD
            if (partidoVotado != null) {
                controlador.insertarVoto(this.comunidad, this.rangoEdad, partidoVotado);
                // System.out.println("Voto registrado: " + partidoVotado + " (" + rangoEdad + ")");
            } else {
                // El hilo se ejecuta pero no guarda nada (caso de los menores)
                System.out.println("Hilo finalizado: Habitante de " + rangoEdad + " no tiene edad legal.");
            }

            // 3. Simular el tiempo de procesamiento (100ms)
            Thread.sleep(100);

        } catch (InterruptedException e) {
            System.err.println("Error en el hilo de votación: " + e.getMessage());
        }
    }

    private String generarVoto() {
        Random rand = new Random();
        int valor = rand.nextInt(101); // 0 a 100

        switch (rangoEdad) {
            case "1-9":
            case "10-17":
                // Los hilos se lanzan pero retornan null para no insertar en BD
                return null;

            case "18-25":
                if (valor <= 30) return "Partido X";
                if (valor <= 50) return "Partido Y";
                if (valor <= 70) return "Partido W";
                return "Partido Z";

            case "26-40":
                if (valor <= 20) return "Partido X";
                if (valor <= 55) return "Partido Y";
                if (valor <= 85) return "Partido W";
                return "Partido Z";

            case "41-65":
                if (valor <= 10) return "Partido X";
                if (valor <= 55) return "Partido Y";
                if (valor <= 90) return "Partido W";
                return "Partido Z";

            case "Mas 66":
                if (valor <= 25) return "Partido X";
                if (valor <= 60) return "Partido Y";
                if (valor <= 95) return "Partido W";
                return "Partido Z";

            default:
                return null;
        }
    }
}