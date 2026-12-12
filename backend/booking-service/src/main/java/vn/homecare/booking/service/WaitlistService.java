package vn.homecare.booking.service;

import java.util.List;
import org.springframework.security.oauth2.jwt.Jwt;
import vn.homecare.booking.dto.request.JoinWaitlistRequest;
import vn.homecare.booking.dto.response.WaitlistEntryResponse;

/** Waitlist and alternative slot suggestion service when no caregivers are available (US-05-006, API-SV08-014). */
public interface WaitlistService {

    WaitlistEntryResponse joinWaitlist(Jwt jwt, JoinWaitlistRequest request);

    List<WaitlistEntryResponse> listMyWaitlist(Jwt jwt);
}
