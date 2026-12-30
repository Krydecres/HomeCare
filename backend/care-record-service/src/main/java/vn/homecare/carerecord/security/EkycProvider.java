package vn.homecare.carerecord.security;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Xác thực khuôn mặt (eKYC). */
public interface EkycProvider {

    /** Trả về điểm khớp trong khoảng [0,1]. */
    double verifyFace(String imageKey);
}

@Component
@Profile("!prod")
class StubEkycProvider implements EkycProvider {

    @Override
    public double verifyFace(String imageKey) {
        return 0.95;
    }
}
