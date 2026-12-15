package pl.lodz.p.io.backend.event.management;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import pl.lodz.p.io.backend.common.ForbiddenException;
import pl.lodz.p.io.backend.common.UnauthorizedException;
import pl.lodz.p.io.backend.event.management.entity.EventEntity;
import pl.lodz.p.io.backend.event.management.entity.EventTagEntity;
import pl.lodz.p.io.backend.event.management.entity.TagEntity;
import pl.lodz.p.io.backend.event.management.exception.DuplicateTagException;
import pl.lodz.p.io.backend.event.management.exception.EventNotFoundException;
import pl.lodz.p.io.backend.event.management.exception.InvalidEventDataException;
import pl.lodz.p.io.backend.event.management.exception.TagNotFoundException;
import pl.lodz.p.io.backend.event.management.model.EventStatus;
import pl.lodz.p.io.backend.event.management.model.RoleInEvent;
import pl.lodz.p.io.backend.event.management.repository.EventEntityRepository;
import pl.lodz.p.io.backend.event.management.repository.EventTagEntityRepository;
import pl.lodz.p.io.backend.event.management.repository.TagEntityRepository;
import pl.lodz.p.io.backend.event.management.repository.UserRoleInEventEntityRepository;
import pl.lodz.p.io.backend.event.management.service.impl.EventAccessValidator;
import pl.lodz.p.io.backend.event.management.service.impl.EventTagServiceImpl;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.model.UserRole;
import pl.lodz.p.io.backend.identity_provider.service.CurrentUserProvider;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventTagServiceImplTest {

    @Mock
    private TagEntityRepository tagRepository;

    @Mock
    private EventTagEntityRepository eventTagRepository;

    @Mock
    private EventEntityRepository eventRepository;

    @Mock
    private UserRoleInEventEntityRepository userRoleInEventRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    private EventTagServiceImpl service;

    private UserEntity organizerUser;
    private UUID eventId;
    private EventEntity event;

    @BeforeEach
    void setUp() {
        EventAccessValidator accessValidator = new EventAccessValidator(currentUserProvider, userRoleInEventRepository);
        service = new EventTagServiceImpl(tagRepository, eventTagRepository, eventRepository, accessValidator);

        organizerUser = UserEntity.builder()
                .id(UUID.randomUUID())
                .firstName("Jan")
                .lastName("Kowalski")
                .email("jan@example.com")
                .photoUrl("https://example.com/avatar.png")
                .passwordHash("hash")
                .role(UserRole.UNIT)
                .enabled(true)
                .build();
        eventId = UUID.randomUUID();
        event = EventEntity.builder()
                .id(eventId)
                .name("Konferencja")
                .status(EventStatus.DRAFT)
                .build();
    }

    @Test
    void createTagTrimsAndSavesNewTag() {
        stubAuthenticatedUser(organizerUser);
        when(tagRepository.existsByNameIgnoreCase("Java")).thenReturn(false);
        when(tagRepository.save(any(TagEntity.class))).thenAnswer(inv -> {
            TagEntity t = inv.getArgument(0);
            return TagEntity.builder().id(UUID.randomUUID()).name(t.getName()).build();
        });

        TagEntity saved = service.createTag("  Java  ");

        assertThat(saved.getName()).isEqualTo("Java");
        verify(tagRepository).save(argThat(t -> "Java".equals(t.getName())));
    }

    @Test
    void createTagThrowsUnauthorizedForGuest() {
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> service.createTag("Java"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void createTagThrowsInvalidEventDataWhenBlank(String blankName) {
        stubAuthenticatedUser(organizerUser);

        assertThatThrownBy(() -> service.createTag(blankName))
                .isInstanceOf(InvalidEventDataException.class);
    }

    @Test
    void createTagThrowsInvalidEventDataWhenExceeding64Characters() {
        stubAuthenticatedUser(organizerUser);
        String tooLong = "a".repeat(65);

        assertThatThrownBy(() -> service.createTag(tooLong))
                .isInstanceOf(InvalidEventDataException.class);
    }

    @Test
    void createTagThrowsDuplicateWhenExistsCaseInsensitively() {
        stubAuthenticatedUser(organizerUser);
        when(tagRepository.existsByNameIgnoreCase("java")).thenReturn(true);

        assertThatThrownBy(() -> service.createTag("java"))
                .isInstanceOf(DuplicateTagException.class);
        verify(tagRepository, never()).save(any());
    }

    @Test
    void findOrCreateTagReturnsExistingTagWithoutSaving() {
        stubAuthenticatedUser(organizerUser);
        TagEntity existing = TagEntity.builder().id(UUID.randomUUID()).name("Java").build();
        when(tagRepository.findByNameIgnoreCase("java")).thenReturn(Optional.of(existing));

        TagEntity result = service.findOrCreateTag("  java ");

        assertThat(result).isSameAs(existing);
        verify(tagRepository, never()).save(any());
    }

    @Test
    void findOrCreateTagCreatesNewTagWhenMissing() {
        stubAuthenticatedUser(organizerUser);
        when(tagRepository.findByNameIgnoreCase("Spring")).thenReturn(Optional.empty());
        when(tagRepository.save(any(TagEntity.class))).thenAnswer(inv -> {
            TagEntity t = inv.getArgument(0);
            return TagEntity.builder().id(UUID.randomUUID()).name(t.getName()).build();
        });

        TagEntity result = service.findOrCreateTag(" Spring ");

        assertThat(result.getName()).isEqualTo("Spring");
    }

    @Test
    void getAllTagsSortsByNameAscending() {
        TagEntity tag = TagEntity.builder().id(UUID.randomUUID()).name("AI").build();
        when(tagRepository.findAll(Sort.by(Sort.Direction.ASC, "name"))).thenReturn(List.of(tag));

        List<TagEntity> tags = service.getAllTags();

        assertThat(tags).containsExactly(tag);
        verifyNoInteractions(currentUserProvider);
    }

    @Test
    void assignTagsToEventThrowsUnauthorizedForGuest() {
        when(currentUserProvider.isAuthenticated()).thenReturn(false);

        assertThatThrownBy(() -> service.assignTagsToEvent(eventId, Set.of(), Set.of()))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void assignTagsToEventThrowsNotFoundWhenEventMissing() {
        stubAuthenticatedUser(organizerUser);
        when(eventRepository.findById(eventId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignTagsToEvent(eventId, Set.of(), Set.of()))
                .isInstanceOf(EventNotFoundException.class);
    }

    @Test
    void assignTagsToEventThrowsForbiddenForNonOrganizer() {
        stubAuthenticatedUser(organizerUser);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, organizerUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(false);

        assertThatThrownBy(() -> service.assignTagsToEvent(eventId, Set.of(), Set.of()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void assignTagsToEventThrowsNotFoundWhenTagIdMissing() {
        stubOrganizerOfEvent();
        UUID missingTagId = UUID.randomUUID();
        when(tagRepository.findById(missingTagId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignTagsToEvent(eventId, Set.of(missingTagId), Set.of()))
                .isInstanceOf(TagNotFoundException.class);
    }

    @Test
    void assignTagsToEventRemovesUnselectedLinks() {
        stubOrganizerOfEvent();
        TagEntity oldTag = TagEntity.builder().id(UUID.randomUUID()).name("Legacy").build();
        EventTagEntity oldLink = EventTagEntity.builder().id(UUID.randomUUID()).event(event).tag(oldTag).build();
        when(eventTagRepository.findAllByEventId(eventId)).thenReturn(List.of(oldLink));

        List<TagEntity> result = service.assignTagsToEvent(eventId, Set.of(), Set.of());

        assertThat(result).isEmpty();
        verify(eventTagRepository).deleteAll(List.of(oldLink));
        verify(eventTagRepository, never()).saveAll(anyList());
    }

    @Test
    void assignTagsToEventKeepsUnchangedLinksWithoutReinserting() {
        stubOrganizerOfEvent();
        TagEntity keptTag = TagEntity.builder().id(UUID.randomUUID()).name("Java").build();
        EventTagEntity existingLink = EventTagEntity.builder().id(UUID.randomUUID()).event(event).tag(keptTag).build();
        when(tagRepository.findById(keptTag.getId())).thenReturn(Optional.of(keptTag));
        when(eventTagRepository.findAllByEventId(eventId)).thenReturn(List.of(existingLink));

        List<TagEntity> result = service.assignTagsToEvent(eventId, Set.of(keptTag.getId()), Set.of());

        assertThat(result).containsExactly(keptTag);
        verify(eventTagRepository, never()).deleteAll(anyList());
        verify(eventTagRepository, never()).saveAll(anyList());
        assertThat(event.getEventTags()).containsExactly(existingLink);
    }

    @Test
    void assignTagsToEventCreatesAndLinksNewTagsFromNames() {
        stubOrganizerOfEvent();
        TagEntity createdTag = TagEntity.builder().id(UUID.randomUUID()).name("AI").build();
        when(tagRepository.findByNameIgnoreCase("AI")).thenReturn(Optional.empty());
        when(tagRepository.save(any(TagEntity.class))).thenReturn(createdTag);
        when(eventTagRepository.findAllByEventId(eventId)).thenReturn(List.of());
        when(eventTagRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<TagEntity> result = service.assignTagsToEvent(eventId, null, Set.of("AI"));

        assertThat(result).containsExactly(createdTag);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<EventTagEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(eventTagRepository).saveAll(captor.capture());
        assertThat(captor.getValue())
                .hasSize(1)
                .first()
                .extracting(EventTagEntity::getEvent, EventTagEntity::getTag)
                .containsExactly(event, createdTag);
    }

    @Test
    void assignTagsToEventDeduplicatesSameTagPassedByIdAndName() {
        stubOrganizerOfEvent();
        TagEntity javaTag = TagEntity.builder().id(UUID.randomUUID()).name("Java").build();
        when(tagRepository.findById(javaTag.getId())).thenReturn(Optional.of(javaTag));
        when(tagRepository.findByNameIgnoreCase("java")).thenReturn(Optional.of(javaTag));
        when(eventTagRepository.findAllByEventId(eventId)).thenReturn(List.of());
        when(eventTagRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        List<TagEntity> result = service.assignTagsToEvent(eventId, Set.of(javaTag.getId()), Set.of("java"));

        assertThat(result).containsExactly(javaTag);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<EventTagEntity>> captor = ArgumentCaptor.forClass(List.class);
        verify(eventTagRepository).saveAll(captor.capture());
        assertThat(captor.getValue()).hasSize(1);
    }

    @Test
    void deleteTagThrowsForbiddenForNonAdmin() {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.isAdmin()).thenReturn(false);

        assertThatThrownBy(() -> service.deleteTag(UUID.randomUUID()))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void deleteTagThrowsNotFoundWhenTagMissing() {
        UUID tagId = UUID.randomUUID();
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.isAdmin()).thenReturn(true);
        when(tagRepository.findById(tagId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteTag(tagId))
                .isInstanceOf(TagNotFoundException.class);
    }

    @Test
    void deleteTagRemovesEventLinksFlushesAndDeletesTag() {
        UUID tagId = UUID.randomUUID();
        TagEntity tag = TagEntity.builder().id(tagId).name("Spam").build();
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.isAdmin()).thenReturn(true);
        when(tagRepository.findById(tagId)).thenReturn(Optional.of(tag));

        service.deleteTag(tagId);

        InOrder order = inOrder(eventTagRepository, tagRepository);
        order.verify(eventTagRepository).deleteAllByTagId(tagId);
        order.verify(eventTagRepository).flush();
        order.verify(tagRepository).delete(tag);
    }

    private void stubAuthenticatedUser(UserEntity user) {
        when(currentUserProvider.isAuthenticated()).thenReturn(true);
        when(currentUserProvider.getCurrentUser()).thenReturn(Optional.of(user));
    }

    private void stubOrganizerOfEvent() {
        stubAuthenticatedUser(organizerUser);
        when(eventRepository.findById(eventId)).thenReturn(Optional.of(event));
        when(userRoleInEventRepository.existsByEventIdAndUserIdAndRole(eventId, organizerUser.getId(), RoleInEvent.ORGANIZER))
                .thenReturn(true);
    }
}
