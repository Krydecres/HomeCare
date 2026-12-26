package vn.homecare.carerecord.scheduler;

import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import vn.homecare.carerecord.service.VisitService;

@ExtendWith(MockitoExtension.class)
class NoShowSchedulerTest {

    @Mock
    private VisitService visitService;

    @Test
    void detectNoShow_delegatesToVisitService() {
        var scheduler = new NoShowScheduler(visitService);
        scheduler.detectNoShow();
        verify(visitService).detectAndMarkNoShows();
    }
}
