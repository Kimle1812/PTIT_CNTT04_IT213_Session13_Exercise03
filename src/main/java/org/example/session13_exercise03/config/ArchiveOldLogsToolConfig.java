package org.example.session13_exercise03.config;

import org.example.session13_exercise03.dto.ArchiveRequest;
import org.example.session13_exercise03.dto.ArchiveResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.*;
import java.nio.file.*;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Configuration
public class ArchiveOldLogsToolConfig {

    private static final Logger log = LoggerFactory.getLogger(ArchiveOldLogsToolConfig.class);
    private static final String ARCHIVE_BASE_DIR = "C:/data/logistics/archives/";

    @Bean
    public Function<ArchiveRequest, ArchiveResponse> archiveOldLogsTool() {
        return request -> {
            ArchiveResponse response = new ArchiveResponse();
            
            try {
                if (request.getLogDirectoryPath() == null || request.getLogDirectoryPath().trim().isEmpty()) {
                    response.setStatus("ERROR");
                    response.setMessage("Log directory path cannot be null or empty");
                    return response;
                }
                
                if (request.getArchiveZipName() == null || request.getArchiveZipName().trim().isEmpty()) {
                    response.setStatus("ERROR");
                    response.setMessage("Archive zip name cannot be null or empty");
                    return response;
                }

                Path logDir = Paths.get(request.getLogDirectoryPath());
                if (!Files.exists(logDir) || !Files.isDirectory(logDir)) {
                    response.setStatus("ERROR");
                    response.setMessage("Log directory does not exist or is not a directory: " + request.getLogDirectoryPath());
                    log.error("Log directory does not exist or is not a directory: {}", request.getLogDirectoryPath());
                    return response;
                }

                Path archiveDir = Paths.get(ARCHIVE_BASE_DIR);
                if (!Files.exists(archiveDir)) {
                    Files.createDirectories(archiveDir);
                    log.info("Created archive directory: {}", ARCHIVE_BASE_DIR);
                }

                String zipFileName = request.getArchiveZipName().endsWith(".zip") 
                    ? request.getArchiveZipName() 
                    : request.getArchiveZipName() + ".zip";
                Path zipFilePath = archiveDir.resolve(zipFileName);

                var logFiles = Files.list(logDir)
                    .filter(path -> path.toString().toLowerCase().endsWith(".log"))
                    .toList();

                if (logFiles.isEmpty()) {
                    response.setStatus("WARNING");
                    response.setMessage("No .log files found in directory: " + request.getLogDirectoryPath());
                    response.setArchiveFilePath(zipFilePath.toString());
                    response.setFilesArchivedCount(0);
                    response.setFreedSpaceBytes(0);
                    log.warn("No .log files found in directory: {}", request.getLogDirectoryPath());
                    return response;
                }

                long totalSpace = logFiles.stream()
                    .mapToLong(path -> {
                        try {
                            return Files.size(path);
                        } catch (IOException e) {
                            log.warn("Could not get size for file: {}", path, e);
                            return 0;
                        }
                    })
                    .sum();

                try (FileOutputStream fos = new FileOutputStream(zipFilePath.toFile());
                     ZipOutputStream zos = new ZipOutputStream(fos)) {

                    for (Path logFile : logFiles) {
                        ZipEntry zipEntry = new ZipEntry(logFile.getFileName().toString());
                        zos.putNextEntry(zipEntry);
                        
                        try (FileInputStream fis = new FileInputStream(logFile.toFile());
                             BufferedInputStream bis = new BufferedInputStream(fis)) {
                            byte[] buffer = new byte[1024];
                            int len;
                            while ((len = bis.read(buffer)) > 0) {
                                zos.write(buffer, 0, len);
                            }
                        }
                        
                        zos.closeEntry();
                        log.info("Added to archive: {}", logFile.getFileName());
                    }
                }

                int deletedCount = 0;
                for (Path logFile : logFiles) {
                    try {
                        Files.delete(logFile);
                        deletedCount++;
                        log.info("Deleted original log file: {}", logFile.getFileName());
                    } catch (IOException e) {
                        log.error("Failed to delete log file: {}", logFile, e);
                    }
                }

                response.setStatus("SUCCESS");
                response.setMessage("Archive created successfully");
                response.setArchiveFilePath(zipFilePath.toString());
                response.setFilesArchivedCount(deletedCount);
                response.setFreedSpaceBytes(totalSpace);
                
                log.info("Archive created successfully: {} files archived, {} bytes freed", 
                    deletedCount, totalSpace);

            } catch (IOException e) {
                response.setStatus("ERROR");
                response.setMessage("IO error during archive operation: " + e.getMessage());
                log.error("IO error during archive operation", e);
            } catch (Exception e) {
                response.setStatus("ERROR");
                response.setMessage("Unexpected error during archive operation: " + e.getMessage());
                log.error("Unexpected error during archive operation", e);
            }

            return response;
        };
    }
}
