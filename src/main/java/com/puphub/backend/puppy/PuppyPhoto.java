package com.puphub.backend.puppy;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class PuppyPhoto {

    @Id
    private Long puppyId;

    private String contentType;
    private byte[] content;
}
