package com.spaceinvaders.spaceinvaders;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;

public class HiloMusical implements Runnable {
    //VARIABLES
    //Rutas
    private String path1 = "src/main/resources/sound/Musica Fondo 1.wav";
    private String path2 = "src/main/resources/sound/Musica Fondo 2.wav";

    //Clips
    private Clip clip1;
    private Clip clip2;

    //Controladores lógicos para el correcto control del hilo
    private boolean running = true;
    private boolean paused = false;

    //Variables para el control de los clips
    private int currentClip = 1;
    private int clip1Position = 0;
    private int clip2Position = 0;

    public HiloMusical() {
        try  {
            //Inicializamos y abrimos los clips
            clip1 = AudioSystem.getClip();
            clip2 = AudioSystem.getClip();

            AudioInputStream audioStream1 = AudioSystem.getAudioInputStream(new File(path1));
            AudioInputStream audioStream2 = AudioSystem.getAudioInputStream(new File(path2));

            clip1.open(audioStream1);
            clip2.open(audioStream2);

            //Les añadimos Listeners para que puedan intercambiarse uno con otro.
            addLineListenerToClip(clip1, 2);
            addLineListenerToClip(clip2, 1);

        } catch (LineUnavailableException e) {
            System.err.println("Error: No se pudo obtener una línea de audio.");
            e.printStackTrace();
        } catch (UnsupportedAudioFileException e) {
            System.err.println("Error: El archivo de audio no es compatible.");
            e.printStackTrace();
        } catch (IOException e) {
            System.err.println("Error: Problema de E/S al abrir el archivo de audio.");
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Error: Se ha producido un error inesperado.");
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        try {
            while (running) {
                if (currentClip == 1) {
                    playClip(clip1, clip1Position);
                } else if (currentClip == 2) {
                    playClip(clip2, clip2Position);
                }
            }
        } finally {
            clip1.close();
            clip2.close();
        }
    }

    //Añade Listeners a los clips
    private void addLineListenerToClip(Clip clip, int nextClip) {
        clip.addLineListener(event -> {
            //Comprueba que se acabe la canción, pero que no esta pausada (Si no podría cambiarse al pausar)
            if (event.getType() == LineEvent.Type.STOP && !paused) {
                //Atomiza el contenido
                synchronized (HiloMusical.this) {
                    //Reinicia el siguiente clip
                    if (nextClip == 1) {
                        clip1Position = 0;
                    } else {
                        clip2Position = 0;
                    }
                    //Inicia el siguiente clip
                    currentClip = nextClip;
                    HiloMusical.this.notify();
                }
            }
        });
    }

    //Inicia el clip por la última posición que guardó
    private void playClip(Clip clip, int clipPosition) {
        clip.setFramePosition(clipPosition);
        clip.start();
        synchronized (this) {
            try {
                this.wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // Restablece el estado de interrupción
            }
        }
    }

    public void finalizar() {
        synchronized (this) {
            this.notifyAll(); // Despierta el hilo en espera
        }
        running = false; // Detiene el bucle
        clip1.stop(); // Detiene los clips
        clip2.stop();
    }

    //Pausa los clips dependiendo de cuál esté activo
    //Podriamos almacenar la posición en el metodo run, pero para que no esté constantemente almacenando
    //valores unicamente lo haremos cuando lo pongamos en pausa
    public synchronized void pausar() {
        paused = true;
        if (currentClip == 1 && clip1.isRunning()) {
            clip1Position = clip1.getFramePosition();
            clip1.stop();
        } else if (currentClip == 2 && clip2.isRunning()) {
            clip2Position = clip2.getFramePosition();
            clip2.stop();
        }
    }

    //Metodo para reanudar la musica cuando está pausada
    public synchronized void reanudar() {
        paused = false;
        this.notifyAll();
    }
}