package pl.lodz.p.io.backend.notification.service;

import jakarta.validation.Valid;
import pl.lodz.p.io.backend.notification.request.email.SendEmailToMultipleAddressesRequest;
import pl.lodz.p.io.backend.notification.request.email.SendEmailToMultipleUsersRequest;
import pl.lodz.p.io.backend.notification.request.email.SendEmailToSingleAddressRequest;
import pl.lodz.p.io.backend.notification.request.email.SendEmailToSingleUserRequest;

public interface EmailService {

    void sendToSingle(@Valid SendEmailToSingleAddressRequest request);

    void sendToSingle(@Valid SendEmailToSingleUserRequest request);

    void sendToMultiple(@Valid SendEmailToMultipleAddressesRequest request);

    void sendToMultiple(@Valid SendEmailToMultipleUsersRequest request);
}
