package com.guvenliileti.kripto_frontend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.File;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.util.Matrix;

final class MainController {
    private static final float PDF_PREVIEW_DPI = 200f;
    private static final String SEVK_BIRIM_ENDPOINT = "/kripto/sevk/birimler/birim";
    private static final String SEVK_UNVAN_ENDPOINT = "/kripto/sevk/birimler/unvan";
    private static final String ADMIN_KULLANICI_ENDPOINT = "/kripto/admin/kullanici";
    private static final String ADMIN_BIRIM_ENDPOINT = "/kripto/admin/birimler";
    private final Stage stage;
    private final BackendClient api = new BackendClient();
    private final ExecutorService io = Executors.newFixedThreadPool(3, r -> {
        Thread t = new Thread(r, "guvenli-ileti-io"); t.setDaemon(true); return t;
    });
    private final BorderPane root = new BorderPane();
    private final Label status = new Label();
    private String username;
    private boolean administrator;
    private String currentView = "Şifreli Metin Gönder";
    private List<UnitOption> units = new ArrayList<>();
    private final Map<String, Button> menuButtons = new LinkedHashMap<>();

    MainController(Stage stage) { this.stage = stage; showLogin(); }
    BorderPane root() { return root; }
    void setVersionCheckPending(boolean pending) { root.setDisable(pending); }

    private void showLogin() {
        root.setTop(null); root.setLeft(null); root.setBottom(null);
        VBox card = authCard("Oturum aç");
        TextField user = field("Kullanıcı adı"); PasswordField password = new PasswordField(); password.setPromptText("Parola");
        Button login = primary("Giriş yap");
        Label message = authMessage();
        card.getChildren().addAll(caption("KULLANICI ADI"), user,
                caption("PAROLA"), password, login, message);
        login.setDefaultButton(true);
        login.setMaxWidth(Double.MAX_VALUE);
        showAuthCard(card);
        login.setOnAction(e -> {
            String u = user.getText().trim(), p = password.getText();
            if (u.isEmpty() || p.isEmpty()) { message.setText("Kullanıcı adı ve parola zorunludur."); return; }
            if (u.equals(u.toUpperCase(new Locale("tr","TR")))) { message.setText("Kullanıcı adı büyük harf girilemez."); return; }
            if (u.matches(".*[çğıİöşüÇĞÖŞÜ].*")) { message.setText("Kullanıcı adı türkçe karakter içeremez."); return; }
            ObjectNode body = api.object().put("userName", u).put("password", p)
                    .put("loginType", "USER");
            password.clear();
            login.setDisable(true); message.setText("SMS doğrulaması başlatılıyor…");
            call(() -> api.request("POST", "/kripto/login/get-user", body), response -> {
                login.setDisable(false);
                if (response.path("boolValue").asBoolean()) showOtp(u, messageOr(response, "SMS kodu telefonunuza gönderildi."));
                else message.setText(messageOr(response, "Kullanıcı doğrulanamadı."));
            }, error -> { login.setDisable(false); message.setText(errorText(error)); });
        });
    }

    private void showOtp(String user, String notice) {
        VBox card = authCard("Doğrulama kodu");
        Label desc = new Label(notice); desc.getStyleClass().add("muted"); desc.setWrapText(true);
        TextField code = field("6 haneli SMS kodu"); code.setTextFormatter(new TextFormatter<String>(c ->
                c.getControlNewText().matches("\\d{0,6}") ? c : null));
        Button verify = primary("Doğrula ve giriş yap"); Label message = authMessage();
        verify.setMaxWidth(Double.MAX_VALUE);
        verify.setDefaultButton(true);
        Button back = new Button("Giriş ekranına dön"); back.getStyleClass().add("link-button"); back.setOnAction(e -> showLogin());
        card.getChildren().addAll(desc, code, verify, message, back);
        showAuthCard(card);
        verify.setOnAction(e -> {
            if (!code.getText().matches("\\d{6}")) { message.setText("6 haneli SMS kodunu girin."); return; }
            ObjectNode body = api.object().put("userName", user).put("smsCode", code.getText());
            verify.setDisable(true); message.setText("Oturum açılıyor…");
            call(() -> api.request("POST", "/kripto/login/get-token", body), response -> {
                String token = response.path("responseMessage").asText("");
                if (!response.path("boolValue").asBoolean() || token.isBlank()) {
                    verify.setDisable(false);
                    message.setText(messageOr(response, "Kod doğrulanamadı."));
                    return;
                }
                finishLogin(token);
            }, error -> { verify.setDisable(false); message.setText(errorText(error)); });
        });
    }

    private VBox authCard(String title) {
        Label product = new Label("Güvenli İleti");
        product.getStyleClass().add("auth-product");
        Label heading = new Label(title);
        heading.getStyleClass().add("brand");
        VBox header = new VBox(6, product, heading);
        header.getStyleClass().add("auth-header");
        VBox card = new VBox(14, header);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(420);
        return card;
    }

    private void showAuthCard(VBox card) {
        VBox shell = new VBox(card);
        shell.setAlignment(Pos.CENTER);
        shell.getStyleClass().add("login-shell");
        root.setCenter(shell);
    }

    private Label authMessage() {
        Label message = new Label();
        message.getStyleClass().add("error");
        message.visibleProperty().bind(message.textProperty().isNotEmpty());
        message.managedProperty().bind(message.visibleProperty());
        return message;
    }

    private void finishLogin(String token) {
        call(() -> {
            JsonNode result = api.requestText("POST", "/kripto/login/validate-token", token);
            if (!result.path("boolValue").asBoolean()) {
                throw new IllegalStateException("Oturum doğrulanamadı.");
            }
            JsonNode identity = api.mapper().readTree(result.path("responseMessage").asText());
            if (identity == null || identity.path("username").asText("").isBlank()) {
                throw new IllegalStateException("Oturum sahibi alınamadı.");
            }
            return identity;
        }, identity -> {
            username = identity.path("username").asText();
            administrator = identity.path("admin").asBoolean(false);
            api.setToken(token);
            loadMainData();
        }, error -> {
            clearSession();
            alert(Alert.AlertType.ERROR, "Giriş yapılamadı", errorText(error));
        });
    }

    private void loadMainData() {
        ObjectNode query = api.object(); ObjectNode sender = query.putObject("gonderenKullanici"); sender.put("isim", username);
        CompletableFuture<JsonNode> inbox = CompletableFuture.supplyAsync(() -> {
            try { return api.request("POST", "/kripto/sifreleme/sifreli-veri-sorgula", query); }
            catch (Exception e) { throw new RuntimeException(e); }
        }, io);
        CompletableFuture<JsonNode> unitList = CompletableFuture.supplyAsync(() -> {
            try { return api.request("GET", SEVK_BIRIM_ENDPOINT, null); }
            catch (Exception e) { throw new RuntimeException(e); }
        }, io);
        unitList.whenComplete((unitResponse, unitError) -> Platform.runLater(() -> {
            if (unitError != null) {
                units = defaultUnits(); showWorkspace();
                alert(Alert.AlertType.WARNING, "Birim listesi alınamadı", errorText(rootCause(unitError)));
            } else {
                units = parseUnits(strings(unitResponse)); showWorkspace();
            }
            inbox.whenComplete((hasInbox, inboxError) -> Platform.runLater(() -> {
                if (inboxError != null) alert(Alert.AlertType.WARNING, "Gelen kayıt kontrolü yapılamadı", errorText(rootCause(inboxError)));
                else if (hasInbox.asBoolean()) alert(Alert.AlertType.INFORMATION, "Yeni kayıt", "Okunmamış mesaj ve/veya dosya bulunmaktadır.");
            }));
        }));
    }

