package com.puphub.backend.controller;

import com.puphub.backend.dto.PuppyRequest;
import com.puphub.backend.dto.PuppyResponse;
import com.puphub.backend.model.PuppyPhoto;
import com.puphub.backend.service.PuppyService;
import jakarta.validation.Valid;
import java.io.IOException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/puppies")
@RequiredArgsConstructor
public class PuppyController {

    private final PuppyService puppyService;

    @GetMapping
    List<PuppyResponse> list() {
        return puppyService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PuppyResponse create(@Valid @RequestBody PuppyRequest request) {
        return puppyService.create(request);
    }

    @GetMapping("/{puppyId}")
    PuppyResponse get(@PathVariable Long puppyId) {
        return puppyService.toResponse(puppyService.get(puppyId));
    }

    @PutMapping("/{puppyId}")
    PuppyResponse update(@PathVariable Long puppyId, @Valid @RequestBody PuppyRequest request) {
        return puppyService.update(puppyId, request);
    }

    @DeleteMapping("/{puppyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId) {
        puppyService.delete(puppyId);
    }

    @PutMapping(value = "/{puppyId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void savePhoto(@PathVariable Long puppyId, @RequestPart("file") MultipartFile file) throws IOException {
        puppyService.savePhoto(puppyId, file);
    }

    @GetMapping("/{puppyId}/photo")
    ResponseEntity<byte[]> getPhoto(@PathVariable Long puppyId) {
        PuppyPhoto photo = puppyService.getPhoto(puppyId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(photo.getContentType()))
                .header("X-Content-Type-Options", "nosniff")
                .body(photo.getContent());
    }
}
