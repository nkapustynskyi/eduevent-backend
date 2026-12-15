package pl.lodz.p.io.backend.event.management.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTagEntity;
import pl.lodz.p.io.backend.event.management.entity.TagEntity;
import pl.lodz.p.io.backend.event.management.exception.DuplicateTagException;
import pl.lodz.p.io.backend.event.management.exception.EventNotFoundException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventDataException;
import pl.lodz.p.io.backend.event.management.exception.TagNotFoundException;
import pl.lodz.p.io.backend.event.management.repository.EventEntityRepository;
import pl.lodz.p.io.backend.event.management.repository.EventTagEntityRepository;
import pl.lodz.p.io.backend.event.management.repository.TagEntityRepository;
import pl.lodz.p.io.backend.event.management.service.EventTagService;

import java.util.*;

@Service
@RequiredArgsConstructor
public class EventTagServiceImpl implements EventTagService {

    private static final int MAX_TAG_NAME_LENGTH = 64;

    private final TagEntityRepository tagRepository;
    private final EventTagEntityRepository eventTagRepository;
    private final EventEntityRepository eventRepository;
    private final EventAccessValidator accessValidator;

    @Override
    @Transactional
    public TagEntity createTag(String name) {
        accessValidator.requireAuthenticatedUser();
        String normalized = normalizeTagName(name);
        if (tagRepository.existsByNameIgnoreCase(normalized)) {
            throw new DuplicateTagException(normalized);
        }
        TagEntity tag = TagEntity.builder()
                .name(normalized)
                .build();
        return tagRepository.save(tag);
    }

    @Override
    @Transactional
    public TagEntity findOrCreateTag(String name) {
        accessValidator.requireAuthenticatedUser();
        String normalized = normalizeTagName(name);
        return tagRepository.findByNameIgnoreCase(normalized)
                .orElseGet(() -> tagRepository.save(TagEntity.builder().name(normalized).build()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TagEntity> getAllTags() {
        return tagRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
    }

    @Override
    @Transactional
    public List<TagEntity> assignTagsToEvent(UUID eventId, Set<UUID> tagIds, Set<String> newTagNames) {
        accessValidator.requireAuthenticatedUser();
        EventEntity event = eventRepository.findById(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId));
        accessValidator.requireOrganizer(event);

        Map<UUID, TagEntity> resolvedTags = new LinkedHashMap<>();

        if (tagIds != null) {
            for (UUID tagId : tagIds) {
                if (tagId == null) {
                    throw new InvalidEventDataException("Tag id must not be null");
                }
                TagEntity tag = tagRepository.findById(tagId)
                        .orElseThrow(() -> new TagNotFoundException(tagId));
                resolvedTags.put(tag.getId(), tag);
            }
        }

        if (newTagNames != null) {
            for (String newTagName : newTagNames) {
                TagEntity tag = findOrCreateTag(newTagName);
                resolvedTags.put(tag.getId(), tag);
            }
        }

        List<EventTagEntity> existingLinks = eventTagRepository.findAllByEventId(eventId);
        Set<UUID> keptTagIds = new HashSet<>();
        List<EventTagEntity> toRemove = new ArrayList<>();
        List<EventTagEntity> keptLinks = new ArrayList<>();

        for (EventTagEntity link : existingLinks) {
            UUID existingTagId = link.getTag().getId();
            if (resolvedTags.containsKey(existingTagId)) {
                keptTagIds.add(existingTagId);
                keptLinks.add(link);
            } else {
                toRemove.add(link);
            }
        }

        if (!toRemove.isEmpty()) {
            eventTagRepository.deleteAll(toRemove);
        }

        List<EventTagEntity> toAdd = new ArrayList<>();
        for (TagEntity tag : resolvedTags.values()) {
            if (!keptTagIds.contains(tag.getId())) {
                toAdd.add(EventTagEntity.builder()
                        .event(event)
                        .tag(tag)
                        .build());
            }
        }

        List<EventTagEntity> savedNewLinks = toAdd.isEmpty() ? List.of() : eventTagRepository.saveAll(toAdd);

        List<EventTagEntity> allLinks = new ArrayList<>(keptLinks.size() + savedNewLinks.size());
        allLinks.addAll(keptLinks);
        allLinks.addAll(savedNewLinks);
        syncEventTags(event, allLinks);

        return resolvedTags.values().stream()
                .sorted(Comparator.comparing(TagEntity::getName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    @Transactional
    public void deleteTag(UUID tagId) {
        accessValidator.requireAdmin();
        TagEntity tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new TagNotFoundException(tagId));
        eventTagRepository.deleteAllByTagId(tagId);
        eventTagRepository.flush();
        tagRepository.delete(tag);
    }

    private String normalizeTagName(String name) {
        if (name == null || name.isBlank()) {
            throw new InvalidEventDataException("Tag name must not be blank");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_TAG_NAME_LENGTH) {
            throw new InvalidEventDataException("Tag name must not exceed " + MAX_TAG_NAME_LENGTH + " characters");
        }
        return trimmed;
    }

    private void syncEventTags(EventEntity event, List<EventTagEntity> links) {
        if (event.getEventTags() == null) {
            event.setEventTags(new ArrayList<>(links));
            return;
        }
        event.getEventTags().clear();
        event.getEventTags().addAll(links);
    }
}