    private void showWorkspace() {
        BorderPane layout = new BorderPane(); layout.getStyleClass().add("workspace");
        HBox top = new HBox(14); top.setAlignment(Pos.CENTER_LEFT); top.getStyleClass().add("topbar");
        Label brand = new Label("GÜVENLİ İLETİ"); brand.getStyleClass().add("brand-small");
        Label activeUser = new Label(username + "  ·  " + (administrator ? "Yönetici" : "Normal kullanıcı")); activeUser.getStyleClass().add("account-label"); HBox spacer = new HBox(); HBox.setHgrow(spacer, Priority.ALWAYS);
        Button logout = new Button("Oturumu kapat"); logout.getStyleClass().add("secondary");
        logout.setOnAction(e -> logout());
        top.getChildren().addAll(brand, spacer, activeUser, logout); layout.setTop(top);
        VBox nav = new VBox(7); nav.getStyleClass().add("sidebar"); nav.setPrefWidth(238);
        menuButtons.clear();
        Label navTitle = new Label("MENÜ"); navTitle.getStyleClass().add("nav-heading"); nav.getChildren().add(navTitle);
        for (String item : List.of("Şifreli Metin Gönder", "Şifreli Metin Oku", "Şifreli Dosya Gönder", "Şifreli Dosya Oku")) {
            Button b = navButton(item); menuButtons.put(item, b);
            b.setOnAction(e -> authenticatedNavigate(item)); nav.getChildren().add(b);
        }
        if (administrator) {
            Label adminTitle = new Label("YÖNETİM"); adminTitle.getStyleClass().add("nav-heading"); VBox.setMargin(adminTitle, new Insets(18,0,0,0)); nav.getChildren().add(adminTitle);
            Button b = navButton("Kullanıcı işlemleri"); menuButtons.put("Kullanıcı işlemleri", b); b.setOnAction(e -> authenticatedNavigate("Kullanıcı işlemleri")); nav.getChildren().add(b);
            Button reports = navButton("Raporlar"); menuButtons.put("Raporlar", reports); reports.setOnAction(e -> authenticatedNavigate("Raporlar")); nav.getChildren().add(reports);
        }
        VBox.setVgrow(new Region(), Priority.ALWAYS);
        layout.setLeft(nav); status.setText("Güvenli bağlantı hazır"); status.getStyleClass().add("status");
        HBox bottom = new HBox(status); bottom.getStyleClass().add("statusbar"); layout.setBottom(bottom);
        currentView = "Şifreli Metin Gönder";
        root.setCenter(layout); renderContent(layout, currentView);
    }

    private void authenticatedNavigate(String target) {
        call(() -> api.requestText("POST", "/kripto/login/validate-token", api.token()), response -> {
            if (!response.path("boolValue").asBoolean()) { alert(Alert.AlertType.WARNING, "Oturum sona erdi", "Oturum süresi doldu. Lütfen yeniden giriş yapın."); clearSession(); return; }
            currentView = target;
            BorderPane layout = (BorderPane) root.getCenter(); renderContent(layout, target);
        }, error -> {
            if (error instanceof BackendClient.BackendException && ((BackendClient.BackendException) error).status == 401) {
                alert(Alert.AlertType.WARNING, "Oturum sona erdi", "Oturum doğrulanamadı. Lütfen yeniden giriş yapın."); clearSession();
            } else alert(Alert.AlertType.ERROR, "Bağlantı hatası", errorText(error));
        });
    }

    private void renderContent(BorderPane layout, String target) {
        selectMenu(target);
        VBox page = new VBox(18); page.getStyleClass().add("page"); page.setFillWidth(true);
        Label title = new Label(target); title.getStyleClass().add("page-title");
        Label hint = new Label(pageHint(target)); hint.getStyleClass().add("muted"); hint.setWrapText(true);
        page.getChildren().addAll(title, hint);
        switch (target) {
            case "Şifreli Metin Gönder": page.getChildren().add(textEncryptForm()); break;
            case "Şifreli Metin Oku": page.getChildren().add(textDecryptForm()); break;
            case "Şifreli Dosya Gönder": page.getChildren().add(fileEncryptForm()); break;
            case "Şifreli Dosya Oku": page.getChildren().add(fileDecryptForm()); break;
            case "Kullanıcı işlemleri": page.getChildren().add(adminForm()); break;
            case "Raporlar": page.getChildren().add(reportsForm()); break;
            default: page.getChildren().add(textEncryptForm());
        }
        ScrollPane scroll = new ScrollPane(page); scroll.setFitToWidth(true); scroll.getStyleClass().add("page-scroll"); layout.setCenter(scroll);
    }

    private Node textEncryptForm() {
        TextField key1 = field("6–1024 karakter"); TextField key2 = field("6–1024 karakter");
        TextArea message = new TextArea(); message.setPromptText("Göndermek istediğiniz ileti"); message.setPrefRowCount(7); message.setWrapText(true);
        RecipientPicker picker = recipientPicker();
        Label result = new Label(); result.setWrapText(true); Button send = primary("Şifrele ve gönder");
        VBox card = card(caption("ANAHTAR 1"), key1, caption("ANAHTAR 2"), key2, caption("İLETİ"), message, caption("ALICILAR · EN FAZLA 5"), picker.node, send, result);
        send.setOnAction(e -> {
            status.setText("Metin şifreleme isteği hazırlanıyor…");
            if (!validKeys(key1.getText(), key2.getText(), result)) {
                alert(Alert.AlertType.WARNING, "Anahtarlar geçersiz", result.getText()); return;
            }
            List<Recipient> selectedRecipients = picker.selected();
            if (message.getText().isBlank()) { result.setText("Gönderilecek iletiyi yazın."); alert(Alert.AlertType.INFORMATION, "İleti gerekli", result.getText()); return; }
            if (selectedRecipients.isEmpty()) { result.setText("En az bir alıcı seçin; en fazla 5 kişi seçilebilir."); alert(Alert.AlertType.INFORMATION, "Alıcı gerekli", result.getText()); return; }
            char[] a = key1.getText().toCharArray(), b = key2.getText().toCharArray();
            byte[] clear = message.getText().getBytes(StandardCharsets.UTF_8);
            send.setDisable(true); result.setText("İleti yerel olarak şifreleniyor…"); status.setText("Metin şifreleniyor…");
            CompletableFuture.supplyAsync(() -> {
                try {
                    String envelope = CryptoEnvelope.encrypt(clear, a, b);
                    ObjectNode body = api.object().put("metin", envelope).put("anahtar1", new String(a)).put("anahtar2", new String(b));
                    body.putObject("gonderenKullanici").put("isim", username);
                    ArrayNode to = body.putArray("alacakKullanici"); selectedRecipients.forEach(recipient -> to.addObject().put("isim", Long.toString(recipient.id)));
                    Platform.runLater(() -> { result.setText("Backend'e metin gönderiliyor…"); status.setText("Backend'e metin gönderiliyor…"); });
                    return api.request("POST", "/kripto/sifreleme/metin-sifrele", body);
                } catch (Exception ex) { throw new RuntimeException(ex); }
                finally { Arrays.fill(a, '\0'); Arrays.fill(b, '\0'); Arrays.fill(clear, (byte) 0); }
            }, io).whenComplete((response, error) -> Platform.runLater(() -> {
                send.setDisable(false);
                if (error != null) { result.setText(errorText(error)); status.setText("Metin isteği başarısız."); }
                else {
                    boolean success = response.path("boolValue").asBoolean();
                    String backendMessage = messageOr(response, success ? "İşlem tamamlandı." : "İşlem başarısız.");
                    result.setText((success ? "Başarılı: " : "Başarısız: ") + backendMessage);
                    status.setText(success ? "Metin isteği başarılı." : "Metin isteği başarısız.");
                    if (success) { message.clear(); picker.clear(); }
                }
            }));
        });
        return card;
    }

