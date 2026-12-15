package vn.homecare.catalog.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.homecare.catalog.dto.request.UpsertHospitalRequest;
import vn.homecare.catalog.dto.response.HospitalResponse;
import vn.homecare.catalog.service.HospitalService;

/** Hospital directory for inpatient sitting care (API-SV07-011, 012, US-04-008). */
@RestController
@RequestMapping("/api/v1")
public class HospitalController {

    private final HospitalService hospitalService;

    public HospitalController(HospitalService hospitalService) {
        this.hospitalService = hospitalService;
    }

    @GetMapping("/hospitals")
    @PreAuthorize("isAuthenticated()")
    public List<HospitalResponse> listHospitals(@RequestParam(required = false) String wardCode) {
        return hospitalService.listHospitals(wardCode, false);
    }

    @GetMapping("/admin/hospitals")
    @PreAuthorize("hasRole('ADMIN')")
    public List<HospitalResponse> listAllHospitalsForAdmin() {
        return hospitalService.listHospitals(null, true);
    }

    @PostMapping("/admin/hospitals")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public HospitalResponse upsertHospital(@Valid @RequestBody UpsertHospitalRequest request) {
        return hospitalService.upsert(request);
    }
}
