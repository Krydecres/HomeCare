package vn.homecare.notification.entity;

/** Delivery channel of one attempt (DD-0125). IN_APP is the notification-center row itself. */
public enum DeliveryChannel {
    IN_APP,
    WEBSOCKET,
    WEB_PUSH,
    EMAIL,
    SMS
}