    private Node textDecryptForm() {
        TextField key1 = field("6–1024 karakter"); TextField key2 = field("6–1024 karakter");
        ListView<RecordEntry> records = new ListView<>(); records.setPrefHeight(200);
        Label output = new Label(); output.setWrapText(true); output.setMinHeight(120); output.setMaxWidth(Double.MAX_VALUE); output.getStyleClass().add("decrypted-output");
        ScrollPane outputScroll = new ScrollPane(output); outputScroll.setFitToWidth(true); outputScroll.setPrefHeight(170); outputScroll.getStyleClass().add("output-scroll");
        HBox actions = new HBox(10); Button refresh = secondary("Kayıtları yenile"), decrypt = primary("Şifre çöz"), delete = danger("Şifreli metni sil"); delete.setDisable(true); actions.getChildren().addAll(refresh, decrypt, delete);
        VBox box = card(caption("ANAHTAR 1"), key1, caption("ANAHTAR 2"), key2, caption("GELEN METİNLER"), records, actions, caption("ÇÖZÜLEN İLETİ · KOPYALANAMAZ"), outputScroll);
        refresh.setOnAction(e -> loadRecords(1L, records));
        loadRecords(1L, records);
        decrypt.setOnAction(e -> {
            status.setText("Metin çözme isteği hazırlanıyor…");
            RecordEntry selected = records.getSelectionModel().getSelectedItem();
            if (selected == null) { alert(Alert.AlertType.INFORMATION, "Kayıt seçin", "Şifre çözmek için bir kayıt seçin."); return; }
            if (!validKeys(key1.getText(), key2.getText(), status)) { alert(Alert.AlertType.WARNING, "Anahtarlar geçersiz", status.getText()); return; }
            ObjectNode body = api.object().put("documentId", selected.id);
            decrypt.setDisable(true); output.setText("Kayıt açılıyor…"); status.setText("Backend'e metin çözme isteği gönderiliyor…");
            call(() -> api.request("POST", "/kripto/sifreleme/metin-sifre-coz", body), response -> {
                decrypt.setDisable(false);
                if (!response.path("boolValue").asBoolean()) {
                    String backendMessage = messageOr(response, "Kayıt açılamadı.");
                    output.setText(backendMessage); status.setText("Başarısız: " + backendMessage); delete.setDisable(true); return;
                }
                String data = response.path("responseMessage").asText("");
                try { output.setText(new String(CryptoEnvelope.decrypt(data, key1.getText().toCharArray(), key2.getText().toCharArray()), StandardCharsets.UTF_8)); }
                catch (Exception ex) { output.setText("İleti açılamadı: " + ex.getMessage()); status.setText("İleti açılamadı."); delete.setDisable(true); return; }
                delete.setDisable(false); delete.setUserData(selected); status.setText("Başarılı: İleti çözüldü.");
            }, error -> { decrypt.setDisable(false); output.setText(errorText(error)); status.setText("Metin çözme isteği başarısız."); });
        });
        delete.setOnAction(e -> {
            RecordEntry selected = (RecordEntry) delete.getUserData(); if (selected == null) return;
            ObjectNode body = api.object().put("documentId", selected.id);
            call(() -> api.request("POST", "/kripto/sifreleme/sifreli-metin-sil", body), response -> {
                if (response.asBoolean()) { output.setText(""); delete.setDisable(true); loadRecords(1L, records); status.setText("Başarılı: Kayıt silindi."); }
                else { status.setText("Başarısız: Kayıt silinemedi."); alert(Alert.AlertType.WARNING, "Silinemedi", "Backend kaydı silemedi."); }
            }, error -> alert(Alert.AlertType.ERROR, "Silinemedi", errorText(error)));
        });
        return box;
    }

