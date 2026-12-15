package pl.lodz.p.io.backend.notification.service.impl;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import pl.lodz.p.io.backend.common.NotFoundException;
import pl.lodz.p.io.backend.identity_provider.entity.UserEntity;
import pl.lodz.p.io.backend.identity_provider.service.UserService;
import pl.lodz.p.io.backend.notification.configuration.NotificationProperties;
import pl.lodz.p.io.backend.notification.exception.RecipientDoesntExistException;
import pl.lodz.p.io.backend.notification.exception.UnableToSendNotificationException;
import pl.lodz.p.io.backend.notification.model.EmailContent;
import pl.lodz.p.io.backend.notification.request.email.SendEmailToMultipleAddressesRequest;
import pl.lodz.p.io.backend.notification.request.email.SendEmailToMultipleUsersRequest;
import pl.lodz.p.io.backend.notification.request.email.SendEmailToSingleAddressRequest;
import pl.lodz.p.io.backend.notification.request.email.SendEmailToSingleUserRequest;
import pl.lodz.p.io.backend.notification.service.EmailService;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;
    private final UserService userService;

    private final String fromAddress;

    public EmailServiceImpl(
            JavaMailSender mailSender,
            NotificationProperties notificationProperties,
            UserService userService
    ) {
        this.mailSender = mailSender;
        this.fromAddress = notificationProperties.getMail().getSenderAddress();
        this.userService = userService;
    }

    @Override
    public void sendToSingle(SendEmailToSingleAddressRequest request) {
        if (request.emailContent().attachments().isEmpty()) {
            sendSimpleEmail(request.emailAddress(), request.emailContent());
        } else {
            sendEmailWithAttachments(request.emailAddress(), request.emailContent());
        }
    }

    @Override
    public void sendToSingle(SendEmailToSingleUserRequest request) {
        UserEntity recipient;
        try {
            recipient = userService.getById(request.userId());
        } catch (NotFoundException e) {
            throw new RecipientDoesntExistException(e);
        }
        sendToSingle(SendEmailToSingleAddressRequest.builder()
                .emailAddress(recipient.getEmail())
                .emailContent(request.emailContent())
                .build());
    }

    @Override
    public void sendToMultiple(SendEmailToMultipleAddressesRequest request) {
        for (String email : request.emailAddresses()) {
            sendToSingle(SendEmailToSingleAddressRequest.builder()
                    .emailAddress(email)
                    .emailContent(request.emailContent())
                    .build()
            );
        }
    }

    @Override
    public void sendToMultiple(SendEmailToMultipleUsersRequest request) {
        for (UUID userId : request.userIds()) {
            sendToSingle(SendEmailToSingleUserRequest.builder()
                    .userId(userId)
                    .emailContent(request.emailContent())
                    .build()
            );
        }
    }


    private void sendEmailWithAttachments(
            @Valid @Email String to,
            @Valid EmailContent emailContent
    ) {

        MimeMessage message = mailSender.createMimeMessage();

        try {
            MimeMessageHelper helper = new MimeMessageHelper(
                    message, true, StandardCharsets.UTF_8.name());

            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(emailContent.topic());
            helper.setText(emailContent.body(), true);

            for (var attachment : emailContent.attachments()) {
                if (attachment.content().length > 0) {
                    helper.addAttachment(attachment.name(), new ByteArrayResource(attachment.content()));
                }
            }
        } catch (MessagingException e) {
            throw new UnableToSendNotificationException(e);
        }

        mailSender.send(message);
    }

    private void sendSimpleEmail(
            @Valid @Email String to,
            @Valid EmailContent emailContent
    ) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(to);
            message.setSubject(emailContent.topic());
            message.setText(emailContent.body());

            mailSender.send(message);
        } catch (Exception e) {
            throw new UnableToSendNotificationException(e);
        }
    }
}
