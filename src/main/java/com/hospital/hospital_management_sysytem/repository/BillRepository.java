package com.hospital.hospital_management_sysytem.repository;

import com.hospital.hospital_management_sysytem.entity.Bill;
import com.hospital.hospital_management_sysytem.entity.BillStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface BillRepository extends JpaRepository<Bill, Long>, JpaSpecificationExecutor<Bill> {

    boolean existsByPatientId(Long patientId);

    boolean existsByAppointmentId(Long appointmentId);

    long countByStatus(BillStatus status);

    @Query("select coalesce(sum(b.amount), 0) from Bill b where b.status = :status")
    BigDecimal sumByStatus(@Param("status") BillStatus status);
}
