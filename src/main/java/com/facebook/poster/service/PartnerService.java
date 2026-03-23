package com.facebook.poster.service;

import com.facebook.poster.dto.request.PartnerRequest;
import com.facebook.poster.dto.response.PartnerResponse;
import com.facebook.poster.entity.Partner;
import com.facebook.poster.repository.PartnerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PartnerService {

    private final PartnerRepository partnerRepository;

    @Transactional
    public PartnerResponse createPartner(PartnerRequest request) {
        log.info("Creating partner with name: {}", request.name());

        if (partnerRepository.findByName(request.name()).isPresent()) {
            throw new IllegalArgumentException("Partner with name " + request.name() + " already exists.");
        }

        Partner partner = Partner.builder()
                .name(request.name())
                .facebookPageId(request.facebookPageId())
                .accessToken(request.accessToken())
                .build();

        partner = partnerRepository.save(partner);

        return mapToResponse(partner);
    }

    @Transactional(readOnly = true)
    public Partner getPartnerByName(String name) {
        return partnerRepository.findByName(name)
                .orElseThrow(() -> new IllegalArgumentException("Partner not found with name: " + name));
    }

    @Transactional
    public PartnerResponse updatePartner(Long id, PartnerRequest request) {
        log.info("Updating partner with id: {}", id);
        Partner partner = partnerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Partner not found with id: " + id));

        // Validation for unique name if changed
        if (!partner.getName().equals(request.name()) && partnerRepository.findByName(request.name()).isPresent()) {
            throw new IllegalArgumentException("Partner with name " + request.name() + " already exists.");
        }

        partner.setName(request.name());
        partner.setFacebookPageId(request.facebookPageId());
        partner.setAccessToken(request.accessToken());

        return mapToResponse(partnerRepository.save(partner));
    }

    @Transactional
    public void deletePartner(Long id) {
        log.info("Deleting partner with id: {}", id);
        if (!partnerRepository.existsById(id)) {
            throw new IllegalArgumentException("Partner not found with id: " + id);
        }
        partnerRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public Page<PartnerResponse> getAllPartners(String query, Pageable pageable) {
        log.info("Getting all partners with query: {}", query);
        Page<Partner> partners;
        if (query != null && !query.isBlank()) {
            partners = partnerRepository.findByNameContainingIgnoreCase(query, pageable);
        } else {
            partners = partnerRepository.findAll(pageable);
        }
        return partners.map(this::mapToResponse);
    }

    private PartnerResponse mapToResponse(Partner partner) {
        return PartnerResponse.builder()
                .id(partner.getId())
                .name(partner.getName())
                .facebookPageId(partner.getFacebookPageId())
                .createdAt(partner.getCreatedAt())
                .updatedAt(partner.getUpdatedAt())
                .build();
    }
}
