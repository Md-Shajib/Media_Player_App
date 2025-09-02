package com.kensoftph.javafxmedia;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.*;
import javafx.scene.layout.VBox;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.util.Duration;
import javafx.stage.FileChooser;

import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;

public class MediaPlayerController implements Initializable {

    @FXML
    private Button btnPlay;
    @FXML
    private Label lblDuration;
    @FXML
    private MediaView mediaView;
    @FXML
    private Slider slider;
    @FXML
    private Slider volumeSlider;
    @FXML
    private Label volumeLabel;
    @FXML
    private ListView<VideoItem> videoListView;

    private Media media;
    private MediaPlayer mediaPlayer;
    private boolean isPlayed = false;
    private double volume = 0.5;

    private ObservableList<VideoItem> videoItems = FXCollections.observableArrayList();

    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        volumeSlider.setMin(0.0);
        volumeSlider.setMax(1.0);
        volumeSlider.setValue(volume);
        volumeSlider.valueProperty().addListener((obs, oldVal, newVal) -> {
            volume = newVal.doubleValue();
            updateVolumeLabel();
            if (mediaPlayer != null) mediaPlayer.setVolume(volume);
        });
        updateVolumeLabel();

        // Drag and drop support
        mediaView.setOnDragOver(event -> {
            if (event.getGestureSource() != mediaView && event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });

        mediaView.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            if (db.hasFiles()) {
                File file = db.getFiles().get(0);
                playMedia(file);
                loadFolderVideos(file.getParentFile());
                success = true;
            }
            event.setDropCompleted(success);
            event.consume();
        });

        // Setup ListView
        videoListView.setItems(videoItems);
        videoListView.setCellFactory(listView -> new ListCell<VideoItem>() {
            @Override
            protected void updateItem(VideoItem item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label name = new Label(item.getName());
                    name.setStyle("-fx-font-size: 9px; -fx-font-weight: bold;");
                    Label icon = new Label("🎬");
                    icon.setStyle("-fx-font-size: 24px;");

                    VBox vbox = new VBox(icon, name);
                    vbox.setSpacing(5);
                    vbox.setPadding(new Insets(5));
                    vbox.setStyle("-fx-border-color: #ccc; -fx-border-radius: 5; -fx-background-radius: 5;");
                    vbox.setOnMouseClicked(e -> playMedia(item.getFile()));

                    setGraphic(vbox);
                }
            }
        });
    }

    private void updateVolumeLabel() {
        volumeLabel.setText((int)(volume * 100) + "%");
    }

    private String formatTime(Duration current, Duration total) {
        int intCurrent = (int) Math.floor(current.toSeconds());
        int currentMinutes = intCurrent / 60;
        int currentSeconds = intCurrent % 60;

        int intTotal = (int) Math.floor(total.toSeconds());
        int totalMinutes = intTotal / 60;
        int totalSeconds = intTotal % 60;

        return String.format("%02d:%02d / %02d:%02d", currentMinutes, currentSeconds, totalMinutes, totalSeconds);
    }

    @FXML
    void increaseVolume(ActionEvent event) {
        volume = Math.min(1.0, volume + 0.1);
        volumeSlider.setValue(volume);
    }

    @FXML
    void decreaseVolume(ActionEvent event) {
        volume = Math.max(0.0, volume - 0.1);
        volumeSlider.setValue(volume);
    }

    @FXML
    void btnPlay(MouseEvent event) {
        if (mediaPlayer != null) {
            if (!isPlayed) {
                btnPlay.setText("Pause");
                mediaPlayer.play();
                isPlayed = true;
            } else {
                btnPlay.setText("Play");
                mediaPlayer.pause();
                isPlayed = false;
            }
        }
    }

    @FXML
    void btnStop(MouseEvent event) {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            btnPlay.setText("Play");
            isPlayed = false;
        }
    }

    @FXML
    void selectMedia(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Select Media");
        File selectedFile = fileChooser.showOpenDialog(null);
        if (selectedFile != null) {
            playMedia(selectedFile);
            loadFolderVideos(selectedFile.getParentFile());
        }
    }

    private void playMedia(File file) {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
        }

        media = new Media(file.toURI().toString());
        mediaPlayer = new MediaPlayer(media);
        mediaView.setMediaPlayer(mediaPlayer);
        mediaPlayer.setVolume(volume);
        isPlayed = false;
        btnPlay.setText("Play");

        mediaPlayer.currentTimeProperty().addListener((obs, oldTime, newTime) -> {
            slider.setValue(newTime.toSeconds());
            lblDuration.setText(formatTime(newTime, media.getDuration()));
        });

        mediaPlayer.setOnReady(() -> {
            Duration total = media.getDuration();
            slider.setMax(total.toSeconds());
            lblDuration.setText(formatTime(Duration.ZERO, total));
        });

        Scene scene = mediaView.getScene();
        if (scene != null) {
            mediaView.fitWidthProperty().bind(scene.widthProperty());
            mediaView.fitHeightProperty().bind(scene.heightProperty().subtract(150)); // adjust height
        }
    }

    private void loadFolderVideos(File folder) {
        File[] files = folder.listFiles((dir, name) -> {
            String lower = name.toLowerCase();
            return lower.endsWith(".mp4") || lower.endsWith(".avi") || lower.endsWith(".mkv") || lower.endsWith(".mov");
        });

        if (files != null) {
            videoItems.clear();
            for (File file : files) {
                videoItems.add(new VideoItem(file.getName(), file));
            }
        }
    }

    @FXML
    void sliderPressed(MouseEvent event) {
        if (mediaPlayer != null) {
            mediaPlayer.seek(Duration.seconds(slider.getValue()));
        }
    }

    // Helper class
    private static class VideoItem {
        private final String name;
        private final File file;

        public VideoItem(String name, File file) {
            this.name = name;
            this.file = file;
        }

        public String getName() {
            return name;
        }

        public File getFile() {
            return file;
        }

        @Override
        public String toString() {
            return name;
        }
    }
}
