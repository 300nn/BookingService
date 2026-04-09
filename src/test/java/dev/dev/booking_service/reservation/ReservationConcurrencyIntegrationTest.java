package dev.dev.booking_service.reservation;

import dev.dev.booking_service.catalog.infrastructure.persistence.JpaResourceRepository;
import dev.dev.booking_service.inventory.domain.Inventory;
import dev.dev.booking_service.inventory.infrastructure.persistence.JpaInventoryRepository;
import dev.dev.booking_service.reservation.application.ReservationCommandService;
import dev.dev.booking_service.reservation.domain.Reservation;
import dev.dev.booking_service.reservation.domain.ReservationRepository;
import dev.dev.booking_service.reservation.domain.ReservationStatus;
import dev.dev.booking_service.support.BaseIntegrationTest;
import dev.dev.booking_service.support.TestDataFactory;
import lombok.SneakyThrows;
import lombok.extern.log4j.Log4j2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Log4j2
class ReservationConcurrencyIntegrationTest  extends BaseIntegrationTest {

    @Autowired
    private ReservationCommandService reservationCommandService;

    @Autowired
    private ReservationRepository reservationRepository;

    @Autowired
    private JpaResourceRepository resourceJpaRepository;

    @Autowired
    private JpaInventoryRepository inventoryJpaRepository;

    @Autowired
    private TestDataFactory testDataFactory;

    @BeforeEach
    void cleanUpBefore() {
        reservationRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    @AfterEach
    void cleanUpAfter() {
        reservationRepository.deleteAll();
        inventoryJpaRepository.deleteAll();
        resourceJpaRepository.deleteAll();
    }

    //confirm vs confirm
    @SneakyThrows
    @Test
    void concurrentConfirm_shouldAllowOnlyOneSuccessfulTransition() {
        Long reservationId = testDataFactory.createHeldReservation(1, false);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {

            CountDownLatch readyLatch = new CountDownLatch(2);
            CountDownLatch startLatch = new CountDownLatch(1);

            Callable<AccessResult> confirmTask = () -> {
                readyLatch.countDown();
                startLatch.await();

                try {
                    reservationCommandService.confirmReservation(reservationId);
                    return AccessResult.success();
                } catch (Throwable ex) {
                    log.warn("Confirm failed in concurrent test: {}", ex.getMessage());
                    return AccessResult.failure(ex);
                }
            };

            Future<AccessResult> first = executor.submit(confirmTask);
            Future<AccessResult> second = executor.submit(confirmTask);

            boolean allReady = readyLatch.await(5, TimeUnit.SECONDS);
            assertThat(allReady).isTrue();

            startLatch.countDown();

            List<AccessResult> results = List.of(first.get(), second.get());

            long successCount = results.stream().filter(AccessResult::result).count();
            long failureCount = results.stream().filter(res -> !res.result).count();

            assertThat(successCount).isEqualTo(1);
            assertThat(failureCount).isEqualTo(1);

            Throwable failure = results.stream()
                    .filter(res -> !res.result)
                    .findFirst()
                    .map(AccessResult::exception)
                    .orElseThrow();

            assertThat(hasOptimisticLockFailure(failure)).isTrue();

            Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
            assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);

            Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();
            assertThat(inventory.getReservedQuantity()).isZero();
            assertThat(inventory.getConfirmedQuantity()).isEqualTo(1);
        }
    }


