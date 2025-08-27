package com.spaceinvaders.spaceinvaders;

import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.control.Button;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextAlignment;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.nio.file.Files;
import java.nio.file.Paths;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;

import javafx.scene.image.PixelReader;
import javafx.scene.image.WritablePixelFormat;

import javafx.scene.image.ImageView;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;


public class SpaceInvaders extends Application {

    // Variables
    static final Random RAND = new Random();
    static final int WIDTH = 800;
    static final int HEIGHT = 600;
    static final int PLAYER_SIZE = 60;
    static final Image PLAYER_IMG = new Image("file:images/player.png");
    static final Image EXPLOSION_IMG = new Image("file:images/explosion.png");
    static final int EXPLOSION_W = 128;
    static final int EXPLOSION_ROWS = 3;
    static final int EXPLOSION_COL = 3;
    static final int EXPLOSION_H = 128;
    static final int EXPLOSION_STEPS = 15;
    static GraphicsContext gc;
    private Timeline timeline;

    static final Image BOMBS_IMG[] = {
            new Image("file:images/1.png"),
            new Image("file:images/2.png"),
            new Image("file:images/3.png"),
            new Image("file:images/4.png"),
            new Image("file:images/5.png"),
            new Image("file:images/6.png"),
            new Image("file:images/7.png"),
            new Image("file:images/8.png"),
            new Image("file:images/9.png"),
            new Image("file:images/10.png"),
    };
    final int MAX_BOMBS = 10, MAX_SHOTS = MAX_BOMBS * 2;
    boolean gameOver = false;

    static Rocket player;
    List<Shot> shots;
    List<Universe> univ;
    List<Bomb> Bombs;

    private double mouseX;


    //Booleans para controlar los menus de ESC y P
    boolean paused = false;
    boolean stoped = false;

    //Instancias del hilo.
    HiloMusical hiloMusical = new HiloMusical();
    Thread hiloMusicalThread = new Thread(hiloMusical);

    //Instancias de los sonidos
    FXSound disparos = new FXSound("src/main/resources/sound/Sonido disparo Usuario.wav");
    FXSound explosionEnemigo = new FXSound("src/main/resources//sound/Muerte enemigo.wav");
    FXSound explosionJugador = new FXSound("src/main/resources//sound/Muerte Usuario.wav");
    FXSound muerteJugador = new FXSound("src/main/resources//sound/Musica Muerte.wav");

    //Bolean para saber si el jugador esta muerto
    boolean muerteJugadorPlayed = false;

