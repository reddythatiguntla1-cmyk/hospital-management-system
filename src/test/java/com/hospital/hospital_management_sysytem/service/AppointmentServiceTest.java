package com.hospital.hospital_management_sysytem.service;

import com.hospital.hospital_management_sysytem.dto.AppointmentDto;
import com.hospital.hospital_management_sysytem.entity.*;
import com.hospital.hospital_management_sysytem.exception.BadRequestException;
import com.hospital.hospital_management_sysytem.exception.ConflictException;
import com.hospital.hospital_management_sysytem.exception.ResourceNotFoundException;
import com.hospital.hospital_management_sysytem.repository.AppointmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    AppointmentRepository repo;
    @Mock
    PatientService patients;
    @Mock
    DoctorService doctors;
    @Mock
    com.hospital.hospital_management_sysytem.repository.BillRepository bills;

    AppointmentService service;
    Patient patient;
    Doctor doctor;

    @BeforeEach
    void setUp() {
        service = new AppointmentService(repo, patients, doctors, bills);
        patient = new Patient();
        patient.setId(1L);
        patient.setFirstName("Asha");
        patient.setLastName("Rao");
        doctor = new Doctor();
        doctor.setId(2L);
        doctor.setFirstName("Ravi");
        doctor.setLastName("Kumar");
        doctor.setSpecialization("Cardiology");
    }

    private AppointmentDto.Request request(LocalDateTime when) {
        return new AppointmentDto.Request(1L, 2L, when, null, "Checkup");
    }

    @Test
    void booksAppointmentWhenSlotIsFree() {
        when(patients.find(1L)).thenReturn(patient);
        when(doctors.find(2L)).thenReturn(doctor);
        when(repo.existsConflict(anyLong(), any(), any(), anyLong())).thenReturn(false);
        when(repo.save(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));

        var r = service.book(request(LocalDateTime.now().plusDays(1)));

        assertThat(r.status()).isEqualTo(AppointmentStatus.SCHEDULED);
        assertThat(r.doctorName()).isEqualTo("Dr. Ravi Kumar");
    }

    @Test
    void rejectsPastDate() {
        assertThatThrownBy(() -> service.book(request(LocalDateTime.now().minusHours(1))))
                .isInstanceOf(BadRequestException.class);
        verify(repo, never()).save(any());
    }

    @Test
    void rejectsConflictingSlot() {
        when(patients.find(1L)).thenReturn(patient);
        when(doctors.find(2L)).thenReturn(doctor);
        when(repo.existsConflict(anyLong(), any(), any(), anyLong())).thenReturn(true);

        assertThatThrownBy(() -> service.book(request(LocalDateTime.now().plusDays(1))))
                .isInstanceOf(ConflictException.class).hasMessageContaining("already has an appointment");
    }

    @Test
    void rejectsUnavailableDoctorAndOutOfHours() {
        when(patients.find(1L)).thenReturn(patient);
        when(doctors.find(2L)).thenReturn(doctor);
        doctor.setAvailable(false);
        assertThatThrownBy(() -> service.book(request(LocalDateTime.now().plusDays(1))))
                .isInstanceOf(ConflictException.class).hasMessageContaining("not available");

        doctor.setAvailable(true);
        doctor.setAvailableFrom(LocalTime.of(9, 0));
        doctor.setAvailableTo(LocalTime.of(17, 0));
        LocalDateTime night = LocalDateTime.now().plusDays(1).withHour(22).withMinute(0);
        assertThatThrownBy(() -> service.book(request(night)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("only available between");
    }

    @Test
    void cancelRules() {
        Appointment a = new Appointment();
        a.setId(5L);
        a.setPatient(patient);
        a.setDoctor(doctor);
        a.setAppointmentDateTime(LocalDateTime.now().plusDays(1));
        when(repo.findById(5L)).thenReturn(Optional.of(a));
        when(repo.save(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));

        assertThat(service.cancel(5L).status()).isEqualTo(AppointmentStatus.CANCELLED);

        a.setStatus(AppointmentStatus.COMPLETED);
        assertThatThrownBy(() -> service.cancel(5L)).isInstanceOf(ConflictException.class);
    }

    @Test
    void unknownAppointmentIsNotFound() {
        when(repo.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(9L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
