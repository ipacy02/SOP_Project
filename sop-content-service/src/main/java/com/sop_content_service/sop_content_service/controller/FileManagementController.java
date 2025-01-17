package com.sop_content_service.sop_content_service.controller;

import com.sop_content_service.sop_content_service.dto.ApiResponse;
import com.sop_content_service.sop_content_service.dto.FileResponseDto;
import com.sop_content_service.sop_content_service.service.FileManagementService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/files")
public class FileManagementController {

    private final FileManagementService fileManagementService;

    public FileManagementController(FileManagementService fileManagementService) {
        this.fileManagementService = fileManagementService;
    }

    @PostMapping
    ResponseEntity<ApiResponse<FileResponseDto>> uploadFile(@RequestPart(value = "document") MultipartFile document){
        String fileUrl = fileManagementService.uploadFileToS3(document);
       FileResponseDto  fileResponseDto = FileResponseDto.builder().url(fileUrl).build();
       return ResponseEntity.ok(new ApiResponse<>("File uploaded successfully", fileResponseDto));
    }
}