    // multithreaded confirm vs confirm with 20 threads
    @SneakyThrows
    @Test
    void manyConcurrentConfirm_shouldAllowOnlyOneSuccess() {
        Long reservationId = testDataFactory.createHeldReservation(1, false);

        int threadCount = 20;
        try (ExecutorService executor = Executors.newFixedThreadPool(threadCount)) {

            CountDownLatch readyLatch = new CountDownLatch(threadCount);
            CountDownLatch startLatch = new CountDownLatch(1);

            List<Future<AccessResult>> futures = new ArrayList<>();

            for (int i = 0; i < threadCount; i++) {
                futures.add(executor.submit(() -> {
                    readyLatch.countDown();
                    startLatch.await();

                    try {
                        reservationCommandService.confirmReservation(reservationId);
                        return AccessResult.success();
                    } catch (Exception ex) {
                        return AccessResult.failure(ex);
                    }
                }));
            }

            // Wait 5 sec for all threads to be ready or return false
            boolean allReady = readyLatch.await(5, TimeUnit.SECONDS);
            assertThat(allReady).isTrue();

            // Start all threads at the same time
            startLatch.countDown();

            int successCount = 0;
            int failureCount = 0;

            List<Throwable> failures = new ArrayList<>();

            for (Future<AccessResult> future : futures) {
                AccessResult success = future.get(10, TimeUnit.SECONDS);
                if (success.result) {
                    successCount++;
                } else {
                    failures.add(success.exception);
                    failureCount++;
                }
            }

            log.info("Success count: {}, Failure count: {}", successCount, failureCount);

            assertThat(successCount).isEqualTo(1);
            assertThat(failureCount).isEqualTo(threadCount - 1);
            assertThat(failures).isNotEmpty();
            assertThat(failures.stream().anyMatch(this::hasOptimisticLockFailure)).isTrue();

            Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
            assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CONFIRMED);

            Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();
            assertThat(inventory.getReservedQuantity()).isZero();
            assertThat(inventory.getConfirmedQuantity()).isEqualTo(1);
        }
    }

    private record AccessResult(boolean result, Throwable exception) {
        static AccessResult success() {
            return new AccessResult(true, null);
        }
        static AccessResult failure(Throwable exception) {
            return new AccessResult(false, exception);
        }
    }

    // confirm vs cancel
    @SneakyThrows
    @Test
    void concurrentConfirmAndCancel_shouldAllowOnlyOneSuccessfulTransition() {
        Long reservationId = testDataFactory.createHeldReservation(1, false);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CountDownLatch readyLatch = new CountDownLatch(2);
            CountDownLatch startLatch = new CountDownLatch(1);

            Callable<AccessResult> confirmTask = () -> {
                readyLatch.countDown();
                startLatch.await();

                try {
                    reservationCommandService.confirmReservation(reservationId);
                    return AccessResult.success();
                } catch (Throwable ex) {
                    log.warn("Confirm failed in concurrent test", ex);
                    return AccessResult.failure(unwrap(ex));
                }
            };

            Callable<AccessResult> cancelTask = () -> {
                readyLatch.countDown();
                startLatch.await();

                try {
                    reservationCommandService.cancelReservation(reservationId);
                    return AccessResult.success();
                } catch (Throwable ex) {
                    log.warn("Cancel failed in concurrent test", ex);
                    return AccessResult.failure(unwrap(ex));
                }
            };

            Future<AccessResult> confirmFuture = executor.submit(confirmTask);
            Future<AccessResult> cancelFuture = executor.submit(cancelTask);

            boolean allReady = readyLatch.await(5, TimeUnit.SECONDS);
            assertThat(allReady).isTrue();

            startLatch.countDown();

            List<AccessResult> results = List.of(confirmFuture.get(), cancelFuture.get());

            long successCount = results.stream().filter(AccessResult::result).count();
            long failureCount = results.stream().filter(r -> !r.result).count();

            assertThat(successCount).isEqualTo(1);
            assertThat(failureCount).isEqualTo(1);

            Throwable failure = results.stream()
                    .filter(r -> !r.result)
                    .map(AccessResult::exception)
                    .findFirst()
                    .orElseThrow();

            assertThat(hasOptimisticLockFailure(failure)).isTrue();

            Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
            assertThat(reservation.getStatus())
                    .isIn(ReservationStatus.CONFIRMED, ReservationStatus.CANCELLED);

            Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

            if (reservation.getStatus() == ReservationStatus.CONFIRMED) {
                assertThat(inventory.getReservedQuantity()).isZero();
                assertThat(inventory.getConfirmedQuantity()).isEqualTo(1);
            } else {
                assertThat(inventory.getReservedQuantity()).isZero();
                assertThat(inventory.getConfirmedQuantity()).isZero();
            }
        }
    }

    // confirm vs expire on expired reservation
    @Test
    @SneakyThrows
    void concurrentConfirmAndExpire_shouldAllowOnlyOneSuccessfulTransition() {
        Long reservationId = testDataFactory.createHeldReservation(1, true);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CountDownLatch readyLatch = new CountDownLatch(2);
            CountDownLatch startLatch = new CountDownLatch(1);

            Callable<AccessResult> confirmTask = () -> {
                readyLatch.countDown();
                startLatch.await();

                try {
                    reservationCommandService.confirmReservation(reservationId);
                    log.info("Confirm succeeded in concurrent test");
                    return AccessResult.success();
                } catch (Throwable ex) {
                    log.warn("Confirm failed in concurrent test", ex);
                    return AccessResult.failure(unwrap(ex));
                }
            };

            Callable<AccessResult> expireTask = () -> {
                readyLatch.countDown();
                startLatch.await();

                try {
                    reservationCommandService.expireReservation(reservationId);
                    log.info("Expire succeeded in concurrent test");
                    return AccessResult.success();
                } catch (Throwable ex) {
                    log.warn("Expire failed in concurrent test", ex);
                    return AccessResult.failure(unwrap(ex));
                }
            };

            Future<AccessResult> confirmFuture = executor.submit(confirmTask);
            Future<AccessResult> expireFuture = executor.submit(expireTask);

            boolean allReady = readyLatch.await(5, TimeUnit.SECONDS);
            assertThat(allReady).isTrue();

            startLatch.countDown();

            List<AccessResult> results = List.of(confirmFuture.get(), expireFuture.get());

            long successCount = results.stream().filter(AccessResult::result).count();
            long failureCount = results.stream().filter(r -> !r.result).count();

            assertThat(successCount).isEqualTo(1);
            assertThat(failureCount).isEqualTo(1);

            Reservation reservation = reservationRepository.findByIdOrThrow(reservationId);
            assertThat(reservation.getStatus())
                    .isIn(ReservationStatus.CONFIRMED, ReservationStatus.EXPIRED);

            Inventory inventory = inventoryJpaRepository.findById(reservation.getResourceId()).orElseThrow();

            if (reservation.getStatus() == ReservationStatus.CONFIRMED) {
                assertThat(inventory.getReservedQuantity()).isZero();
                assertThat(inventory.getConfirmedQuantity()).isEqualTo(1);
            } else {
                assertThat(inventory.getReservedQuantity()).isZero();
                assertThat(inventory.getConfirmedQuantity()).isZero();
            }
        }
    }

    /*private Long prepareExpiredHeldReservation() {
        OffsetDateTime now = timeProvider.now();

        Resource resource = new Resource(
                "FLIGHT-001",
                "Test Flight",
                ResourceType.FLIGHT,
                ResourceStatus.PUBLISHED,
                now.plusDays(1),
                now
        );
        Resource savedResource = resourceJpaRepository.saveAndFlush(resource);

        Inventory inventory = new Inventory(
                savedResource.getId(),
                10,
                1,
                0,
                now,
                now
        );
        inventoryJpaRepository.saveAndFlush(inventory);

        Reservation reservation = new Reservation(
                1001L,
                savedResource.getId(),
                1,
                ReservationStatus.HELD,
                now.minusMinutes(10),
                now,
                now
        );

        return reservationRepository.saveAndFlush(reservation).getId();
    }

    private Long prepareHeldReservation() {
        OffsetDateTime now = timeProvider.now();

        Resource resource = new Resource(
                "FLIGHT-001",
                "Test Flight",
                ResourceType.FLIGHT,
                ResourceStatus.PUBLISHED,
                now.plusDays(1),
                now
        );
        Resource savedResource = resourceJpaRepository.saveAndFlush(resource);

        Inventory inventory = new Inventory(
                savedResource.getId(),
                10,
                1,
                0,
                now,
                now
        );
        inventoryJpaRepository.saveAndFlush(inventory);

        Reservation reservation = new Reservation(
                1001L,
                savedResource.getId(),
                1,
                ReservationStatus.HELD,
                now.plusMinutes(10),
                now,
                now
        );

        return reservationRepository.saveAndFlush(reservation).getId();
    }*/

    private boolean hasOptimisticLockFailure(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof ObjectOptimisticLockingFailureException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private Throwable unwrap(Throwable throwable) {
        if (throwable instanceof CompletionException completionException && completionException.getCause() != null) {
            return completionException.getCause();
        }
        return throwable;
    }
}
