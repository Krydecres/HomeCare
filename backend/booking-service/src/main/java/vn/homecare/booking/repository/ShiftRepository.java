package vn.homecare.booking.repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import vn.homecare.booking.entity.Shift;
import vn.homecare.booking.entity.ShiftStatus;

public interface ShiftRepository extends JpaRepository<Shift, UUID> {

    @Query(value = "SELECT nextval('booking.shift_code_seq')", nativeQuery = true)
    long nextShiftCodeSequence();

    List<Shift> findByBookingIdOrderByStartAtAsc(UUID bookingId);

    List<Shift> findByBookingIdInOrderByStartAtAsc(Collection<UUID> bookingIds);

    @Query("""
            SELECT s FROM Shift s
            WHERE (s.caregiverAccountId = :caregiverId
                   OR (s.caregiverAccountId IS NULL AND s.caregiverId = :caregiverId))
              AND s.endAt >= :from
              AND s.startAt <= :to
              AND (:statusesEmpty = true OR s.status IN :statuses)
            ORDER BY s.startAt ASC
            """)
    List<Shift> searchCaregiverShifts(
            @Param("caregiverId") UUID caregiverId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("statusesEmpty") boolean statusesEmpty,
            @Param("statuses") Collection<ShiftStatus> statuses);

    @Query("""
            SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
            FROM Shift s
            JOIN Booking b ON s.bookingId = b.id
            WHERE b.careRecipientId = :careRecipientId
              AND s.status NOT IN :inactiveStatuses
              AND s.startAt < :endAt
              AND s.endAt > :startAt
              AND (:excludeServiceId IS NULL OR b.careServiceId = :excludeServiceId)
            """)
    boolean existsOverlappingRecipientShift(
            @Param("careRecipientId") UUID careRecipientId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt,
            @Param("inactiveStatuses") Collection<ShiftStatus> inactiveStatuses,
            @Param("excludeServiceId") UUID excludeServiceId);

    @Query("""
            SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
            FROM Shift s
            JOIN Booking b ON s.bookingId = b.id
            WHERE (s.caregiverId = :caregiverId
                   OR (b.selectedCaregiverId = :caregiverId AND s.holdExpiresAt IS NOT NULL AND s.holdExpiresAt > :now))
              AND s.status NOT IN :inactiveStatuses
              AND s.startAt < :bufferedEnd
              AND s.endAt > :bufferedStart
            """)
    boolean existsCaregiverConflict(
            @Param("caregiverId") UUID caregiverId,
            @Param("bufferedStart") Instant bufferedStart,
            @Param("bufferedEnd") Instant bufferedEnd,
            @Param("inactiveStatuses") Collection<ShiftStatus> inactiveStatuses,
            @Param("now") Instant now);

    @Query("""
            SELECT s FROM Shift s
            WHERE s.status IN (vn.homecare.booking.entity.ShiftStatus.SCHEDULED,
                               vn.homecare.booking.entity.ShiftStatus.ASSIGNED)
              AND s.reminded24hAt IS NULL
              AND s.startAt > :now
              AND s.startAt <= :cutoff
            """)
    List<Shift> findShiftsNeeding24hReminder(@Param("now") Instant now, @Param("cutoff") Instant cutoff);

    @Query("""
            SELECT s FROM Shift s
            WHERE s.status IN (vn.homecare.booking.entity.ShiftStatus.SCHEDULED,
                               vn.homecare.booking.entity.ShiftStatus.ASSIGNED)
              AND s.reminded2hAt IS NULL
              AND s.startAt > :now
              AND s.startAt <= :cutoff
            """)
    List<Shift> findShiftsNeeding2hReminder(@Param("now") Instant now, @Param("cutoff") Instant cutoff);

    boolean existsByCaregiverIdAndStatusIn(UUID caregiverId, Collection<ShiftStatus> statuses);

    @Query("""
            SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
            FROM Shift s
            WHERE (s.caregiverAccountId = :accountId
                   OR (s.caregiverAccountId IS NULL AND s.caregiverId = :accountId))
              AND s.status IN :statuses
            """)
    boolean existsByCaregiverAccountIdAndStatusIn(
            @Param("accountId") UUID accountId, @Param("statuses") Collection<ShiftStatus> statuses);

    @Query("""
            SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
            FROM Shift s
            JOIN Booking b ON s.bookingId = b.id
            WHERE b.careRecipientId = :careRecipientId
              AND s.id <> :excludeShiftId
              AND s.status NOT IN :inactiveStatuses
              AND s.startAt < :endAt
              AND s.endAt > :startAt
            """)
    boolean existsOverlappingRecipientShiftExcludingShift(
            @Param("careRecipientId") UUID careRecipientId,
            @Param("excludeShiftId") UUID excludeShiftId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt,
            @Param("inactiveStatuses") Collection<ShiftStatus> inactiveStatuses);

    @Query("""
            SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END
            FROM Shift s
            JOIN Booking b ON s.bookingId = b.id
            WHERE s.id <> :excludeShiftId
              AND (s.caregiverId = :caregiverId
                   OR (b.selectedCaregiverId = :caregiverId AND s.holdExpiresAt IS NOT NULL AND s.holdExpiresAt > :now))
              AND s.status NOT IN :inactiveStatuses
              AND s.startAt < :bufferedEnd
              AND s.endAt > :bufferedStart
            """)
    boolean existsCaregiverConflictExcludingShift(
            @Param("caregiverId") UUID caregiverId,
            @Param("excludeShiftId") UUID excludeShiftId,
            @Param("bufferedStart") Instant bufferedStart,
            @Param("bufferedEnd") Instant bufferedEnd,
            @Param("inactiveStatuses") Collection<ShiftStatus> inactiveStatuses,
            @Param("now") Instant now);
}
