package com.bss.security.repository;

import com.bss.security.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    boolean existsByGuardIdAndAttendanceDate(Long guardId, LocalDate attendanceDate);

    Optional<Attendance> findByGuardIdAndAttendanceDate(Long guardId, LocalDate attendanceDate);

    @Query("SELECT a FROM Attendance a " +
           "JOIN FETCH a.guard g " +
           "LEFT JOIN FETCH g.supervisor " +
           "JOIN FETCH a.supervisor s " +
           "WHERE a.id = :id")
    Optional<Attendance> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT a FROM Attendance a " +
           "JOIN FETCH a.guard g " +
           "LEFT JOIN FETCH g.supervisor " +
           "JOIN FETCH a.supervisor s " +
           "WHERE a.attendanceDate = :date " +
           "ORDER BY g.fullName ASC, a.id ASC")
    List<Attendance> findByAttendanceDateWithDetails(@Param("date") LocalDate date);

    @Query("SELECT a FROM Attendance a " +
           "JOIN FETCH a.guard g " +
           "LEFT JOIN FETCH g.supervisor " +
           "JOIN FETCH a.supervisor s " +
           "WHERE a.attendanceDate BETWEEN :startDate AND :endDate " +
           "ORDER BY a.attendanceDate DESC, g.fullName ASC, a.id DESC")
    List<Attendance> findByAttendanceDateBetweenWithDetails(
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT a FROM Attendance a " +
           "JOIN FETCH a.guard g " +
           "JOIN FETCH g.supervisor gs " +
           "JOIN FETCH a.supervisor s " +
           "WHERE gs.id = :supervisorId " +
           "AND a.attendanceDate = :date " +
           "ORDER BY g.fullName ASC, a.id ASC")
    List<Attendance> findBySupervisorScopeAndDate(
            @Param("supervisorId") Long supervisorId,
            @Param("date") LocalDate date);

    @Query("SELECT a FROM Attendance a " +
           "JOIN FETCH a.guard g " +
           "JOIN FETCH g.supervisor gs " +
           "JOIN FETCH a.supervisor s " +
           "WHERE gs.id = :supervisorId " +
           "AND a.attendanceDate BETWEEN :startDate AND :endDate " +
           "ORDER BY a.attendanceDate DESC, g.fullName ASC, a.id DESC")
    List<Attendance> findBySupervisorScopeAndDateBetween(
            @Param("supervisorId") Long supervisorId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("SELECT a FROM Attendance a " +
           "JOIN FETCH a.guard g " +
           "JOIN FETCH g.supervisor gs " +
           "JOIN FETCH a.supervisor s " +
           "WHERE gs.id = :supervisorId " +
           "ORDER BY a.attendanceDate DESC, g.fullName ASC, a.id DESC")
    List<Attendance> findAllBySupervisorScope(@Param("supervisorId") Long supervisorId);

    @Query("SELECT a FROM Attendance a " +
           "JOIN FETCH a.guard g " +
           "LEFT JOIN FETCH g.supervisor " +
           "JOIN FETCH a.supervisor s " +
           "WHERE g.id = :guardId " +
           "AND a.attendanceDate BETWEEN :startDate AND :endDate " +
           "ORDER BY a.attendanceDate ASC, a.id ASC")
    List<Attendance> findByGuardIdAndDateBetweenWithDetails(
            @Param("guardId") Long guardId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);
}
