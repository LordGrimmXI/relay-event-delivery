package com.relay.destination;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/destinations")
public class DestinationController {

    private final DestinationService destinationService;

    public DestinationController(DestinationService destinationService) {
        this.destinationService = destinationService;
    }

    @SuppressWarnings("null")
    @PostMapping
    public ResponseEntity<DestinationResponse> create(@Valid @RequestBody CreateDestinationRequest request) {
        Destination destination = destinationService.create(request.name(), request.url());

        return ResponseEntity.created(URI.create("/destinations/" + destination.id()))
                .body(DestinationResponse.from(destination));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DestinationResponse> get(@PathVariable long id) {
        return ResponseEntity.ok(DestinationResponse.from(destinationService.get(id)));
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable long id) {
        destinationService.deactivate(id);

        return ResponseEntity.noContent().build();
    }
}