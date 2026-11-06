package dev.groundstation.api;

import dev.groundstation.api.Dtos.PassDto;
import dev.groundstation.domain.PassRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/passes")
public class PassController {

    private final PassRepository passes;

    public PassController(PassRepository passes) {
        this.passes = passes;
    }

    @GetMapping
    public List<PassDto> all() {
        return passes.findAllByOrderByStartedAtDesc().stream().map(PassDto::of).toList();
    }

    @GetMapping("/{id}")
    public PassDto one(@PathVariable long id) {
        return passes.findById(id).map(PassDto::of)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No pass with id " + id));
    }
}
