package pl.lodz.p.io.backend.event.management.exception;

import pl.lodz.p.io.backend.common.NotFoundException;

import java.util.UUID;

public class TagNotFoundException extends NotFoundException {
    public TagNotFoundException(UUID tagId) {
        super(String.format("Tag with id %s not found.", tagId));
    }
}
