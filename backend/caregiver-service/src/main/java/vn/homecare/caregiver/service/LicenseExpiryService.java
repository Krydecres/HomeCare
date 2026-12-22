package vn.homecare.caregiver.service;

public interface LicenseExpiryService {
    void processDailyExpiryReminders();

    void purgeExpiredSensitiveFiles();
}
