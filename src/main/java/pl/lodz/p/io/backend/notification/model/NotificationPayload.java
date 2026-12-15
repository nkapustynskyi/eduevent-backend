package pl.lodz.p.io.backend.notification.model;

import java.io.Serializable;

public interface NotificationPayload extends Serializable {

    String getType();

}
