package com.puphub.backend.controller;

import com.puphub.backend.dto.CommandRequest;
import com.puphub.backend.dto.CommandResponse;
import com.puphub.backend.service.CommandService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/puppies/{puppyId}/commands")
@RequiredArgsConstructor
public class CommandController {

    private final CommandService commandService;

    @GetMapping
    List<CommandResponse> list(@PathVariable Long puppyId) {
        return commandService.list(puppyId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CommandResponse create(@PathVariable Long puppyId, @Valid @RequestBody CommandRequest request) {
        return commandService.create(puppyId, request);
    }

    @DeleteMapping("/{commandId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long puppyId, @PathVariable Long commandId) {
        commandService.delete(puppyId, commandId);
    }
}
