package vn.homecare.notification.client;

/** SMS gateway (NM-0113). The school project only ships {@link MockSmsSender} (02_Tech_Stack, OQ-043). */
public interface SmsSender {

    /**
     * @param phone Vietnamese phone number
     * @param text plain text ≤ 320 characters, no health data
     */
    void send(String phone, String text);
}
