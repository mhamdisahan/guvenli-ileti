package com.guvenliileti.kripto.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.guvenliileti.kripto.repository.jpa.kripto.VersiyonRepository;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class VersiyonService {
    private final VersiyonRepository versiyonRepository;
    private final Path downloadDirectory;

    public VersiyonService(VersiyonRepository versiyonRepository,
                           @Value("${kripto.update.download-directory:/app/downloads}") String downloadDirectory) {
        this.versiyonRepository = versiyonRepository;
        this.downloadDirectory = Path.of(downloadDirectory).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public long getGuncelVersiyon() {
        return versiyonRepository.findLatestVersion()
                .orElseThrow(() -> new IllegalStateException("Versiyon tablosunda kayıt bulunamadı."));
    }

    public void validateUpdateFilesAvailable() throws IOException {
        Path updateDirectory = getUpdateDirectory();
        if (!Files.isDirectory(updateDirectory, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Güncel uygulama dosyaları sunucuda bulunamadı.");
        }
        Files.walkFileTree(updateDirectory, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                if (attributes.isSymbolicLink()) {
                    throw new IOException("Uygulama klasöründeki sembolik bağlantı desteklenmiyor.");
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    public Path createUpdateArchive() throws IOException {
        validateUpdateFilesAvailable();
        Path updateDirectory = getUpdateDirectory();
        Path archive = Files.createTempFile("guvenli-ileti-update-", ".zip");
        try {
            String archiveRoot = updateDirectory.getFileName().toString();
            try (OutputStream output = Files.newOutputStream(archive);
                 ZipOutputStream zip = new ZipOutputStream(output)) {
                Files.walkFileTree(updateDirectory, new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) throws IOException {
                        zip.putNextEntry(new ZipEntry(archivePath(updateDirectory, directory, archiveRoot) + "/"));
                        zip.closeEntry();
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                        if (attributes.isSymbolicLink()) {
                            throw new IOException("Uygulama klasöründeki sembolik bağlantı desteklenmiyor.");
                        }
                        if (!attributes.isRegularFile()) {
                            return FileVisitResult.CONTINUE;
                        }
                        zip.putNextEntry(new ZipEntry(archivePath(updateDirectory, file, archiveRoot)));
                        Files.copy(file, zip);
                        zip.closeEntry();
                        return FileVisitResult.CONTINUE;
                    }
                });
                zip.finish();
            }

            try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(archive.toFile())) {
                if (zip.getEntry("GuvenliIleti/") == null) {
                    throw new IOException("Oluşturulan güncelleme ZIP dosyası geçersiz.");
                }
            }
            return archive;
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(archive);
            throw e;
        }
    }

    public void streamUpdateArchive(Path archive, OutputStream output) throws IOException {
        try (java.io.InputStream input = Files.newInputStream(archive)) {
            input.transferTo(output);
            output.flush();
        } finally {
            Files.deleteIfExists(archive);
        }
    }
    private Path getUpdateDirectory() {
        return downloadDirectory.resolve("GuvenliIleti").normalize();
    }

    private String archivePath(Path root, Path path, String archiveRoot) {
        Path relativePath = root.relativize(path);
        return relativePath.toString().isEmpty()
                ? archiveRoot
                : archiveRoot + "/" + relativePath.toString().replace('\\', '/');
    }
}
