package pl.lodz.p.io.backend.notification.exception;

import pl.lodz.p.io.backend.common.NotFoundException;

public class RecipientDoesntExistException extends NotFoundException {
    public RecipientDoesntExistException(NotFoundException nfe) {
        super("Can't sent notification to not existing user.", nfe);
    }
}
