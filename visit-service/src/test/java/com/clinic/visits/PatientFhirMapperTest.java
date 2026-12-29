package com.clinic.visits;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PatientFhirMapperTest {
    @Test
    void buildsAFhirPatient() {
        var patient = new Patient(7L, "Asha", "Rao", "female", LocalDate.of(1990, 4, 12));

        Map<String, Object> fhir = new PatientFhirMapper().toFhir(patient);

        assertThat(fhir)
                .containsEntry("resourceType", "Patient")
                .containsEntry("id", "7")
                .containsEntry("name", List.of(Map.of("family", "Rao", "given", List.of("Asha"))))
                .containsEntry("gender", "female");
        assertThat(fhir.get("birthDate")).hasToString("1990-04-12");
    }
}
