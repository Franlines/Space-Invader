package com.spaceinvaders.spaceinvaders;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;

public class FXSound {
    //VARIABLES
    private String path;
    private Clip clip;
    private boolean isLooping = false; //True si el sonido lo queremos en bucle, como la muerte del jugador

    public FXSound(String path){
        this.path = path;
    }

    //Metodo para reproducir el sonido una unica vez
    public void play() {
        try {
            AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(new File(path));
            clip = AudioSystem.getClip();
            clip.open(audioInputStream); // Abre el audio
            clip.setFramePosition(0); // Reinicia el clip
            clip.start(); // Comienza la reproducción
        } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
            e.printStackTrace();
        }
    }

    //Metodo para reproducir el sonido en bucle
    public void playSoundLooped() {
        if (clip == null || !clip.isActive()) {
            try {
                AudioInputStream audioInputStream = AudioSystem.getAudioInputStream(new File(path));
                clip = AudioSystem.getClip();
                clip.open(audioInputStream);
                clip.setFramePosition(0); // Reinicia el clip al principio
                clip.start(); // Comienza la reproducción
                isLooping = true; // Indica que el sonido está en bucle

                // Añade un LineListener para que entre en bucle
                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP && isLooping) {
                        clip.setFramePosition(0); // Reinicia el clip al principio
                        clip.start(); // Vuelve a reproducir el sonido
                    }
                });
            } catch (UnsupportedAudioFileException | IOException | LineUnavailableException e) {
                e.printStackTrace();
            }
        }
    }

    //Metodo para parar el sonido
    public void stopSound() {
        if (clip != null && clip.isRunning()) {
            clip.stop(); // Detiene la reproducción
            clip.setFramePosition(0); // Reinicia el clip al principio
            clip.close(); //Cierra el clip
            isLooping = false; // Indica que el sonido ya no está en bucle
        }
    }
}