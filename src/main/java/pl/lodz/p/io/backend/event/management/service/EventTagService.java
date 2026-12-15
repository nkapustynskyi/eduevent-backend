package pl.lodz.p.io.backend.event.management.service;

import pl.lodz.p.io.backend.event.management.entity.TagEntity;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface EventTagService {

    TagEntity createTag(String name);

    TagEntity findOrCreateTag(String name);

    List<TagEntity> getAllTags();

    List<TagEntity> assignTagsToEvent(UUID eventId, Set<UUID> tagIds, Set<String> newTagNames);

    void deleteTag(UUID tagId);
}
