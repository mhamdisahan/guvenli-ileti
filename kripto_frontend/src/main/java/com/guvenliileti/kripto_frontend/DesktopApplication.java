package com.guvenliileti.kripto_frontend;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class DesktopApplication extends Application {
    @Override
    public void start(Stage stage) {
        stage.setTitle("Güvenli İleti");
        MainController controller = new MainController(stage);
        controller.setVersionCheckPending(true);
        Scene scene = new Scene(controller.root(), 1180, 780);
        scene.getStylesheets().add(DesktopApplication.class.getResource("app.css").toExternalForm());
        stage.setMinWidth(980);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();

        BackendClient api = new BackendClient();
        CompletableFuture.supplyAsync(() -> {
            try {
                return api.getLatestVersion();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).whenComplete((latestVersion, error) -> Platform.runLater(() -> {
            if (error != null) {
                showVersionCheckError(stage);
            } else if (BackendClient.VERSIYON < latestVersion) {
                if (!showUpdateRequired(stage)) {
                    Platform.exit();
                    return;
                }
                Path destination = chooseDownloadDestination(stage);
                if (destination == null) {
                    Platform.exit();
                    return;
                }
                downloadUpdate(stage, api, destination);
            } else {
                controller.setVersionCheckPending(false);
            }
        }));
    }

    private boolean showUpdateRequired(Stage stage) {
        ButtonType download = new ButtonType("İndir");
        ButtonType cancel = new ButtonType("Vazgeç", ButtonType.CANCEL.getButtonData());
        Alert alert = new Alert(Alert.AlertType.WARNING,
                "Uygulamanın güncel versiyonunu indirmeniz gerekmektedir.", download, cancel);
        alert.initOwner(stage);
        alert.setTitle("Güncelleme gerekli");
        alert.setHeaderText(null);
        Optional<ButtonType> result = alert.showAndWait();
        return result.isPresent() && result.get() == download;
    }

    private Path chooseDownloadDestination(Stage stage) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Güncel uygulama dosyasını kaydet");
        chooser.setInitialFileName("GuvenliIleti.zip");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("ZIP arşivi (*.zip)", "*.zip"));
        File destination = chooser.showSaveDialog(stage);
        return destination == null ? null : destination.toPath();
    }

    private void downloadUpdate(Stage owner, BackendClient api, Path destination) {
        Stage progressStage = new Stage();
        progressStage.initOwner(owner);
        progressStage.initModality(Modality.WINDOW_MODAL);
        progressStage.setTitle("Güncelleme indiriliyor");
        progressStage.setResizable(false);
        progressStage.setOnCloseRequest(event -> event.consume());

        ProgressIndicator progress = new ProgressIndicator();
        Label message = new Label("Güncelleme dosyası indiriliyor. Lütfen bekleyin...");
        VBox content = new VBox(16, progress, message);
        content.setAlignment(Pos.CENTER);
        content.setPrefSize(390, 170);
        progressStage.setScene(new Scene(content));
        progressStage.show();

        CompletableFuture.runAsync(() -> {
            try {
                api.downloadUpdate(destination);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).whenComplete((ignored, error) -> Platform.runLater(() -> {
            progressStage.close();
            if (error != null) {
                Alert alert = new Alert(Alert.AlertType.ERROR,
                        "Güncelleme indirilemedi. Sunucu bağlantısını ve indirme dosyalarını kontrol edin.",
                        ButtonType.OK);
                alert.initOwner(owner);
                alert.setTitle("İndirme başarısız");
                alert.setHeaderText(null);
                alert.showAndWait();
                Platform.exit();
                return;
            }

            Alert alert = new Alert(Alert.AlertType.INFORMATION,
                    "İndirme tamamlandı. Dosya kaydedildi:\n" + destination.toAbsolutePath(), ButtonType.OK);
            alert.initOwner(owner);
            alert.setTitle("İndirme tamamlandı");
            alert.setHeaderText(null);
            alert.showAndWait();
            Platform.exit();
        }));
    }

    private void showVersionCheckError(Stage stage) {
        Alert alert = new Alert(Alert.AlertType.ERROR,
                "Uygulama versiyonu kontrol edilemedi. Sunucu bağlantısını kontrol edip tekrar başlatın.",
                ButtonType.OK);
        alert.initOwner(stage);
        alert.setTitle("Versiyon kontrolü başarısız");
        alert.setHeaderText(null);
        alert.showAndWait();
        Platform.exit();
    }
}
