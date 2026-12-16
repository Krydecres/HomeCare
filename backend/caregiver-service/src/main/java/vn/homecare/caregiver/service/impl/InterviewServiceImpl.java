package vn.homecare.caregiver.service.impl;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.caregiver.dto.request.CreateInterviewSlotRequest;
import vn.homecare.caregiver.dto.request.RecordInterviewRubricRequest;
import vn.homecare.caregiver.dto.response.InterviewSlotResponse;
import vn.homecare.caregiver.entity.Caregiver;
import vn.homecare.caregiver.entity.CaregiverInterview;
import vn.homecare.caregiver.entity.CheckType;
import vn.homecare.caregiver.entity.InterviewSlot;
import vn.homecare.caregiver.entity.VerificationCheck;
import vn.homecare.caregiver.repository.CaregiverInterviewRepository;
import vn.homecare.caregiver.repository.CaregiverRepository;
import vn.homecare.caregiver.repository.InterviewSlotRepository;
import vn.homecare.caregiver.repository.VerificationCheckRepository;
import vn.homecare.caregiver.service.InterviewService;
import vn.homecare.common.audit.AuditEventRecorder;
import vn.homecare.common.exception.BusinessException;

@Service
public class InterviewServiceImpl implements InterviewService {
    private final CaregiverRepository caregiverRepository;
    private final InterviewSlotRepository slotRepository;
    private final CaregiverInterviewRepository interviewRepository;
    private final VerificationCheckRepository checkRepository;
    private final AuditEventRecorder audit;

    public InterviewServiceImpl(
            CaregiverRepository caregiverRepository,
            InterviewSlotRepository slotRepository,
            CaregiverInterviewRepository interviewRepository,
            VerificationCheckRepository checkRepository,
            AuditEventRecorder audit) {
        this.caregiverRepository = caregiverRepository;
        this.slotRepository = slotRepository;
        this.interviewRepository = interviewRepository;
        this.checkRepository = checkRepository;
        this.audit = audit;
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewSlotResponse> openSlots() {
        return slotRepository.findByStatusAndStartsAtAfterOrderByStartsAtAsc("OPEN", Instant.now()).stream()
                .map(s ->
                        new InterviewSlotResponse(s.getId(), null, s.getStartsAt(), s.getEndsAt(), null, s.getStatus()))
                .toList();
    }

    @Override
    @Transactional
    public InterviewSlotResponse book(UUID accountId, UUID slotId) {
        Caregiver caregiver = caregiverRepository
                .findByAccountId(accountId)
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "CAREGIVER_NOT_FOUND"));
        if (interviewRepository
                .findFirstByCaregiverIdAndStatusOrderByCreatedAtDesc(caregiver.getId(), "BOOKED")
                .isPresent()) throw failure(HttpStatus.CONFLICT, "INTERVIEW_ALREADY_BOOKED");
        InterviewSlot slot = slotRepository
                .findByIdAndStatus(slotId, "OPEN")
                .orElseThrow(() -> failure(HttpStatus.CONFLICT, "INTERVIEW_SLOT_UNAVAILABLE"));
        if (!slot.getStartsAt().isAfter(Instant.now())) throw failure(HttpStatus.CONFLICT, "INTERVIEW_SLOT_EXPIRED");
        slot.setStatus("BOOKED");
        slotRepository.save(slot);
        CaregiverInterview interview = new CaregiverInterview();
        interview.setCaregiverId(caregiver.getId());
        interview.setSlotId(slotId);
        interviewRepository.save(interview);
        audit.record("CAREGIVER_INTERVIEW_BOOKED", "Caregiver", caregiver.getId(), slotId.toString());
        return new InterviewSlotResponse(
                interview.getId(),
                caregiver.getId(),
                slot.getStartsAt(),
                slot.getEndsAt(),
                slot.getMeetingUrl(),
                "BOOKED");
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewSlotResponse> queue() {
        return interviewRepository.findByStatusOrderByCreatedAtAsc("BOOKED").stream()
                .map(i -> {
                    InterviewSlot slot = slotRepository.findById(i.getSlotId()).orElseThrow();
                    return new InterviewSlotResponse(
                            i.getId(),
                            i.getCaregiverId(),
                            slot.getStartsAt(),
                            slot.getEndsAt(),
                            slot.getMeetingUrl(),
                            i.getStatus());
                })
                .toList();
    }

