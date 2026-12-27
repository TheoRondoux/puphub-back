package com.puphub.backend.service;

import com.puphub.backend.dto.PuppyRequest;
import com.puphub.backend.dto.PuppyResponse;
import com.puphub.backend.exception.NotFoundException;
import com.puphub.backend.model.Puppy;
import com.puphub.backend.model.PuppyPhoto;
import com.puphub.backend.repository.PuppyPhotoRepository;
import com.puphub.backend.repository.PuppyRepository;
import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
@RequiredArgsConstructor
public class PuppyService {

    private static final List<String> PHOTO_TYPES = List.of("image/jpeg", "image/png", "image/webp");

    private final PuppyRepository puppyRepository;
    private final PuppyPhotoRepository photoRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Puppy get(Long puppyId) {
        return puppyRepository.findById(puppyId).orElseThrow(() -> new NotFoundException("Puppy"));
    }

    /** Guard used by every nested resource. */
    @Transactional(readOnly = true)
    public void requireExists(Long puppyId) {
        if (!puppyRepository.existsById(puppyId)) {
            throw new NotFoundException("Puppy");
        }
    }

    /** 404 if the puppy does not exist, 403 if it belongs to another account. */
    @Transactional(readOnly = true)
    public void requireOwned(Long puppyId, String owner) {
        if (!get(puppyId).getOwner().equals(owner)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This puppy belongs to another account");
        }
    }

    @Transactional(readOnly = true)
    public PuppyResponse getByOwner(String owner) {
        return puppyRepository.findByOwner(owner)
                .map(this::toResponse)
                .orElseThrow(() -> new NotFoundException("Puppy"));
    }

    public PuppyResponse create(String owner, PuppyRequest request) {
        if (puppyRepository.existsByOwner(owner)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This account already has a puppy");
        }
        Puppy puppy = new Puppy();
        puppy.setOwner(owner);
        apply(puppy, request);
        puppyRepository.saveAndFlush(puppy);
        eventPublisher.publishEvent(new PuppyCreatedEvent(puppy.getId()));
        return toResponse(puppy);
    }

    public PuppyResponse update(Long puppyId, PuppyRequest request) {
        Puppy puppy = get(puppyId);
        apply(puppy, request);
        return toResponse(puppy);
    }

    public void delete(Long puppyId) {
        puppyRepository.delete(get(puppyId));
    }

    public void savePhoto(Long puppyId, MultipartFile file) throws IOException {
        requireExists(puppyId);
        if (file.isEmpty() || !PHOTO_TYPES.contains(file.getContentType())) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Expected a JPEG, PNG or WebP image");
        }
        photoRepository.save(new PuppyPhoto(puppyId, file.getContentType(), file.getBytes()));
    }

    @Transactional(readOnly = true)
    public PuppyPhoto getPhoto(Long puppyId) {
        return photoRepository.findById(puppyId).orElseThrow(() -> new NotFoundException("Photo"));
    }

    public PuppyResponse toResponse(Puppy puppy) {
        return PuppyResponse.from(puppy, LocalDate.now(clock), photoRepository.existsById(puppy.getId()));
    }

    private void apply(Puppy puppy, PuppyRequest request) {
        puppy.setName(request.name().strip());
        puppy.setBirthDate(request.birthDate());
        puppy.setAgeAtArrivalMonths(request.ageAtArrivalMonths());
        puppy.setArrivalDate(request.arrivalDate());
    }
}
