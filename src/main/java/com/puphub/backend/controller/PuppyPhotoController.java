package com.puphub.backend.controller;

import com.puphub.backend.model.PuppyPhoto;
import com.puphub.backend.service.PuppyService;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/photo")
@RequiredArgsConstructor
public class PuppyPhotoController {

    private final PuppyService puppyService;

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(@PathVariable Long puppyId, @RequestPart("file") MultipartFile file) throws IOException {
        puppyService.savePhoto(puppyId, file);
    }

    @GetMapping
    ResponseEntity<byte[]> get(@PathVariable Long puppyId) {
        PuppyPhoto photo = puppyService.getPhoto(puppyId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .header("X-Content-Type-Options", "nosniff")
                .body(photo.getContent());
    }
}
