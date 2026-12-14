package vn.homecare.notification.client;

/** Web Push (US-11-001): sends an encrypted message to one browser subscription. */
public interface WebPushSender {

    /** VAPID identity of the sender: base64url uncompressed P-256 public key, base64url private scalar, subject. */
    record VapidKeys(String publicKey, String privateKey, String subject) {}

    /** HTTP status of the push service: 201 sent, 404/410 subscription gone, other = retry. */
    int send(VapidKeys keys, WebPushTarget target, byte[] payload, boolean urgent);
}
