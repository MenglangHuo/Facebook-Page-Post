package com.facebook.poster.controller;

import com.facebook.poster.dto.request.PartnerRequest;
import com.facebook.poster.dto.response.PartnerResponse;
import com.facebook.poster.service.PartnerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/partners")
@RequiredArgsConstructor
@Tag(name = "Partners", description = "Operations for managing configurations of Facebook Pages to post to")
public class PartnerController {

    private final PartnerService partnerService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new partner", description = "Adds a new Facebook page configuration.")
    public PartnerResponse createPartner(@Valid @RequestBody PartnerRequest request) {
        return partnerService.createPartner(request);
    }

    @GetMapping
    @Operation(summary = "Get all partners", description = "Retrieves a paginated list of partners with optional search query.")
    public Page<PartnerResponse> getAllPartners(
            @RequestParam(required = false) String query,
            @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return partnerService.getAllPartners(query, pageable);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a partner", description = "Updates an existing partner configuration.")
    public PartnerResponse updatePartner(@PathVariable Long id, @Valid @RequestBody PartnerRequest request) {
        return partnerService.updatePartner(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a partner", description = "Removes a partner configuration.")
    public void deletePartner(@PathVariable Long id) {
        partnerService.deletePartner(id);
    }
}
