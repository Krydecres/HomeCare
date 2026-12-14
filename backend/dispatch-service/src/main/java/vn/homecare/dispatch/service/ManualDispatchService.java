package vn.homecare.dispatch.service;
import java.util.List;
import java.util.UUID;
import vn.homecare.dispatch.dto.request.DispatchQueueRequest;
import vn.homecare.dispatch.dto.request.ManualAssignRequest;
import vn.homecare.dispatch.dto.response.AssignmentResponse;
import vn.homecare.dispatch.dto.response.CandidateScoreResponse;
import vn.homecare.dispatch.dto.response.DispatchQueueItemResponse;
import vn.homecare.dispatch.dto.response.ShiftOfferResponse;
import vn.homecare.dispatch.entity.DispatchRequest;
public interface ManualDispatchService {
    List<DispatchQueueItemResponse> queue(DispatchQueueRequest request);
    List<CandidateScoreResponse> candidates(UUID shiftId);
    AssignmentResponse assign(UUID shiftId, UUID dispatcherId, ManualAssignRequest request);
    List<CandidateScoreResponse> suggestions(UUID bookingId);
    ShiftOfferResponse select(UUID bookingId, UUID caregiverId);
}
