package f.demo1;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;

public class WaveSimulation extends Application {

    // --- PARAMETRY FIZYCZNE ---
    // k (liczba falowa) = zagęszczenie fali w przestrzeni
    private double k1 = 5.0;
    private double k2 = 5.5;

    // w (częstość kołowa) = szybkość zmian w czasie
    private double w1 = 8.0;
    private double w2 = 9.0;

    private double amplitude = 50.0; // Amplituda (wysokość) w pikselach
    private double time = 0.0;       // Czas symulacji
    private boolean isPaused = false;

    // --- ELEMENTY GUI ---
    private Canvas canvas;
    private Label statsLabel;

    // Checkboxy sterujące widocznością
    private CheckBox showComponentsCB;
    private CheckBox showEnvelopeCB;
    private CheckBox showSumCB;
    private CheckBox showParticlesCB;

    // Ustawienia okna
    private final int WIDTH = 1000;
    private final int HEIGHT = 600;

    @Override
    public void start(Stage primaryStage) {
        // Główny kontener z ciemnym tłem
        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #222;");

        // 1. Panel Rysowania (Canvas) - Centrum
        canvas = new Canvas(WIDTH, HEIGHT);
        root.setCenter(canvas);

        // 2. Panel Sterowania - Prawa strona
        VBox controls = new VBox(10); // Odstęp 10px między elementami
        controls.setPadding(new Insets(15));
        controls.setPrefWidth(320); // Nieco szerszy panel dla czytelności napisów
        controls.setStyle("-fx-background-color: #333; -fx-text-fill: white;");
        controls.setAlignment(Pos.TOP_LEFT);

        Label title = new Label("Parametry Fali");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        title.setTextFill(Color.WHITE);

        // --- SEKCJA FALI 1 ---
        Label header1 = new Label("FALA 1 (Niebieska)");
        header1.setTextFill(Color.CYAN);
        header1.setFont(Font.font("Arial", FontWeight.BOLD, 14));

        Label lk1 = createParamLabel("k1: Liczba falowa (zagęszczenie)");
        Slider k1Slider = createSlider(1.0, 15.0, k1);

        Label lw1 = createParamLabel("w1: Częstość kołowa (szybkość)");
        Slider w1Slider = createSlider(1.0, 20.0, w1);

        // --- SEKCJA FALI 2 ---
        Label header2 = new Label("FALA 2 (Czerwona)");
        header2.setTextFill(Color.TOMATO);
        header2.setFont(Font.font("Arial", FontWeight.BOLD, 14));

        Label lk2 = createParamLabel("k2: Liczba falowa (zagęszczenie)");
        Slider k2Slider = createSlider(1.0, 15.0, k2);

        Label lw2 = createParamLabel("w2: Częstość kołowa (szybkość)");
        Slider w2Slider = createSlider(1.0, 20.0, w2);

        // --- Podpięcie listenerów (reakcja na ruch suwaka) ---
        k1Slider.valueProperty().addListener((obs, old, val) -> k1 = val.doubleValue());
        k2Slider.valueProperty().addListener((obs, old, val) -> k2 = val.doubleValue());
        w1Slider.valueProperty().addListener((obs, old, val) -> w1 = val.doubleValue());
        w2Slider.valueProperty().addListener((obs, old, val) -> w2 = val.doubleValue());

        // --- SEKCJA WIDOKU ---
        Label headerView = new Label("Widok");
        headerView.setTextFill(Color.WHITE);
        headerView.setFont(Font.font("Arial", FontWeight.BOLD, 14));

        showComponentsCB = createStyledCheckBox("Pokaż składowe (Czerwona i Niebieska)", true);
        showSumCB = createStyledCheckBox("Pokaż Superpozycję (Zielona)", true);
        showEnvelopeCB = createStyledCheckBox("Pokaż Kopertę (Obwiednia)", true);
        showParticlesCB = createStyledCheckBox("Śledź punkty (Tor ruchu)", true);

        // Przycisk Pauzy
        Button pauseBtn = new Button("Pauza / Start");
        pauseBtn.setMaxWidth(Double.MAX_VALUE);
        pauseBtn.setStyle("-fx-font-size: 14px; -fx-base: #555; -fx-text-fill: white;");
        pauseBtn.setOnAction(e -> isPaused = !isPaused);

        // Statystyki na dole
        statsLabel = new Label();
        statsLabel.setTextFill(Color.LIGHTGRAY);
        statsLabel.setFont(Font.font("Monospaced", 12));
        statsLabel.setWrapText(true);

        // Dodanie wszystkich elementów do panelu w odpowiedniej kolejności
        controls.getChildren().addAll(
                title,
                new Separator(),

                header1,
                lk1, k1Slider,
                lw1, w1Slider,

                new Separator(),

                header2,
                lk2, k2Slider,
                lw2, w2Slider,

                new Separator(),
                headerView,
                showComponentsCB, showSumCB, showEnvelopeCB, showParticlesCB,

                new Separator(),
                pauseBtn,

                new Separator(),
                statsLabel
        );

        root.setRight(controls);

        // 3. Pętla Animacji (60 FPS)
        new AnimationTimer() {
            long lastTime = 0;
            @Override
            public void handle(long now) {
                if (lastTime == 0) lastTime = now;
                double dt = (now - lastTime) / 1e9;
                lastTime = now;

                if (!isPaused) {
                    time += dt;
                }
                render();       // Rysowanie
                updateStats();  // Aktualizacja liczb
            }
        }.start();

        Scene scene = new Scene(root, WIDTH + 320, HEIGHT);
        primaryStage.setTitle("Wizualizacja: Prędkość Grupowa vs Fazowa");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    // --- GŁÓWNA METODA RYSUJĄCA ---
    private void render() {
        GraphicsContext g = canvas.getGraphicsContext2D();

        // 1. Czyść ekran (Ciemne tło)
        g.setFill(Color.web("#222"));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        double centerY = HEIGHT / 2.0;

        // 2. Rysuj Oś X
        g.setStroke(Color.GRAY);
        g.setLineWidth(1);
        g.strokeLine(0, centerY, WIDTH, centerY);

        // Obliczenia różnicowe
        double dk = k2 - k1;
        double dw = w2 - w1;
        double scaleX = 40.0;

        // Znajdź punkty do śledzenia (markerów)
        Double trackPhaseX = findVisiblePeak(k1, w1, scaleX);
        Double trackGroupX = findVisiblePeak(dk/2.0, dw/2.0, scaleX);

        // --- WARSTWA 1: Składowe (Jasne kolory) ---
        if (showComponentsCB.isSelected()) {
            // Fala 1: Jasny błękit
            drawWave(g, k1, w1, Color.color(0.2, 0.8, 1.0, 0.7), 1.5, centerY, scaleX);
            // Fala 2: Jasna czerwień/pomarańcz
            drawWave(g, k2, w2, Color.color(1.0, 0.4, 0.4, 0.7), 1.5, centerY, scaleX);

            // Marker fazowy (Niebieski)
            if (showParticlesCB.isSelected() && trackPhaseX != null) {
                double px = trackPhaseX * scaleX;
                double py = centerY - amplitude * Math.sin(k1 * trackPhaseX - w1 * time);
                drawMarker(g, px, py, Color.CYAN, "V_faz");
            }
        }

        // --- WARSTWA 2: Koperta (Obwiednia) ---
        if (showEnvelopeCB.isSelected()) {
            g.setStroke(Color.YELLOW);
            g.setLineWidth(1.5);
            g.setLineDashes(5);

            g.beginPath();
            for (int i = 0; i < WIDTH; i++) {
                double x = i / scaleX;
                double envY = 2 * amplitude * Math.abs(Math.cos((dk * x - dw * time) / 2.0));
                g.lineTo(i, centerY - envY);
            }
            g.stroke();
            g.setLineDashes(null);

            // Marker grupowy (Żółty)
            if (showParticlesCB.isSelected() && trackGroupX != null) {
                double gx = trackGroupX * scaleX;
                double gy = centerY - 2 * amplitude;
                drawMarker(g, gx, gy, Color.YELLOW, "V_grup");

                // Pionowa linia pomocnicza
                g.setStroke(Color.color(1.0, 1.0, 0.0, 0.5));
                g.setLineWidth(1.0);
                g.strokeLine(gx, centerY - 2*amplitude, gx, centerY + 2*amplitude);
            }
        }

        // --- WARSTWA 3: Superpozycja (Suma) ---
        if (showSumCB.isSelected()) {
            g.setStroke(Color.LIME);
            g.setLineWidth(2.5);
            g.beginPath();
            for (int i = 0; i < WIDTH; i++) {
                double x = i / scaleX;
                double y1 = amplitude * Math.sin(k1 * x - w1 * time);
                double y2 = amplitude * Math.sin(k2 * x - w2 * time);
                g.lineTo(i, centerY - (y1 + y2));
            }
            g.stroke();

            // Marker fazowy na sumie (mała zielona kropka)
            if (showParticlesCB.isSelected() && trackPhaseX != null) {
                double px = trackPhaseX * scaleX;
                double ySumAtP = amplitude * Math.sin(k1 * trackPhaseX - w1 * time) +
                        amplitude * Math.sin(k2 * trackPhaseX - w2 * time);
                g.setFill(Color.LIME);
                g.fillOval(px - 3, (centerY - ySumAtP) - 3, 6, 6);
            }
        }
    }

    private void drawWave(GraphicsContext g, double k, double w, Color color, double width, double cy, double scale) {
        g.setStroke(color);
        g.setLineWidth(width);
        g.beginPath();
        for (int i = 0; i < WIDTH; i++) {
            double x = i / scale;
            double y = amplitude * Math.sin(k * x - w * time);
            g.lineTo(i, cy - y);
        }
        g.stroke();
    }

    private void drawMarker(GraphicsContext g, double x, double y, Color c, String label) {
        if (x < -20 || x > WIDTH + 20) return;
        g.setFill(c);
        g.fillOval(x - 6, y - 6, 12, 12);
        if (!label.isEmpty()) {
            g.setFill(Color.WHITE);
            g.setFont(Font.font("Arial", FontWeight.BOLD, 12));
            g.fillText(label, x + 10, y - 10);
        }
    }

    // Znajduje najbliższy środka ekranu "szczyt" fali dla stabilnej wizualizacji
    private Double findVisiblePeak(double k, double w, double scale) {
        if (Math.abs(k) < 1e-6) return null;
        double centerPhys = (WIDTH / 2.0) / scale;
        double approxN = (k * centerPhys - w * time - Math.PI/2.0) / (2 * Math.PI);
        int n = (int) Math.round(approxN);
        return (2 * Math.PI * n + Math.PI/2.0 + w * time) / k;
    }

    private void updateStats() {
        double vp1 = (k1 == 0) ? 0 : w1 / k1;
        double vp2 = (k2 == 0) ? 0 : w2 / k2;
        double dk = k2 - k1;
        double dw = w2 - w1;
        double vg = (Math.abs(dk) < 1e-5) ? 0 : dw / dk;

        String txt = String.format(
                "V_fazowa 1: %.2f\n" +
                        "V_fazowa 2: %.2f\n" +
                        "Delta k: %.2f\n" +
                        "Delta w: %.2f\n" +
                        "-----------------\n" +
                        "V_GRUPOWA: %.2f\n",
                vp1, vp2, dk, dw, vg
        );
        statsLabel.setText(txt);
    }

    // Helper: Tworzy suwak bez dymków
    private Slider createSlider(double min, double max, double val) {
        Slider s = new Slider(min, max, val);
        s.setShowTickMarks(true);
        s.setShowTickLabels(false);
        return s;
    }

    // Helper: Tworzy opis nad suwakiem
    private Label createParamLabel(String text) {
        Label l = new Label(text);
        l.setTextFill(Color.web("#DDDDDD")); // Jasnoszary
        l.setFont(Font.font("Arial", 11));
        return l;
    }

    // Helper: Tworzy CheckBox
    private CheckBox createStyledCheckBox(String text, boolean selected) {
        CheckBox cb = new CheckBox(text);
        cb.setSelected(selected);
        cb.setTextFill(Color.WHITE);
        cb.setStyle("-fx-font-size: 13px;");
        return cb;
    }

    public static void main(String[] args) {
        launch(args);
    }
}