package com.hospital.hospital_management_sysytem.repository;

import com.hospital.hospital_management_sysytem.entity.Appointment;
import com.hospital.hospital_management_sysytem.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {

    @Query("""
            select count(a) > 0 from Appointment a
            where a.doctor.id = :doctorId
              and a.status <> com.hospital.hospital_management_sysytem.entity.AppointmentStatus.CANCELLED
              and a.id <> :excludeId
              and a.appointmentDateTime > :from and a.appointmentDateTime < :to
            """)
    boolean existsConflict(@Param("doctorId") Long doctorId, @Param("from") LocalDateTime from,
                           @Param("to") LocalDateTime to, @Param("excludeId") Long excludeId);

    boolean existsByPatientId(Long patientId);

    boolean existsByDoctorId(Long doctorId);

    long countByStatus(AppointmentStatus status);

    long countByAppointmentDateTimeGreaterThanEqualAndAppointmentDateTimeLessThan(LocalDateTime from, LocalDateTime to);

    @Query("select a from Appointment a join fetch a.patient join fetch a.doctor order by a.appointmentDateTime desc")
    List<Appointment> findRecent(org.springframework.data.domain.Pageable pageable);
}
