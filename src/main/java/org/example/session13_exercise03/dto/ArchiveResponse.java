package org.example.session13_exercise03.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArchiveResponse {
    private String archiveFilePath;
    private int filesArchivedCount;
    private long freedSpaceBytes;
    private String status;
    private String message;
}
