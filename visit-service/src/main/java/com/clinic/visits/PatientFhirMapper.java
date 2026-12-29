package com.clinic.visits;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Turns our Patient row into a FHIR R4 Patient resource (the JSON format that health systems exchange). */
@Component
public class PatientFhirMapper {
    public Map<String, Object> toFhir(Patient patient) {
        return Map.of(
                "resourceType", "Patient",
                "id", String.valueOf(patient.getId()),
                "name", List.of(Map.of(
                        "family", patient.getFamilyName(),
                        "given", List.of(patient.getGivenName()))),
                "gender", patient.getGender(),
                "birthDate", patient.getBirthDate().toString());
    }
}
