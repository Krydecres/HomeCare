package vn.homecare.incident.service.impl;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.homecare.incident.dto.request.StartWelfareCheckRequest;
import vn.homecare.incident.dto.response.WelfareCheckResponse;
import vn.homecare.incident.entity.WelfareCheck;
import vn.homecare.incident.entity.WelfareCheckStatus;
import vn.homecare.incident.mapper.WelfareCheckMapper;
import vn.homecare.incident.repository.WelfareCheckRepository;
import vn.homecare.incident.service.WelfareCheckService;

/** WelfareCheckService implementation. */
@Service
public class WelfareCheckServiceImpl implements WelfareCheckService {

    private final WelfareCheckRepository welfareCheckRepository;
    private final WelfareCheckMapper welfareCheckMapper;

    public WelfareCheckServiceImpl(
            WelfareCheckRepository welfareCheckRepository, WelfareCheckMapper welfareCheckMapper) {
        this.welfareCheckRepository = welfareCheckRepository;
        this.welfareCheckMapper = welfareCheckMapper;
    }

    @Override
    @Transactional
    public WelfareCheckResponse startWelfareCheck(StartWelfareCheckRequest request) {
        WelfareCheck check = new WelfareCheck(
                UUID.randomUUID(),
                request.careRecipientId(),
                request.reason(),
                WelfareCheckStatus.PENDING,
                request.assigneeId(),
                null);
        welfareCheckRepository.save(check);

        return welfareCheckMapper.toResponse(check);
    }

    @Override
    @Transactional(readOnly = true)
    public WelfareCheckResponse getWelfareCheck(UUID welfareCheckId) {
        WelfareCheck check = welfareCheckRepository
                .findById(welfareCheckId)
                .orElseThrow(() -> new vn.homecare.common.exception.BusinessException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "WELFARE_CHECK_NOT_FOUND",
                        "Không tìm thấy kiểm tra an toàn"));
        return welfareCheckMapper.toResponse(check);
    }
}
