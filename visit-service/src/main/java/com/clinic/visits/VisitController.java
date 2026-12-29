package com.clinic.visits;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class VisitController {

    public record ScheduleRequest(
            @NotNull Long patientId, @NotNull LocalDateTime startsAt, @NotBlank @Size(max = 500) String reason) { }

    public record StatusRequest(@NotNull VisitStatus status) { }

    public record VisitResponse(Long id, Long patientId, LocalDateTime startsAt, String reason, VisitStatus status) {
        static VisitResponse of(Visit visit) {
            return new VisitResponse(visit.getId(), visit.getPatientId(), visit.getStartsAt(),
                    visit.getReason(), visit.getStatus());
        }
    }

    private final VisitService service;
    private final VisitRepository visits;
    private final PatientRepository patients;
    private final PatientFhirMapper mapper;

    public VisitController(VisitService service, VisitRepository visits, PatientRepository patients,
                           PatientFhirMapper mapper) {
        this.service = service;
        this.visits = visits;
        this.patients = patients;
        this.mapper = mapper;
    }

    @PostMapping("/api/visits")
    @ResponseStatus(HttpStatus.CREATED)
    public VisitResponse schedule(@Valid @RequestBody ScheduleRequest request, Principal user) {
        return VisitResponse.of(
                service.schedule(request.patientId(), request.startsAt(), request.reason(), user.getName()));
    }

    @PatchMapping("/api/visits/{id}/status")
    public VisitResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request, Principal user) {
        return VisitResponse.of(service.changeStatus(id, request.status(), user.getName()));
    }

    @GetMapping("/api/patients/{id}/visits")
    public List<VisitResponse> visits(@PathVariable Long id) {
        return visits.findByPatientIdOrderByStartsAt(id).stream().map(VisitResponse::of).toList();
    }

    @GetMapping("/fhir/Patient/{id}")
    public Map<String, Object> fhirPatient(@PathVariable Long id) {
        return patients.findById(id).map(mapper::toFhir)
                .orElseThrow(() -> new ApiExceptions.NotFound("No patient " + id));
    }
}
