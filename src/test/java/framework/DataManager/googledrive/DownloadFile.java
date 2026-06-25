package framework.DataManager.googledrive;

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.googleapis.json.GoogleJsonResponseException;
import com.google.api.client.http.HttpRequestFactory;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static framework.DataManager.googledrive.GoogleCredential.APPLICATION_NAME;
import static framework.DataManager.googledrive.GoogleCredential.JSON_FACTORY;

public class DownloadFile {

    public static final String ENV_GOOGLE_DRIVE_TEST_DATA_FILES = "GOOGLE_DRIVE_TEST_DATA_FILES";

    private static final Logger log = LoggerFactory.getLogger(DownloadFile.class);
    private static final int MAX_RETRIES = 3;

    public static void downloadTestFilesFromGoogleDrive() throws IOException, GeneralSecurityException {
        java.io.File directory = new java.io.File("src/test/java/testData");
        if (directory.exists()) {
            return;
        }
        List<String> requiredNames = parseRequiredFileNamesFromEnv();
        Drive service = getDriveService();
        final List<File> driveFileList = getDriveFileList(service).getFiles();
        if (!requiredNames.isEmpty()) {
            for (String fileName : requiredNames) {
                downloadFileByNameWithRetries(service, driveFileList, fileName, "downloadTestFilesFromGoogleDrive");
            }
            return;
        }
        for (File file : driveFileList) {
            for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
                try {
                    downloadSingleFile(service, file);
                    log.info("downloadTestFilesFromGoogleDrive | SUCCESS {}/{} | file={}",
                            attempt, MAX_RETRIES,file.getName());
                    break;
                } catch (SocketTimeoutException e) {
                    if (attempt < MAX_RETRIES) {
                        log.info("downloadTestFilesFromGoogleDrive | RETRY {}/{} | {} | file={}",
                                attempt, MAX_RETRIES, e.getClass().getSimpleName(), file.getName());
                        sleepQuietly();
                    } else {
                        log.info("downloadTestFilesFromGoogleDrive | FAIL | file={}", file.getName());
                        throw e;
                    }
                }
            }
        }
    }

    public static void downloadSingleTestFileFromGoogleDrive(String fileName)
            throws IOException, GeneralSecurityException {
        java.io.File directory = new java.io.File("src/test/java/testData");
        if (directory.exists()) {
            return;
        }
        Drive service = getDriveService();
        final List<File> driveFileList = getDriveFileList(service).getFiles();
        downloadFileByNameWithRetries(service, driveFileList, fileName, "downloadSingleTestFileFromGoogleDrive");
    }

    private static List<String> parseRequiredFileNamesFromEnv() {
        String raw = System.getenv(ENV_GOOGLE_DRIVE_TEST_DATA_FILES);
        if (raw == null || raw.trim().isEmpty()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }

    private static void downloadFileByNameWithRetries(Drive service, List<File> driveFileList, String fileName,
            String callerLabel) throws IOException {
        File match = null;
        for (File file : driveFileList) {
            if (file.getName().equalsIgnoreCase(fileName.trim())) {
                match = file;
                break;
            }
        }
        if (match == null) {
            throw new IOException(callerLabel + " | no Drive file matched name=" + fileName);
        }
        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                downloadSingleFile(service, match);
                log.info("{} | SUCCESS {}/{} | file={}", callerLabel, attempt, MAX_RETRIES, match.getName());
                return;
            } catch (SocketTimeoutException e) {
                if (attempt < MAX_RETRIES) {
                    log.info("{} | RETRY {}/{} | {} | file={}",
                            callerLabel, attempt, MAX_RETRIES, e.getClass().getSimpleName(), match.getName());
                    sleepQuietly();
                } else {
                    log.info("{} | FAIL | file={}", callerLabel, match.getName());
                    throw e;
                }
            }
        }
    }

    private static void sleepQuietly() {
        try {
            Thread.sleep(2000);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }

    private static void downloadSingleFile(Drive service, File file) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            service.files().export(file.getId(),
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                    .executeMediaAndDownloadTo(outputStream);

            java.io.File fd = new java.io.File("src/test/java/testData/" + file.getName() + ".xlsx");
            fd.getParentFile().mkdirs();

            try (FileOutputStream fos = new FileOutputStream(fd)) {
                outputStream.writeTo(fos);
            }
        } catch (GoogleJsonResponseException e) {
            log.info("downloadSingleFile | FAIL | file={} | status={}", file.getName(), e.getStatusCode());
            throw e;
        }
    }

    private static Drive getDriveService() throws GeneralSecurityException, IOException {
        final NetHttpTransport HTTP_TRANSPORT = GoogleNetHttpTransport.newTrustedTransport();
        HttpRequestFactory requestFactory = HTTP_TRANSPORT.createRequestFactory(
                request -> {
                    request.setConnectTimeout(60000);
                    request.setReadTimeout(60000);
                }
        );

        Drive.Builder builder = new Drive.Builder(requestFactory.getTransport(), JSON_FACTORY,
                GoogleCredential.getCredentials(HTTP_TRANSPORT))
                .setApplicationName(APPLICATION_NAME);

        return builder.build();
    }

    public static FileList getDriveFileList(Drive service) throws IOException {
        return service.files().list()
                .setQ("parents='1ZVlmODqb2RdcXr1F7B_sSrXdvNivUZ-5'")
                .setSpaces("drive")
                .setPageSize(60)
                .setFields("nextPageToken, files(id, name)")
                .execute();
    }
}