    // Start
    public void start(Stage stage) throws Exception {
        hiloMusicalThread.start();

        Canvas canvas = new Canvas(WIDTH, HEIGHT);
        gc = canvas.getGraphicsContext2D();
        timeline = new Timeline(new KeyFrame(Duration.millis(100), e -> run(gc)));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
        canvas.setCursor(Cursor.MOVE);
        canvas.setOnMouseMoved(e -> mouseX = e.getX());

        canvas.setOnMouseClicked(e -> {
            //Cada vez que clicamos se genera un disparo, por lo que tambien debemos reanudar el sonido del disparo.
            //Evitamos tambien que suene el sonido mientras esté pausado
            if (!paused) {
                disparos.play();
            }
            if (shots.size() < MAX_SHOTS) shots.add(player.shoot());
            if (gameOver) {
                muerteJugador.stopSound();
                hiloMusical.reanudar();
                muerteJugadorPlayed = false;
                gameOver = false;
                setup();
            }
        });

        setup();
        stage.setScene(new Scene(new StackPane(canvas)));
        stage.setTitle("Space Invaders");

        //Cierre del programa
        stage.setOnCloseRequest(event -> {
            hiloMusical.finalizar();
            try {
                hiloMusicalThread.join();
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            System.exit(0);
        });

        //Texto que aparece en caso de pausar el juego.
        Text pauseText = new Text("Pause");
        pauseText.setFill(Color.WHITE);
        pauseText.setFont(Font.font(50));
        pauseText.setVisible(false);

        //El texto necesita un lugar donde aparecer.
        StackPane root = new StackPane(canvas, pauseText);
        stage.setScene(new Scene(root));
        stage.setTitle("Space Invaders");


        //Código para el Menú y la Pausa en cado de pulsar...
        stage.getScene().setOnKeyPressed(e -> {
            switch (e.getCode()) {
                case ESCAPE:
                    if (!paused) { // Impido que si estoy en pausa con 'P' pueda pulsar 'ESC'
                        timeline.pause();
                        abrirMenu();
                    }
                    break;

                case P:
                    paused = !paused; // Alternamos el estado de pausa con P

                    if (paused) {
                        timeline.pause();
                        if (!stoped) {
                            hiloMusical.pausar();
                        }
                    } else {
                        timeline.play();
                        if (!stoped) {
                            hiloMusical.reanudar();
                        }
                    }


                    pauseText.setVisible(paused);
                    break;
            }
        });
        stage.show();
    }

    private void setup() {
        univ = new ArrayList<>();
        shots = new ArrayList<>();
        Bombs = new ArrayList<>();
        player = new Rocket(WIDTH / 2, HEIGHT - PLAYER_SIZE, PLAYER_SIZE);
        player.score = 0;
        IntStream.range(0, MAX_BOMBS).mapToObj(i -> this.newBomb()).forEach(Bombs::add);
    }

    private void run(GraphicsContext gc) {
        gc.setFill(Color.grayRgb(20));
        gc.fillRect(0, 0, WIDTH, HEIGHT);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setFont(Font.font(20));
        gc.setFill(Color.WHITE);
        gc.fillText("Score: " + player.score, 60, 20);

        if (gameOver) {
            gc.setFont(Font.font(35));
            gc.setFill(Color.YELLOW);
            if (!muerteJugadorPlayed) {
                hiloMusical.pausar();
                muerteJugador.playSoundLooped();
                muerteJugadorPlayed = true;
            }
            gc.fillText("Game Over \n Your Score is: " + player.score + " \n Click to play again", WIDTH / 2, HEIGHT / 2.5);
        }
        univ.forEach(Universe::draw);
        player.update();
        player.draw();
        player.posX = (int) mouseX;

        Bombs.stream().peek(Rocket::update).peek(Rocket::draw).forEach(e -> {
            if (player.colide(e) && !player.exploding) {
                player.explode();
                explosionJugador.play();
            }
        });

        for (int i = shots.size() - 1; i >= 0; i--) {
            Shot shot = shots.get(i);
            if (shot.posY < 0 || shot.toRemove) {
                shots.remove(i);
                continue;
            }
            shot.update();
            shot.draw();
            for (Bomb bomb : Bombs) {
                if (shot.colide(bomb) && !bomb.exploding) {
                    //Cuando una bomba (enemigo) explota reanudamos el sonido de la explosión
                    explosionEnemigo.play();
                    player.score++;
                    bomb.explode();
                    shot.toRemove = true;
                }
            }
        }

        for (int i = Bombs.size() - 1; i >= 0; i--) {
            if (Bombs.get(i).destroyed) {
                Bombs.set(i, newBomb());
            }
        }

        gameOver = player.destroyed;

        if (RAND.nextInt(10) > 2) {
            univ.add(new Universe());
        }
        for (int i = 0; i < univ.size(); i++) {
            if (univ.get(i).posY > HEIGHT)
                univ.remove(i);
        }
    }

    private Bomb newBomb() {
        return new Bomb(50 + RAND.nextInt(WIDTH - 100), 0, PLAYER_SIZE, RAND.nextInt(BOMBS_IMG.length));
    }

    static int distance(int x1, int y1, int x2, int y2) {
        return (int) Math.sqrt(Math.pow((x1 - x2), 2) + Math.pow((y1 - y2), 2));
    }

    public void abrirMenu() {
        //Ventana a parte de la principal.
        Stage menu = new Stage();
        //No podemos seleccionar la ventana del juego mientras esta ventana este abierta
        menu.initModality(Modality.APPLICATION_MODAL);
        menu.setTitle("Menu de pausa");

        //TextField para poder introducir el nombre de tu partida
        TextField nombreArchivoField = new TextField();
        nombreArchivoField.setPromptText("Nombre de la partida");

        //Boton de carga con su metodo al pulsar
        Button botonCarga = new Button("Cargar Partida");
        botonCarga.setOnAction(e -> cargarPartida(nombreArchivoField.getText()));

        //Boton de guardado con su metodo al pulsar.
        Button botonGuardar = new Button("Guardar Partida");
        botonGuardar.setOnAction(e -> guardarPartida(nombreArchivoField.getText()));

        //Checkbox con el control de la música
        CheckBox musicOn = new CheckBox("Música");
        musicOn.setSelected(!stoped);
        musicOn.setOnAction(e -> {
            if (musicOn.isSelected()) {
                hiloMusical.reanudar();
                stoped = false;

            } else {
                hiloMusical.pausar();
                stoped = true;
            }
        });

        // Lista de todas las partidas que han sido guardadas.
        ListView<String> listaPartidas = new ListView<>();
        File carpetaSaves = new File("src/main/resources/saves");

        // Comprobamos que sea un directorio.
        if (carpetaSaves.exists() && carpetaSaves.isDirectory()) {
            int contador = 0; // Contador para limitar a 5 elementos
            for (File archivo : carpetaSaves.listFiles()) {
                if (archivo.isFile() && archivo.getName().endsWith(".dat")) {
                    listaPartidas.getItems().add(archivo.getName());
                    contador++;
                    if (contador >= 5) { // Limitador de partidas. Quitar si quiero ver todas.
                        break;
                    }
                }
            }
        }

        // Configuración de cada una de las filas de la lista.
        listaPartidas.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(String nombreArchivo, boolean empty) {
                super.updateItem(nombreArchivo, empty);

                if (empty || nombreArchivo == null) {
                    setGraphic(null);
                } else {
                    // Una etiqueta con el nombre del archivo
                    Label nombreLabel = new Label(nombreArchivo.replace(".dat", "")); // Le quitamos la extensión

                    // La imagen de la partida guardada tiene el mismo nombre pero la extensión es un .png en vez de un .sav
                    String rutaImagen = "src/main/resources/saves/images/" + nombreArchivo.replace(".dat", ".png");
                    File archivoImagen = new File(rutaImagen);

                    ImageView imageView = new ImageView();
                    imageView.setFitWidth(50); // Ancho de la imagen
                    imageView.setFitHeight(50); // Alto de la imagen

                    // Vinculamos el archivo de la imagen al ImageView
                    if (archivoImagen.exists()) {
                        Image imagen = new Image(archivoImagen.toURI().toString());
                        imageView.setImage(imagen);
                    } else {
                        System.out.println("Imagen no encontrada para " + nombreArchivo);
                    }

                    // HBox para mostrar ordenadamente la imagen y después el nombre.
                    HBox hBox = new HBox(10, imageView, nombreLabel);
                    hBox.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(hBox);
                    setPrefHeight(60); // Altura suficiente para mostrar bien la fila
                }
            }
        });

// En caso de seleccionar un elemento de la lista quiero poder tanto guardarlo como cargarlo
// Rellenar el campo con el nombre del archivo seleccionado
        listaPartidas.setOnMouseClicked(event -> {
            String partidaSeleccionada = listaPartidas.getSelectionModel().getSelectedItem();
            if (partidaSeleccionada != null) {
                nombreArchivoField.setText(partidaSeleccionada);
            }
        });


