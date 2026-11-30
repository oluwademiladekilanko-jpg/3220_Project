package org.example.backend.service;

import org.example.Objects.Patient;
import org.example.Objects.Role;
import org.example.backend.persistence.UserRepository;

import java.util.Optional;

/** Lets a patient read and change their own profile. */
public class ProfileService {
    private final UserRepository users;

    public ProfileService(UserRepository users) {
        this.users = users;
    }

    public Optional<Patient> patient(int patientId) {
        return users.findPatientById(patientId);
    }

    /** Only the patient themselves may change their profile. Returns "success" or a short reason. */
    public String updatePatient(SessionContext actor, String name, String phone, String illness, String symptoms) {
        if (actor == null || !actor.hasRole(Role.PATIENT)) return "not allowed";
        if (blank(name) || blank(phone) || blank(illness)) return "all fields required";
        long parsedPhone;
        try {
            parsedPhone = Long.parseLong(phone.trim().replaceAll("[\\s-]", ""));
        } catch (NumberFormatException e) {
            return "invalid phone";
        }
        String sym = symptoms == null ? "" : symptoms.trim();
        return users.updatePatientProfile(actor.getUserId(), name.trim(), parsedPhone, illness.trim(), sym)
                ? "success" : "update failed";
    }

    private static boolean blank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
