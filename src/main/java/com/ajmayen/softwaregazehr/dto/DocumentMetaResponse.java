package com.ajmayen.softwaregazehr.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DocumentMetaResponse {

    private Long id;
    private String documentType;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private LocalDateTime uploadedAt;

    // Download URL — built at response time
    private String downloadUrl;

    // Constructor matching the JPQL query (without downloadUrl)
    public DocumentMetaResponse(Long id, String documentType, String fileName,
                                String contentType, Long fileSize,
                                LocalDateTime uploadedAt) {
        this.id           = id;
        this.documentType = documentType;
        this.fileName     = fileName;
        this.contentType  = contentType;
        this.fileSize     = fileSize;
        this.uploadedAt   = uploadedAt;
    }
}