    @Override
    @Transactional
    public InterviewSlotResponse createSlot(UUID adminId, CreateInterviewSlotRequest request) {
        if (!request.startsAt().isAfter(Instant.now()) || !request.startsAt().isBefore(request.endsAt()))
            throw failure(HttpStatus.BAD_REQUEST, "INTERVIEW_SLOT_RANGE_INVALID");
        String meetingUrl = request.meetingUrl() == null || request.meetingUrl().isBlank()
                ? null
                : request.meetingUrl().strip();
        if (meetingUrl != null) {
            try {
                if (!"https".equalsIgnoreCase(URI.create(meetingUrl).getScheme())
                        || URI.create(meetingUrl).getHost() == null) throw new IllegalArgumentException();
            } catch (RuntimeException ex) {
                throw failure(HttpStatus.BAD_REQUEST, "INTERVIEW_MEETING_URL_INVALID");
            }
        }
        InterviewSlot slot = new InterviewSlot();
        slot.setStartsAt(request.startsAt());
        slot.setEndsAt(request.endsAt());
        slot.setInterviewerId(adminId);
        slot.setMeetingUrl(meetingUrl);
        InterviewSlot saved = slotRepository.save(slot);
        audit.record(
                "CAREGIVER_INTERVIEW_SLOT_CREATED",
                "InterviewSlot",
                saved.getId(),
                saved.getStartsAt().toString());
        return new InterviewSlotResponse(
                saved.getId(), null, saved.getStartsAt(), saved.getEndsAt(), null, saved.getStatus());
    }

    @Override
    @Transactional
    public InterviewSlotResponse record(UUID adminId, UUID interviewId, RecordInterviewRubricRequest request) {
        CaregiverInterview interview = interviewRepository
                .findById(interviewId)
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "INTERVIEW_NOT_FOUND"));
        if (!"BOOKED".equals(interview.getStatus())) throw failure(HttpStatus.CONFLICT, "INTERVIEW_ALREADY_DECIDED");
        Caregiver caregiver = caregiverRepository
                .findById(interview.getCaregiverId())
                .orElseThrow(() -> failure(HttpStatus.NOT_FOUND, "CAREGIVER_NOT_FOUND"));
        if (caregiver.getAccountId().equals(adminId)) throw failure(HttpStatus.FORBIDDEN, "SELF_REVIEW_FORBIDDEN");
        String outcome = request.outcome().trim().toUpperCase(java.util.Locale.ROOT);
        if (!List.of("PASS", "FAIL").contains(outcome))
            throw failure(HttpStatus.BAD_REQUEST, "INTERVIEW_OUTCOME_INVALID");
        interview.setCommunicationScore(request.communicationScore());
        interview.setEthicsScore(request.ethicsScore());
        interview.setScenarioScore(request.scenarioScore());
        interview.setProfessionalSkillScore(request.professionalSkillScore());
        interview.setOutcome(outcome);
        interview.setNote(request.note());
        interview.setDecidedBy(adminId);
        interview.setDecidedAt(Instant.now());
        interview.setStatus("COMPLETED");
        interviewRepository.save(interview);
        slotRepository.findById(interview.getSlotId()).ifPresent(slot -> {
            slot.setStatus("COMPLETED");
            slotRepository.save(slot);
        });
        VerificationCheck check = new VerificationCheck();
        check.setCaregiverId(caregiver.getId());
        check.setCheckType(CheckType.INTERVIEW);
        check.setResult(outcome);
        check.setScore((request.communicationScore()
                        + request.ethicsScore()
                        + request.scenarioScore()
                        + request.professionalSkillScore())
                / 4.0);
        check.setCheckedBy(adminId);
        check.setCheckedAt(Instant.now());
        check.setNote(request.note());
        checkRepository.save(check);
        audit.record("CAREGIVER_INTERVIEW_DECIDED", "Caregiver", caregiver.getId(), outcome);
        InterviewSlot slot = slotRepository.findById(interview.getSlotId()).orElseThrow();
        return new InterviewSlotResponse(
                interview.getId(),
                caregiver.getId(),
                slot.getStartsAt(),
                slot.getEndsAt(),
                slot.getMeetingUrl(),
                "COMPLETED");
    }

    private static BusinessException failure(HttpStatus status, String code) {
        return new BusinessException(status, code, "Không thể thực hiện thao tác phỏng vấn.");
    }
}
