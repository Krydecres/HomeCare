package vn.homecare.notification.service;

import vn.homecare.notification.dto.response.MaskResult;

/** Hides phone numbers, e-mails, bank accounts and external links in chat (US-11-003). */
public interface MessageMaskingService {

    MaskResult mask(String text);
}
