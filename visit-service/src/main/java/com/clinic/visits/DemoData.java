package com.clinic.visits;

import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Adds two made-up patients when the app runs with the "demo" profile. */
@Component
@Profile("demo")
class DemoData implements CommandLineRunner {
    private final PatientRepository patients;

    DemoData(PatientRepository patients) {
        this.patients = patients;
    }

    @Override
    public void run(String... args) {
        if (patients.count() == 0) {
            patients.save(new Patient(null, "Asha", "Rao", "female", LocalDate.of(1990, 4, 12)));
            patients.save(new Patient(null, "Vikram", "Shah", "male", LocalDate.of(1978, 11, 3)));
        }
    }
}
