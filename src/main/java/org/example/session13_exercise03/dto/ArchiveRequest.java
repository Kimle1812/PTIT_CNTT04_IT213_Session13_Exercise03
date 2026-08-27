package org.example.session13_exercise03.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ArchiveRequest {
    private String logDirectoryPath;
    private String archiveZipName;
}
