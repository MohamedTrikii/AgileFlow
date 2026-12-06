package com.agileflow.project.api;

import com.agileflow.project.application.ProjectService;
import com.agileflow.project.domain.ProjectStatus;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints for projects and their planning (US-05). */
@RestController
@RequestMapping("/api/projects")
@Tag(name = "Projects", description = "Create, read, update and delete the projects of a team")
public class ProjectController {

    private final ProjectService service;

    public ProjectController(ProjectService service) {
        this.service = service;
    }

    /** Lists projects, newest first. */
    @GetMapping
    @Operation(summary = "List projects", description = "Newest first. Optional filters by status and by text (name or key).")
    public List<ProjectResponse> list(
            @Parameter(description = "Only projects in this status") @RequestParam(required = false) ProjectStatus status,
            @Parameter(description = "Case-insensitive text in the name or key", example = "agf")
            @RequestParam(required = false) String search) {
        return service.list(status, search);
    }

    /** Counts projects in total and per status. */
    @GetMapping("/stats")
    @Operation(summary = "Count projects in total and per status")
    public ProjectStatsResponse stats() {
        return service.stats();
    }

    /** Returns one project. */
    @GetMapping("/{id}")
    @Operation(summary = "Get a project")
    public ProjectResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    /** Creates a project for a team, with its planning. */
    @PostMapping
    @Operation(summary = "Create a project", description = "Also creates the project's planning.")
    public ResponseEntity<ProjectResponse> create(@Valid @RequestBody ProjectRequest request) {
        ProjectResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/projects/" + created.id())).body(created);
    }

    /** Edits a project. */
    @PutMapping("/{id}")
    @Operation(summary = "Update a project")
    public ProjectResponse update(@PathVariable Long id, @Valid @RequestBody ProjectRequest request) {
        return service.update(id, request);
    }

    /** Deletes a project and its planning. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a project", description = "Also deletes its planning.")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