        // Creamos un VBOX para poder organizar todos los elementos que hemos añadido
        VBox vboxLayout = new VBox(10);
        //Le añadimos todos los objetos en orden, de arriba a abajo.
        vboxLayout.getChildren().addAll(musicOn, listaPartidas, nombreArchivoField, botonGuardar, botonCarga);

        //Creamos la escena (o ventana) en la que queremos que se muestre con el VBox y los tamaños de la misma
        Scene menuScene = new Scene(vboxLayout, WIDTH, HEIGHT);
        menu.setScene(menuScene);

        //En caso de cerrarlo queremos que vuelva a reanudar el juego.
        menu.setOnCloseRequest(event -> {
            timeline.play();
        });

        //Tambien queremos que se cierre y se reanude el juego en caso de volver a pulsar Esc.
        menu.getScene().setOnKeyPressed(e -> {
            switch (e.getCode()) {
                case ESCAPE:
                    timeline.play();
                    menu.close();
                    break;
            }
        });

        //Muestra el menú
        menu.show();
    }


    public void guardarPartida(String nombreArchivo) { //El método guardar recibe el contenido del TextField como String
        if (nombreArchivo != null && !nombreArchivo.isEmpty()) {
            String rutaArchivo = "src/main/resources/saves/" + nombreArchivo;

            //Compobamos que no tenga el .sav, por si acaso
            if (!rutaArchivo.contains(".dat")) {
                rutaArchivo += ".dat";
            }
            try {
                Files.createDirectories(Paths.get("src/main/resources/saves")); // Crea la carpeta si no existe
                //Guardamos la partida serializando los objetos.
                try (ObjectOutputStream outputStream = new ObjectOutputStream(new FileOutputStream(rutaArchivo))) {
                    outputStream.writeObject(player);
                    outputStream.writeObject(shots);
                    outputStream.writeObject(univ);
                    outputStream.writeObject(Bombs);
                }

                String rutaImagen = "src/main/resources/saves/images/"; //Directorio de las imagenes
                //En caso de no existir se genera el directorio.
                Files.createDirectories(Paths.get(rutaImagen));

                //WritableImage 'escribe' una imagen con un ancho y un alto
                WritableImage image = new WritableImage((int) gc.getCanvas().getWidth(), (int) gc.getCanvas().getHeight());
                //Pasa una snapshot del videojuego al objeto image.
                gc.getCanvas().snapshot(null, image);


                PixelReader pixelReader = image.getPixelReader();
                BufferedImage bufferedImage = new BufferedImage((int) image.getWidth(), (int) image.getHeight(), BufferedImage.TYPE_INT_ARGB);
                WritablePixelFormat<IntBuffer> format = WritablePixelFormat.getIntArgbInstance();
                //Al final una imagen no es mas que un conjunto ordenado de pixeles y estos son solo datos sobre su ARGB
                // por lo que necesitaremos un Buffered y un Writable

                int[] buffer = new int[(int) image.getWidth() * (int) image.getHeight()];
                //Array de enteros con un tamaño igual al area de pixeles de la imagen

                pixelReader.getPixels(0, 0, (int) image.getWidth(), (int) image.getHeight(), format, buffer, 0, (int) image.getWidth());
                bufferedImage.setRGB(0, 0, (int) image.getWidth(), (int) image.getHeight(), buffer, 0, (int) image.getWidth());


                //Guardamos o sobrescribimos el archivo de la imagen
                File outputFile = new File(rutaImagen + nombreArchivo + ".png");
                ImageIO.write(bufferedImage, "png", outputFile);

            } catch (IOException e) {
                System.err.println("Error al guardar.");
            }

        } else {
            System.err.println("Debe introducir un nombre de partida.");
        }
    }

    public void cargarPartida(String nombreArchivo) {
        if (!(nombreArchivo == null || nombreArchivo.isEmpty())) {
            String rutaArchivo = "src/main/resources/saves/" + nombreArchivo;
            try (ObjectInputStream inputStream = new ObjectInputStream(new FileInputStream(rutaArchivo))) {
                //Deserializamos el contenido del archivo y le asignamos a cada variable su contenido
                //Debemos hacerlo en el mismo orden que tuvimos cuando lo serializamos.
                player = (Rocket) inputStream.readObject();
                shots = (List<Shot>) inputStream.readObject();
                univ = (List<Universe>) inputStream.readObject();
                Bombs = (List<Bomb>) inputStream.readObject();
            } catch (IOException | ClassNotFoundException e) {
                System.err.println("Error al cargar");
            }
        } else {
            System.err.println("Debe seleccionar una partida");
        }
    }


    public static void main(String[] args) {
        launch();
    }

}