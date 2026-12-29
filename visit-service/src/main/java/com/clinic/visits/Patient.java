package com.clinic.visits;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
public class Patient {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String givenName;
    private String familyName;
    private String gender;
    private LocalDate birthDate;

    protected Patient() { }

    public Patient(Long id, String givenName, String familyName, String gender, LocalDate birthDate) {
        this.id = id;
        this.givenName = givenName;
        this.familyName = familyName;
        this.gender = gender;
        this.birthDate = birthDate;
    }

    public Long getId() { return id; }
    public String getGivenName() { return givenName; }
    public String getFamilyName() { return familyName; }
    public String getGender() { return gender; }
    public LocalDate getBirthDate() { return birthDate; }
}