    private Node fileEncryptForm() {
        TextField key1 = field("6–1024 karakter"); TextField key2 = field("6–1024 karakter");
        Label fileName = new Label("PDF dosyası seçilmedi"); final File[] selectedFile = {null}; Button choose = secondary("PDF dosyası seç");
        choose.setOnAction(e -> { FileChooser fc = new FileChooser(); fc.setTitle("PDF dosyası seç"); fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF dosyaları", "*.pdf")); File f = fc.showOpenDialog(stage); if (f != null) { selectedFile[0] = f; fileName.setText(f.getName()); } });
        CheckBox downloadable = new CheckBox("Alıcı dosyayı indirebilsin");
        RecipientPicker picker = recipientPicker(); Label result = new Label(); result.setWrapText(true); Button send = primary("Dosyayı şifrele ve gönder");
        VBox form = card(caption("ANAHTAR 1"), key1, caption("ANAHTAR 2"), key2, caption("DOSYA"), new HBox(12, choose, fileName), downloadable, caption("ALICILAR · EN FAZLA 5"), picker.node, send, result);
        send.setOnAction(e -> {
            status.setText("Dosya şifreleme isteği hazırlanıyor…");
            if (!validKeys(key1.getText(), key2.getText(), result)) { alert(Alert.AlertType.WARNING, "Anahtarlar geçersiz", result.getText()); return; }
            List<Recipient> selectedRecipients = picker.selected();
            if (selectedFile[0] == null || selectedRecipients.isEmpty()) {
                result.setText(selectedFile[0] == null ? "Önce bir PDF dosyası seçin." : "En az bir alıcı seçin; en fazla 5 kişi seçilebilir.");
                alert(Alert.AlertType.INFORMATION, "Dosya veya alıcı gerekli", result.getText()); return;
            }
            try {
                byte[] clear = Files.readAllBytes(selectedFile[0].toPath());
                if (clear.length > 20 * 1024 * 1024) { result.setText("PDF dosyası 20 MB sınırını aşıyor."); alert(Alert.AlertType.WARNING, "Dosya büyük", result.getText()); return; }
                if (clear.length < 5 || clear[0] != '%' || clear[1] != 'P' || clear[2] != 'D' || clear[3] != 'F' || clear[4] != '-') {
                    result.setText("Seçilen dosya geçerli bir PDF değil."); alert(Alert.AlertType.WARNING, "PDF geçersiz", result.getText()); return;
                }
                char[] a = key1.getText().toCharArray(), b = key2.getText().toCharArray();
                boolean isDownloadable = downloadable.isSelected();
                send.setDisable(true); result.setText("Dosya yerel olarak şifreleniyor…"); status.setText("PDF şifreleniyor…");
                CompletableFuture.supplyAsync(() -> {
                    try {
                        String envelope = CryptoEnvelope.encrypt(clear, a, b);
                        ObjectNode body = api.object().put("fileBase64", Base64.getEncoder().encodeToString(envelope.getBytes(StandardCharsets.UTF_8)))
                                .put("fileExtension", "pdf").put("dosyaIndirilebilir", isDownloadable ? 1 : 0)
                                .put("anahtar1", new String(a)).put("anahtar2", new String(b));
                        body.putObject("gonderenKullanici").put("isim", username);
                        ArrayNode to = body.putArray("alacakKullanici"); selectedRecipients.forEach(recipient -> to.addObject().put("isim", Long.toString(recipient.id)));
                        Platform.runLater(() -> { result.setText("Backend'e dosya gönderiliyor…"); status.setText("Backend'e dosya gönderiliyor…"); });
                        return api.request("POST", "/kripto/sifreleme/dosya-sifrele", body);
                    } catch (Exception ex) { throw new RuntimeException(ex); }
                    finally { Arrays.fill(a, '\0'); Arrays.fill(b, '\0'); Arrays.fill(clear, (byte) 0); }
                }, io).whenComplete((response, error) -> Platform.runLater(() -> {
                    send.setDisable(false);
                    if (error != null) { result.setText(errorText(error)); status.setText("Dosya isteği başarısız."); }
                    else {
                        boolean success = response.path("boolValue").asBoolean();
                        String backendMessage = messageOr(response, success ? "Dosya gönderildi." : "Dosya gönderilemedi.");
                        result.setText((success ? "Başarılı: " : "Başarısız: ") + backendMessage);
                        status.setText(success ? "Dosya isteği başarılı." : "Dosya isteği başarısız.");
                        if (success) { selectedFile[0] = null; fileName.setText("PDF dosyası seçilmedi"); picker.clear(); }
                    }
                }));
            } catch (Exception ex) { result.setText("Dosya okunamadı: " + ex.getMessage()); status.setText("PDF dosyası okunamadı."); }
        });
        return form;
    }

    private Node fileDecryptForm() {
        TextField key1 = field("6–1024 karakter"); TextField key2 = field("6–1024 karakter");
        ListView<RecordEntry> records = new ListView<>(); records.setPrefHeight(190);
        HBox actions = new HBox(10); Button refresh = secondary("Kayıtları yenile"), open = primary("Dosyayı oku"), delete = danger("Dosyayı sil");
        delete.setDisable(true); actions.getChildren().addAll(refresh, open, delete);
        VBox form = card(caption("ANAHTAR 1"), key1, caption("ANAHTAR 2"), key2, caption("GELEN DOSYALAR"), records, actions);
        final String[] envelope = {null}; final RecordEntry[] current = {null}; final byte[][] clearBytes = {null};
        refresh.setOnAction(e -> loadRecords(2L, records)); loadRecords(2L, records);
        open.setOnAction(e -> {
            status.setText("Dosya okuma isteği hazırlanıyor…");
            RecordEntry selected = records.getSelectionModel().getSelectedItem();
            if (selected == null) { alert(Alert.AlertType.INFORMATION, "Kayıt seçin", "Açmak için bir dosya seçin."); return; }
            if (!validKeys(key1.getText(), key2.getText(), status)) { alert(Alert.AlertType.WARNING, "Anahtarlar geçersiz", status.getText()); return; }
            ObjectNode body = api.object().put("documentId", selected.id);
            open.setDisable(true); status.setText("Backend'e dosya okuma isteği gönderiliyor…");
            call(() -> api.request("POST", "/kripto/sifreleme/dosya-sifre-coz", body), response -> {
                open.setDisable(false);
                if (!response.path("boolValue").asBoolean()) {
                    String backendMessage = messageOr(response, "Dosya açılamadı.");
                    status.setText("Başarısız: " + backendMessage);
                    alert(Alert.AlertType.ERROR, "Dosya açılamadı", backendMessage); return;
                }
                try {
                    String raw = response.path("responseMessage").asText("");
                    clearBytes[0] = CryptoEnvelope.decrypt(raw, key1.getText().toCharArray(), key2.getText().toCharArray());
                    envelope[0] = raw; current[0] = selected;
                    long canDownload = response.path("dosyaIndirilebilir").asLong(0);
                    showPdfPreview(clearBytes[0], username, selected, canDownload == 1);
                    delete.setDisable(false);
                } catch (Exception ex) { alert(Alert.AlertType.ERROR, "Dosya açılamadı", errorText(ex)); }
            }, error -> { open.setDisable(false); status.setText("Dosya okuma isteği başarısız."); alert(Alert.AlertType.ERROR, "Dosya açılamadı", errorText(error)); });
        });
        delete.setOnAction(e -> {
            if (current[0] == null) return;
            ObjectNode body = api.object().put("documentId", current[0].id);
            call(() -> api.request("POST", "/kripto/sifreleme/sifreli-dosya-sil", body), response -> {
                if (response.asBoolean()) { clearBytes[0] = null; current[0] = null; delete.setDisable(true); loadRecords(2L, records); status.setText("Başarılı: Dosya kaydı silindi."); }
                else { status.setText("Başarısız: Dosya kaydı silinemedi."); alert(Alert.AlertType.WARNING, "Silinemedi", "Backend dosya kaydını silemedi."); }
            }, error -> alert(Alert.AlertType.ERROR, "Silinemedi", errorText(error)));
        });
        return form;
    }

    private Node adminForm() {
        Tab unitTab = new Tab("Birim yönetimi", unitsTab());
        Tab recordEditor = new Tab("Kullanıcı kaydı CRUD", userCrudTab());
        unitTab.setClosable(false); recordEditor.setClosable(false);
        TabPane tabs = new TabPane(recordEditor, unitTab);
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        return tabs;
    }

    private Node unitsTab() {
        TableView<UnitOption> table = new TableView<>(); table.setPrefHeight(350);
        TableColumn<UnitOption, String> id = new TableColumn<>("ID");
        id.setCellValueFactory(v -> new javafx.beans.property.SimpleStringProperty(Integer.toString(v.getValue().id)));
        TableColumn<UnitOption, String> name = new TableColumn<>("Birim");
        name.setCellValueFactory(v -> new javafx.beans.property.SimpleStringProperty(v.getValue().name));
        table.getColumns().addAll(id, name); table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TextField unitId = field("Birim ID"); TextField unitName = field("Birim adı");
        HBox editor = new HBox(10, unitId, unitName); HBox.setHgrow(unitName, Priority.ALWAYS);
        Button refresh = secondary("Birimleri yenile"), add = primary("Birim ekle"), update = secondary("Seçili birimi güncelle"), remove = danger("Seçili birimi sil"), clear = secondary("Formu temizle");
        HBox actions = new HBox(10, refresh, add, update, remove, clear);
        Label result = new Label("Liste: GET /kripto/sevk/birimler/birim · Ekle: POST /kripto/admin/birimler · Güncelle: PUT /kripto/admin/birimler/{id}");
        result.setWrapText(true);
        VBox content = card(new Label("Birim listesi ID artan sıradadır. Yeni birim ekleme ve güncelleme istekleri yönetim servisine gönderilir."),
                table, caption("BİRİM BİLGİSİ"), editor, actions, result);
        table.setItems(FXCollections.observableArrayList(units));
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) { unitId.setText(Integer.toString(selected.id)); unitName.setText(selected.name); }
        });
        refresh.setOnAction(e -> loadUnitOptions(table, result));
        add.setOnAction(e -> requestAdminReason("Birim ekleme", reason -> saveUnit("POST", null, unitId, unitName, table, result, reason)));
        update.setOnAction(e -> {
            UnitOption selected = table.getSelectionModel().getSelectedItem();
            if (selected == null || selected.id == 0) { alert(Alert.AlertType.INFORMATION, "Birim seçin", "Güncellemek için 0 dışındaki bir birimi seçin."); return; }
            requestAdminReason("Birim güncelleme", reason -> saveUnit("PUT", selected.id, unitId, unitName, table, result, reason));
        });
        remove.setOnAction(e -> {
            UnitOption selected = table.getSelectionModel().getSelectedItem();
            if (selected == null) { alert(Alert.AlertType.INFORMATION, "Birim seçin", "Silmek için bir birim seçin."); return; }
            requestAdminReason("Birim silme", reason -> call(() -> api.request("DELETE", ADMIN_BIRIM_ENDPOINT + "/" + selected.id,
                    api.object().put("islemAciklamasi", reason)), response -> {
                boolean success = response.isBoolean() ? response.asBoolean() : response.path("boolValue").asBoolean(false);
                result.setText((success ? "Başarılı: " : "Başarısız: ") + messageOr(response, "Birim silme işlemi tamamlandı."));
                if (success) { unitId.clear(); unitName.clear(); loadUnitOptions(table, result); }
            }, error -> result.setText("Başarısız: " + errorText(error))));
        });
        clear.setOnAction(e -> { table.getSelectionModel().clearSelection(); unitId.clear(); unitName.clear(); });
        loadUnitOptions(table, result);
        return content;
    }

    private void loadUnitOptions(TableView<UnitOption> table, Label result) {
        result.setText("Birimler yükleniyor…");
        call(() -> api.request("GET", ADMIN_BIRIM_ENDPOINT, null), response -> {
            List<UnitOption> options = new ArrayList<>();
            JsonNode rows = response.isArray() ? response : response.path("data");
            if (rows.isArray()) rows.forEach(row -> options.add(new UnitOption(row.path("id").asInt(), row.path("birim").asText(""))));
            units = new ArrayList<>(options); table.setItems(FXCollections.observableArrayList(options));
            result.setText("Başarılı: " + options.size() + " birim yüklendi.");
        }, error -> result.setText("Başarısız: " + errorText(error)));
    }

    private void saveUnit(String method, Integer selectedId, TextField idField, TextField nameField,
                          TableView<UnitOption> table, Label result, String reason) {
        if (nameField.getText().isBlank()) { alert(Alert.AlertType.INFORMATION, "Birim adı gerekli", "Birim adını girin."); return; }
        final int id;
        try { id = selectedId == null ? Integer.parseInt(idField.getText().trim()) : selectedId; }
        catch (NumberFormatException ex) { alert(Alert.AlertType.WARNING, "Birim ID geçersiz", "Birim ID sayısal olmalıdır."); return; }
        if (id <= 0) { alert(Alert.AlertType.WARNING, "Birim ID geçersiz", "0 tüm birimleri ifade eder; yeni birim ID'si pozitif olmalıdır."); return; }
        ObjectNode body = api.object().put("id", id).put("birim", nameField.getText().trim()).put("islemAciklamasi", reason);
        String path = ADMIN_BIRIM_ENDPOINT + (selectedId == null ? "" : "/" + id);
        result.setText("Birim isteği gönderiliyor…");
        call(() -> api.request(method, path, body), response -> {
            boolean success = response.isBoolean() ? response.asBoolean() : response.path("boolValue").asBoolean(true);
            result.setText((success ? "Başarılı: " : "Başarısız: ")
                    + messageOr(response, success ? "Birim işlemi tamamlandı." : "Birim işlemi başarısız."));
            if (success) loadUnitOptions(table, result);
        }, error -> result.setText("Başarısız: " + errorText(error)));
    }

    private Node userCrudTab() {
        Label explanation = new Label("Sevk birimleri tablosundaki tüm kullanıcı/unvan kayıtlarını görüntüleyin ve düzenleyin.");
        explanation.setWrapText(true); explanation.getStyleClass().add("muted");
        TableView<AdminUser> table = new TableView<>(); table.setPrefHeight(260);
        TableColumn<AdminUser, String> isimCol = new TableColumn<>("İsim"); isimCol.setCellValueFactory(v -> v.getValue().isim);
        TableColumn<AdminUser, String> telefonCol = new TableColumn<>("Telefon"); telefonCol.setCellValueFactory(v -> v.getValue().telefon);
        TableColumn<AdminUser, String> unvanCol = new TableColumn<>("Unvan"); unvanCol.setCellValueFactory(v -> v.getValue().unvan);
        TableColumn<AdminUser, String> birimCol = new TableColumn<>("Birim"); birimCol.setCellValueFactory(v -> v.getValue().birim);
        TableColumn<AdminUser, String> idCol = new TableColumn<>("ID"); idCol.setCellValueFactory(v -> v.getValue().id);
        TableColumn<AdminUser, String> adCol = new TableColumn<>("Ad"); adCol.setCellValueFactory(v -> v.getValue().ad);
        TableColumn<AdminUser, String> soyadCol = new TableColumn<>("Soyad"); soyadCol.setCellValueFactory(v -> v.getValue().soyad);
        TableColumn<AdminUser, String> birimIdCol = new TableColumn<>("Birim ID"); birimIdCol.setCellValueFactory(v -> v.getValue().birimId);
        TableColumn<AdminUser, Boolean> adminCol = new TableColumn<>("Admin");
        adminCol.setCellValueFactory(v -> v.getValue().admin);
        adminCol.setCellFactory(javafx.scene.control.cell.CheckBoxTableCell.forTableColumn(adminCol));
        table.getColumns().addAll(isimCol, telefonCol, unvanCol, birimCol, idCol, adCol, soyadCol, birimIdCol, adminCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        TextField isim = field("isim · birincil anahtar");
        TextField telefon = field("telefon");
        TextField unvan = field("unvan");
        TextField birim = field("birim");
        TextField id = field("id");
        TextField ad = field("ad");
        TextField soyad = field("soyad");
        TextField birimId = field("birimId");
        CheckBox admin = new CheckBox("Admin yetkisi");
        GridPane editor = new GridPane(); editor.setHgap(12); editor.setVgap(10);
        addEditorField(editor, 0, "İsim / kullanıcı", isim); addEditorField(editor, 1, "Telefon", telefon);
        addEditorField(editor, 2, "Unvan", unvan); addEditorField(editor, 3, "Birim", birim);
        addEditorField(editor, 4, "Kayıt ID", id); addEditorField(editor, 5, "Ad", ad);
        addEditorField(editor, 6, "Soyad", soyad); addEditorField(editor, 7, "Birim ID", birimId);
        editor.add(new Label("Yetki"), 0, 4); editor.add(admin, 1, 4);
        HBox actions = new HBox(10); Button load = secondary("Tüm kayıtları yükle"), create = primary("Yeni kayıt ekle"), update = secondary("Seçili kaydı güncelle"), remove = danger("Seçili kaydı sil"), clear = secondary("Formu temizle");
        actions.getChildren().addAll(load, create, update, remove, clear);
        Label result = new Label("İşlem durumu burada gösterilir."); result.setWrapText(true);
        VBox form = card(explanation, table, caption("SEVK_BIRIMLERI KAYIT BİLGİLERİ"), editor, actions, result);
        table.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> {
            if (selected != null) {
                isim.setText(selected.isim.get()); telefon.setText(selected.telefon.get()); unvan.setText(selected.unvan.get());
                birim.setText(selected.birim.get()); id.setText(selected.id.get()); ad.setText(selected.ad.get());
                soyad.setText(selected.soyad.get()); birimId.setText(selected.birimId.get());
                admin.setSelected(selected.admin.get());
                isim.setEditable(false);
            }
        });
        load.setOnAction(e -> adminRequest("GET", "", null, table, result, null));
        create.setOnAction(e -> requestAdminReason("Kullanıcı ekleme", reason -> submitAdminRecord("POST", "", isim, telefon, unvan, birim, id, ad, soyad, birimId, admin, table, result, reason)));
        update.setOnAction(e -> {
            if (isim.getText().isBlank()) { alert(Alert.AlertType.INFORMATION, "Kayıt seçin", "Güncellemek için tablodan bir kayıt seçin."); return; }
            requestAdminReason("Kullanıcı güncelleme", reason -> submitAdminRecord("PUT", "/" + url(isim.getText()), isim, telefon, unvan, birim, id, ad, soyad, birimId, admin, table, result, reason));
        });
        remove.setOnAction(e -> {
            if (isim.getText().isBlank()) { alert(Alert.AlertType.INFORMATION, "Kayıt seçin", "Silmek için tablodan bir kayıt seçin."); return; }
            requestAdminReason("Kullanıcı silme", reason -> adminRequest("DELETE", "/" + url(isim.getText()), api.object(), table, result, reason));
        });
        clear.setOnAction(e -> { table.getSelectionModel().clearSelection(); isim.setEditable(true); for (TextField input : List.of(isim, telefon, unvan, birim, id, ad, soyad, birimId)) input.clear(); admin.setSelected(false); });
        adminRequest("GET", "", null, table, result, null);
        return form;
    }

    private Node reportsForm() {
        DatePicker from = new DatePicker(LocalDate.now().withDayOfMonth(1));
        DatePicker to = new DatePicker(LocalDate.now());
        Button load = primary("Raporu getir");
        Label total = new Label("Toplam işlem: —"), texts = new Label("Metin: —"), files = new Label("Dosya: —");
        Label topSender = new Label("En çok gönderen: —"), topRecipient = new Label("En çok alıcı olan: —"), result = new Label();
        result.setWrapText(true);
        HBox range = new HBox(12, new Label("Başlangıç"), from, new Label("Bitiş"), to, load);
        VBox summary = card(total, texts, files, topSender, topRecipient);
        VBox content = card(new Label("Seçilen tarih aralığındaki log_analiz kayıtlarının özeti."), range, summary, result);
        load.setOnAction(e -> {
            if (from.getValue() == null || to.getValue() == null || to.getValue().isBefore(from.getValue())) {
                result.setText("Başarısız: Geçerli bir tarih aralığı seçin."); return;
            }
            String path = "/kripto/admin/log-analiz?baslangic=" + from.getValue() + "&bitis=" + to.getValue();
            result.setText("Rapor yükleniyor…");
            call(() -> api.request("GET", path, null), response -> {
                total.setText("Toplam işlem: " + response.path("toplamIslem").asLong());
                texts.setText("Metin: " + response.path("metinSayisi").asLong());
                files.setText("Dosya: " + response.path("dosyaSayisi").asLong());
                topSender.setText("En çok gönderen: " + response.path("enCokGonderen").asText("—"));
                topRecipient.setText("En çok alıcı olan: " + response.path("enCokAlici").asText("—"));
                result.setText("Başarılı: Rapor " + from.getValue() + " – " + to.getValue() + " aralığı için hazırlandı.");
            }, error -> result.setText("Başarısız: " + errorText(error)));
        });
        load.fire();
        return content;
    }

    private void addEditorField(GridPane grid, int row, String label, TextField field) {
        int column = (row % 2) * 2;
        int gridRow = row / 2;
        grid.add(new Label(label), column, gridRow);
        grid.add(field, column + 1, gridRow);
        GridPane.setHgrow(field, Priority.ALWAYS);
    }

    private void requestAdminReason(String operation, Consumer<String> confirmed) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.initOwner(stage);
        dialog.setTitle("İşlem açıklaması");
        dialog.setHeaderText(operation + " işlemini açıklayın");
        dialog.setContentText("Açıklama:");
        dialog.showAndWait().ifPresent(value -> {
            String reason = value.trim();
            if (reason.isBlank()) {
                alert(Alert.AlertType.INFORMATION, "Açıklama gerekli", "İşleme devam etmek için açıklama girin.");
            } else if (reason.length() > 2000) {
                alert(Alert.AlertType.INFORMATION, "Açıklama çok uzun", "Açıklama en fazla 2000 karakter olabilir.");
            } else {
                confirmed.accept(reason);
            }
        });
    }

    private ObjectNode adminBody(TextField isim, TextField telefon, TextField unvan, TextField birim,
                                 TextField id, TextField ad, TextField soyad, TextField birimId, CheckBox admin) {
        if (isim.getText().isBlank() || id.getText().isBlank() || birimId.getText().isBlank()) {
            throw new IllegalArgumentException("İsim, ID ve birimId alanları zorunludur.");
        }
        ObjectNode body = api.object().put("isim", isim.getText().trim()).put("unvan", unvan.getText())
                .put("birim", birim.getText()).put("id", Long.parseLong(id.getText().trim()))
                .put("ad", ad.getText()).put("soyad", soyad.getText())
                .put("birimId", Integer.parseInt(birimId.getText().trim()))
                .put("admin", admin.isSelected() ? 1 : 0);
        if (telefon.getText().isBlank()) body.putNull("telefon");
        else body.put("telefon", Long.parseLong(telefon.getText().trim()));
        return body;
    }

    private void submitAdminRecord(String method, String suffix, TextField isim, TextField telefon,
                                   TextField unvan, TextField birim, TextField id, TextField ad, TextField soyad,
                                   TextField birimId, CheckBox admin, TableView<AdminUser> table, Label result, String reason) {
        try {
            adminRequest(method, suffix, adminBody(isim, telefon, unvan, birim, id, ad, soyad, birimId, admin), table, result, reason);
        } catch (NumberFormatException ex) {
            alert(Alert.AlertType.WARNING, "Sayı biçimi geçersiz", "Telefon ve ID alanlarına geçerli sayısal değerler girin.");
            result.setText("Başarısız: Sayı biçimi geçersiz.");
        } catch (IllegalArgumentException ex) {
            alert(Alert.AlertType.WARNING, "Eksik bilgi", ex.getMessage());
            result.setText("Başarısız: " + ex.getMessage());
        }
    }

    private void adminRequest(String method, String suffix, ObjectNode body, TableView<AdminUser> table, Label result, String reason) {
        if (body != null && reason != null) body.put("islemAciklamasi", reason);
        result.setText("İstek gönderiliyor…");
        call(() -> api.request(method, ADMIN_KULLANICI_ENDPOINT + suffix, body), response -> {
            boolean success = response.isBoolean() ? response.asBoolean() : response.path("boolValue").asBoolean(true);
            String backendMessage = messageOr(response, success ? "İşlem tamamlandı." : "İşlem başarısız.");
            result.setText((success ? "Başarılı: " : "Başarısız: ") + backendMessage);
            if ("GET".equals(method)) {
                JsonNode rowsNode = response.isArray() ? response : response.path("data");
                if (rowsNode.isArray()) {
                    List<AdminUser> rows = new ArrayList<>();
                    for (JsonNode row : rowsNode) rows.add(AdminUser.from(row));
                    table.setItems(FXCollections.observableArrayList(rows));
                    result.setText("Başarılı: " + rows.size() + " kayıt yüklendi.");
                }
            } else if (success) {
                refreshAdminRows(table);
            }
        }, error -> result.setText("Başarısız: " + errorText(error)));
    }

    private void refreshAdminRows(TableView<AdminUser> table) {
        call(() -> api.request("GET", ADMIN_KULLANICI_ENDPOINT, null), response -> {
            JsonNode rowsNode = response.isArray() ? response : response.path("data");
            if (rowsNode.isArray()) {
                List<AdminUser> rows = new ArrayList<>();
                for (JsonNode row : rowsNode) rows.add(AdminUser.from(row));
                table.setItems(FXCollections.observableArrayList(rows));
            }
        }, error -> status.setText("Kayıtlar yenilenemedi: " + errorText(error)));
    }

    private RecipientPicker recipientPicker() { return new RecipientPicker(); }
    private final class RecipientPicker {
        final VBox node = new VBox(8);
        final ComboBox<UnitOption> unit = new ComboBox<>();
        final ListView<Recipient> list = new ListView<>();
        private int requestVersion;
        RecipientPicker() {
            unit.setItems(FXCollections.observableArrayList(units)); unit.setPromptText("Birim seçin"); unit.setMaxWidth(Double.MAX_VALUE);
            unit.setOnAction(e -> loadUnitRecipients());
            list.setPrefHeight(155); list.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
            list.getSelectionModel().getSelectedItems().addListener((javafx.collections.ListChangeListener<Recipient>) change -> {
                while (change.next()) {
                    if (change.wasAdded() && list.getSelectionModel().getSelectedItems().size() > 5) {
                        for (Recipient added : change.getAddedSubList()) list.getSelectionModel().clearSelection(list.getItems().indexOf(added));
                        status.setText("En fazla 5 alıcı seçebilirsiniz.");
                    }
                }
            });
            list.setCellFactory(v -> new ListCell<Recipient>() { @Override protected void updateItem(Recipient r, boolean empty) { super.updateItem(r, empty); setText(empty || r == null ? null : r.display); } });
            node.getChildren().addAll(unit, list);
            UnitOption all = units.stream().filter(option -> option.id == 0).findFirst().orElse(new UnitOption(0, "Tüm Birimler"));
            unit.setValue(all);
            loadUnitRecipients();
        }
        void loadUnitRecipients() {
            UnitOption selected = unit.getValue();
            if (selected == null) return;
            int version = ++requestVersion;
            list.getSelectionModel().clearSelection();
            list.setItems(FXCollections.observableArrayList());
            list.setPlaceholder(new Label("Unvanlar yükleniyor…"));
            String path = SEVK_UNVAN_ENDPOINT + "?birim=" + selected.id;
            call(() -> api.request("GET", path, null), response -> {
                if (version != requestVersion) return;
                List<Recipient> filtered = parseRecipients(response);
                list.setItems(FXCollections.observableArrayList(filtered));
                if (filtered.isEmpty()) list.setPlaceholder(new Label("Bu birimde unvan bulunamadı."));
            }, error -> {
                if (version == requestVersion) list.setPlaceholder(new Label("Unvanlar alınamadı: " + errorText(error)));
            });
        }
        List<Recipient> selected() { return new ArrayList<>(list.getSelectionModel().getSelectedItems()); }
        void clear() { list.getSelectionModel().clearSelection(); }
    }

    private void loadRecords(long type, ListView<RecordEntry> list) {
        String path = "/kripto/sifreleme/okunmamis-kripto-list?kullaniciAd=" + url(username) + "&islemTipi=" + type;
        list.setCellFactory(view -> new ListCell<RecordEntry>() {
            @Override protected void updateItem(RecordEntry item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.toString());
            }
        });
        list.setPlaceholder(new Label("Kayıtlar yükleniyor…"));
        call(() -> api.request("GET", path, null), response -> {
            List<RecordEntry> rows = new ArrayList<>();
            for (String line : strings(response)) {
                int sep = line.indexOf('#'); if (sep <= 0) continue;
                String id = line.substring(0, sep).trim();
                rows.add(new RecordEntry(id, line.substring(sep + 1).trim()));
            }
            list.setItems(FXCollections.observableArrayList(rows));
            if (rows.isEmpty()) list.setPlaceholder(new Label("Gösterilecek kayıt bulunmuyor."));
        }, error -> list.setPlaceholder(new Label(errorText(error))));
    }

    private void showPdfPreview(byte[] pdf, String watermark, RecordEntry record, boolean canDownload) {
        status.setText("PDF önizlemesi hazırlanıyor…");
        CompletableFuture.supplyAsync(() -> {
            try {
                byte[] watermarkedPdf = applyWatermark(pdf, watermark);
                return new PdfPreview(Loader.loadPDF(watermarkedPdf), watermarkedPdf);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        }, io).whenComplete((document, error) -> Platform.runLater(() -> {
            if (error != null) { alert(Alert.AlertType.ERROR, "PDF açılamadı", errorText(rootCause(error))); return; }
            Stage preview = new Stage();
            preview.initOwner(stage);
            preview.initModality(Modality.NONE);
            preview.setTitle("PDF önizleme · " + watermark);

            VBox previewContent = new VBox(10);
            HBox toolbar = new HBox(10);
            toolbar.setAlignment(Pos.CENTER);
            Button download = primary("Dosyayı indir");
            download.setVisible(canDownload);
            download.setManaged(canDownload);
            download.setOnAction(e -> downloadWatermarkedPdf(preview, document, record));
            toolbar.getChildren().add(download);

            ListView<Integer> pageList = new ListView<>();
            List<Integer> pageNumbers = new ArrayList<>();
            for (int i = 0; i < document.pageCount(); i++) pageNumbers.add(i);
            pageList.setItems(FXCollections.observableArrayList(pageNumbers));
            pageList.setCellFactory(view -> new ListCell<Integer>() {
                @Override protected void updateItem(Integer page, boolean empty) {
                    super.updateItem(page, empty);
                    if (empty || page == null) { setGraphic(null); setText(null); return; }
                    setText(null); setGraphic(new Label("Sayfa " + (page + 1) + " yükleniyor…"));
                    CompletableFuture.supplyAsync(() -> {
                        try { return document.render(page); }
                        catch (Exception ex) { throw new RuntimeException(ex); }
                    }, io).whenComplete((image, renderError) -> Platform.runLater(() -> {
                        if (getItem() == null || getItem().intValue() != page) return;
                        if (renderError != null) { setGraphic(new Label("Bu PDF sayfası oluşturulamadı.")); return; }
                        ImageView imageView = new ImageView(image); imageView.setPreserveRatio(true); imageView.setFitWidth(790);
                        StackPane stampedPage = new StackPane(imageView); stampedPage.getStyleClass().add("pdf-page"); setGraphic(stampedPage);
                    }));
                }
            });
            pageList.setStyle("-fx-background-color: #e8edf3;");
            VBox.setVgrow(pageList, Priority.ALWAYS);
            previewContent.getChildren().addAll(toolbar, pageList);
            preview.setScene(new Scene(previewContent, 900, 760));
            preview.setOnHidden(e -> document.close());
            preview.show();
            status.setText("PDF önizlemesi hazır.");
        }));
    }

    private byte[] applyWatermark(byte[] pdf, String watermark) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            if (watermark != null && !watermark.isBlank()) {
                PDFont font = loadWatermarkFont(document);
                PDExtendedGraphicsState graphicsState = new PDExtendedGraphicsState();
                graphicsState.setNonStrokingAlphaConstant(100f / 255f);
                for (org.apache.pdfbox.pdmodel.PDPage page : document.getPages()) {
                    PDRectangle bounds = page.getCropBox();
                    float width = bounds.getWidth();
                    float height = bounds.getHeight();
                    int rotation = ((page.getRotation() % 360) + 360) % 360;
                    float renderedPageWidth = rotation == 90 || rotation == 270 ? height : width;
                    float renderedPageHeight = rotation == 90 || rotation == 270 ? width : height;
                    int renderedWidth = Math.max(1, Math.round(renderedPageWidth * PDF_PREVIEW_DPI / 72f));
                    int renderedHeight = Math.max(1, Math.round(renderedPageHeight * PDF_PREVIEW_DPI / 72f));
                    float pointPerPixel = 72f / PDF_PREVIEW_DPI;
                    float fontSize = 240f * pointPerPixel;
                    float textWidth = font.getStringWidth(watermark) / 1000f * fontSize;
                    int[][] renderedPositions = {
                            {renderedWidth / 2, renderedHeight / 2},
                            {renderedWidth - 200, 250},
                            {250, renderedHeight - 200}
                    };
                    try (PDPageContentStream content = new PDPageContentStream(document, page,
                            PDPageContentStream.AppendMode.APPEND, true, true)) {
                        content.saveGraphicsState();
                        content.setGraphicsStateParameters(graphicsState);
                        content.setNonStrokingColor(new java.awt.Color(161, 161, 161));
                        for (int[] renderedPosition : renderedPositions) {
                            float displayX = renderedPosition[0] * pointPerPixel;
                            float displayY = (renderedHeight - renderedPosition[1]) * pointPerPixel;
                            float x;
                            float y;
                            switch (rotation) {
                                case 90:
                                    x = bounds.getLowerLeftX() + width - displayY;
                                    y = bounds.getLowerLeftY() + displayX;
                                    break;
                                case 180:
                                    x = bounds.getLowerLeftX() + width - displayX;
                                    y = bounds.getLowerLeftY() + height - displayY;
                                    break;
                                case 270:
                                    x = bounds.getLowerLeftX() + displayY;
                                    y = bounds.getLowerLeftY() + height - displayX;
                                    break;
                                default:
                                    x = bounds.getLowerLeftX() + displayX;
                                    y = bounds.getLowerLeftY() + displayY;
                                    break;
                            }
                            double angle = Math.toRadians(-45);
                            content.beginText();
                            content.setFont(font, fontSize);
                            content.setTextMatrix(Matrix.getRotateInstance(angle,
                                    x - textWidth * (float) Math.cos(angle) / 2f,
                                    y - textWidth * (float) Math.sin(angle) / 2f));
                            content.showText(watermark);
                            content.endText();
                        }
                        content.restoreGraphicsState();
                    }
                }
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            document.save(output);
            return output.toByteArray();
        }
    }

    private PDFont loadWatermarkFont(PDDocument document) throws Exception {
        String windowsDirectory = System.getenv("WINDIR");
        if (windowsDirectory != null && !windowsDirectory.isBlank()) {
            java.nio.file.Path arialBold = java.nio.file.Path.of(windowsDirectory, "Fonts", "arialbd.ttf");
            if (Files.isRegularFile(arialBold)) {
                try (java.io.InputStream fontStream = Files.newInputStream(arialBold)) {
                    return PDType0Font.load(document, fontStream);
                }
            }
        }
        return new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
    }

    private void downloadWatermarkedPdf(Stage preview, PdfPreview document, RecordEntry record) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Watermark'lı PDF dosyasını kaydet");
        chooser.setInitialFileName(record.id + ".pdf");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF dosyası (*.pdf)", "*.pdf"));
        File destination = chooser.showSaveDialog(preview);
        if (destination == null) return;

        ObjectNode body = api.object().put("documentId", record.id);
        call(() -> api.request("POST", "/kripto/sifreleme/dosya-indir", body), response -> {
            if (!response.asBoolean()) {
                alert(Alert.AlertType.WARNING, "İndirilemedi", "Bu dosya için indirme izni yok.");
                return;
            }
            try {
                Files.write(destination.toPath(), document.pdfBytes());
                status.setText("Başarılı: Watermark'lı PDF indirildi.");
            } catch (Exception ex) {
                status.setText("Başarısız: Dosya kaydedilemedi.");
                alert(Alert.AlertType.ERROR, "Kaydedilemedi", ex.getMessage());
            }
        }, error -> {
            status.setText("Başarısız: Dosya indirilemedi.");
            alert(Alert.AlertType.ERROR, "İndirilemedi", errorText(error));
        });
    }
    private void logout() {
        if (api.token() == null) { clearSession(); return; }
        call(() -> api.request("POST", "/kripto/login/logout", null), response -> {
            boolean ok = response.path("boolValue").asBoolean(); clearSession();
            if (!ok) alert(Alert.AlertType.WARNING, "Oturum kapatıldı", "Yerel oturum temizlendi; sunucu oturumu doğrulanamadı.");
        }, error -> { clearSession(); alert(Alert.AlertType.WARNING, "Oturum kapatıldı", "Yerel oturum temizlendi. Sunucu oturumu kapatma isteği başarısız oldu."); });
    }
    private void clearSession() { api.setToken(null); username = null; administrator = false; units.clear(); status.setText(""); showLogin(); }

    private void call(CheckedSupplier<JsonNode> task, Consumer<JsonNode> success, Consumer<Throwable> failure) {
        CompletableFuture.supplyAsync(() -> { try { return task.get(); } catch (Exception e) { throw new RuntimeException(e); } }, io)
                .whenComplete((value, error) -> Platform.runLater(() -> {
                    if (error == null) { success.accept(value); return; }
                    Throwable cause = rootCause(error);
                    if (api.token() != null && cause instanceof BackendClient.BackendException
                            && ((BackendClient.BackendException) cause).status == 401) {
                        clearSession();
                        alert(Alert.AlertType.WARNING, "Oturum sona erdi", "Oturum süresi doldu. Lütfen yeniden giriş yapın.");
                    } else failure.accept(cause);
                }));
    }
    private Throwable rootCause(Throwable t) { while (t.getCause() != null) t = t.getCause(); return t; }
    private String errorText(Throwable e) {
        if (e instanceof BackendClient.BackendException) {
            BackendClient.BackendException backendError = (BackendClient.BackendException)e;
            try {
                JsonNode body = api.mapper().readTree(backendError.getMessage());
                for (String field : new String[]{"responseMessage", "message", "detail", "error"}) {
                    JsonNode message = body == null ? null : body.get(field);
                    if (message != null && message.isTextual() && !message.asText().isBlank()) return message.asText();
                }
            } catch (Exception ignored) { }
            int code = backendError.status;
            if (code == 401) return "Oturum geçersiz veya süresi dolmuş. Yeniden giriş yapın.";
            if (code == 413) return "Gönderilen içerik izin verilen boyutu aşıyor.";
            return "Sunucu isteği reddetti (HTTP " + code + ").";
        }
        return e.getMessage() == null ? "İşlem tamamlanamadı. Bağlantıyı kontrol edin." : e.getMessage();
    }
    private boolean validKeys(String a, String b, Label feedback) {
        if (a == null || b == null || a.length() < 6 || b.length() < 6 || a.length() > 1024 || b.length() > 1024) {
            feedback.setText("Her iki anahtar da 6–1024 karakter olmalıdır."); return false;
        } return true;
    }
    private List<UnitOption> defaultUnits() {
        return new ArrayList<>(List.of(new UnitOption(0, "Tüm Birimler")));
    }
    private List<UnitOption> parseUnits(List<String> values) {
        if (values == null || values.isEmpty()) return defaultUnits();
        List<UnitOption> result = new ArrayList<>();
        result.add(new UnitOption(0, "Tüm Birimler"));
        Set<Integer> seen = new HashSet<>(); seen.add(0);
        int orderedIndex = 0;
        for (String raw : values) {
            String value = raw == null ? "" : raw.trim();
            if (value.isEmpty()) continue;
            int id = -1; String label = value;
            String[] prefixed = value.split("\\s+", 2);
            if (prefixed.length == 2 && prefixed[0].matches("\\d+")) {
                id = Integer.parseInt(prefixed[0]); label = prefixed[1].trim();
                if (id > 0) orderedIndex = Math.max(orderedIndex, id);
            } else {
                if (value.toLowerCase(Locale.ROOT).contains("tüm birim")) continue;
                id = ++orderedIndex;
            }
            if (id == 0) continue;
            if (id < 0 || !seen.add(id)) continue;
            result.add(new UnitOption(id, label));
        }
        result.sort(Comparator.comparingInt(option -> option.id));
        return result;
    }
    private List<String> strings(JsonNode n) { List<String> result = new ArrayList<>(); if (n != null && n.isArray()) n.forEach(v -> result.add(v.asText())); return result; }
    private List<Recipient> parseRecipients(JsonNode n) {
        List<Recipient> result = new ArrayList<>();
        for (String value : strings(n)) {
            int split = value.indexOf('#'); if (split <= 0) continue;
            try { result.add(new Recipient(Long.parseLong(value.substring(0, split).trim()), value.substring(split + 1).trim())); }
            catch (NumberFormatException ignored) { }
        }
        return result;
    }
    private String messageOr(JsonNode n, String fallback) { String s = n.path("responseMessage").asText(""); return s.isBlank() ? fallback : s; }
    private String pageHint(String target) {
        switch (target) {
            case "Şifreli Metin Gönder": return "İletinizi anahtarlarla yerel olarak şifreleyin ve birimlerden alıcı seçin.";
            case "Şifreli Metin Oku": return "Gelen metin kayıtlarını seçin. Çözülen ileti bu ekranda seçilemez.";
            case "Şifreli Dosya Gönder": return "Yalnızca PDF dosyası gönderilebilir. Alıcı sayısı en fazla 5 kişidir.";
            case "Şifreli Dosya Oku": return "Gelen PDF kayıtlarını açın; indirme düğmesi yalnızca izin verilen kayıtlarda görünür.";
            default: return "Kullanıcı listeleme ve CRUD istekleri için backend servisi bekleniyor.";
        }
    }
    private void selectMenu(String target) {
        menuButtons.forEach((name, button) -> {
            button.getStyleClass().remove("nav-button-selected");
            if (name.equals(target)) button.getStyleClass().add("nav-button-selected");
        });
    }
    private Button navButton(String title) { Button b = new Button(title); b.setMaxWidth(Double.MAX_VALUE); b.setAlignment(Pos.CENTER_LEFT); b.getStyleClass().add("nav-button"); return b; }
    private TextField field(String prompt) { TextField f = new TextField(); f.setPromptText(prompt); return f; }
    private Label caption(String s) { Label l = new Label(s); l.getStyleClass().add("caption"); return l; }
    private Button primary(String text) { Button b = new Button(text); b.getStyleClass().add("primary"); return b; }
    private Button secondary(String text) { Button b = new Button(text); b.getStyleClass().add("secondary"); return b; }
    private Button danger(String text) { Button b = new Button(text); b.getStyleClass().add("danger"); return b; }
    private VBox card(Node... children) { VBox box = new VBox(12); box.getChildren().addAll(children); box.getStyleClass().add("form-card"); return box; }
    private String url(String s) { return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8); }
    private void alert(Alert.AlertType type, String title, String message) { Alert a = new Alert(type); a.initOwner(stage); a.setTitle(title); a.setHeaderText(null); a.setContentText(message); a.show(); }
    private interface CheckedSupplier<T> { T get() throws Exception; }
    private static final class Recipient { final long id; final String display; Recipient(long id, String display) { this.id = id; this.display = display; } }
    private static final class UnitOption {
        final int id; final String name;
        UnitOption(int id, String name) { this.id = id; this.name = name; }
        @Override public String toString() { return name; }
    }
    private static final class RecordEntry {
        final String id, details;
        RecordEntry(String id, String details) { this.id = id; this.details = details; }
        @Override public String toString() { return "UID: " + id + "  ·  " + details; }
    }
    private static final class AdminUser {
        final javafx.beans.property.SimpleStringProperty isim, telefon, unvan, birim, id, ad, soyad, birimId;
        final javafx.beans.property.SimpleBooleanProperty admin;
        AdminUser(String isim, String telefon, String unvan, String birim, String id, String ad, String soyad, String birimId, boolean admin) {
            this.isim = property(isim); this.telefon = property(telefon); this.unvan = property(unvan);
            this.birim = property(birim); this.id = property(id); this.ad = property(ad);
            this.soyad = property(soyad); this.birimId = property(birimId);
            this.admin = new javafx.beans.property.SimpleBooleanProperty(admin);
        }
        static AdminUser from(JsonNode row) {
            JsonNode unitId = row.has("birimId") ? row.path("birimId") : row.path("birimid");
            return new AdminUser(row.path("isim").asText(""), row.path("telefon").asText(""),
                    row.path("unvan").asText(""), row.path("birim").asText(""), row.path("id").asText(""),
                    row.path("ad").asText(""), row.path("soyad").asText(""), unitId.asText(""),
                    row.path("admin").asBoolean(row.path("isAdmin").asBoolean(false)));
        }
        private static javafx.beans.property.SimpleStringProperty property(String value) {
            return new javafx.beans.property.SimpleStringProperty(value == null ? "" : value);
        }
    }
    private static final class PdfPreview {
        private final PDDocument document;
        private final PDFRenderer renderer;
        private final byte[] watermarkedPdf;
        private final LinkedHashMap<Integer, Image> cache = new LinkedHashMap<>() {
            @Override protected boolean removeEldestEntry(Map.Entry<Integer, Image> eldest) { return size() > 8; }
        };

        PdfPreview(PDDocument document, byte[] watermarkedPdf) {
            this.document = document;
            this.renderer = new PDFRenderer(document);
            this.watermarkedPdf = watermarkedPdf;
        }

        int pageCount() { return document.getNumberOfPages(); }

        synchronized Image render(int page) throws Exception {
            Image cached = cache.get(page);
            if (cached != null) return cached;
            java.awt.image.BufferedImage rendered = renderer.renderImageWithDPI(page, PDF_PREVIEW_DPI, ImageType.RGB);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            javax.imageio.ImageIO.write(rendered, "png", bytes);
            rendered.flush();
            Image image = new Image(new ByteArrayInputStream(bytes.toByteArray()));
            cache.put(page, image);
            return image;
        }

        byte[] pdfBytes() { return watermarkedPdf.clone(); }

        synchronized void close() {
            try { document.close(); } catch (Exception ignored) { }
            cache.clear();
        }
    }
}
