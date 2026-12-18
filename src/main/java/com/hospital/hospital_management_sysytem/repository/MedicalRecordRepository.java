package com.hospital.hospital_management_sysytem.repository;

import com.hospital.hospital_management_sysytem.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long>, JpaSpecificationExecutor<MedicalRecord> {
    boolean existsByPatientId(Long patientId);

    boolean existsByDoctorId(Long doctorId);
}
