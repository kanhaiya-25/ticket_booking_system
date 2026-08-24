package com.ticketbooking.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.RepeatedTest;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

class BookingReferenceGeneratorTest {

    @Test
    void generatedReferenceMatchesExpectedFormat() {
        String ref = BookingReferenceGenerator.generate();

        assertThat(ref).matches("BK-\\d{4}-[A-Z2-9]{6}");
        assertThat(ref).startsWith("BK-");
        // Format: BK-YYYY-XXXXXX = 3 + 4 + 1 + 6 = 14 characters
        assertThat(ref).hasSize(14);
    }

    @Test
    void generatedReferenceHasCurrentYear() {
        String ref = BookingReferenceGenerator.generate();
        int currentYear = java.time.Year.now().getValue();
        assertThat(ref).contains(String.valueOf(currentYear));
    }

    @Test
    void doesNotContainAmbiguousCharacters() {
        // Chars I, O, 0, 1 should not appear in the suffix
        for (int i = 0; i < 1000; i++) {
            String ref = BookingReferenceGenerator.generate();
            String suffix = ref.substring(8); // after "BK-YYYY-"
            assertThat(suffix).doesNotContain("I", "O", "0", "1");
        }
    }

    @RepeatedTest(5)
    void generatesUniqueReferences() {
        int count = 10_000;
        Set<String> references = new HashSet<>();
        for (int i = 0; i < count; i++) {
            references.add(BookingReferenceGenerator.generate());
        }
        // Allow a tiny collision rate for randomness
        assertThat(references.size()).isGreaterThan((int) (count * 0.999));
    }

    @Test
    void isThreadSafe() throws InterruptedException {
        int threads = 50;
        int refsPerThread = 200;
        Set<String> collected = ConcurrentHashMap.newKeySet();
        CountDownLatch latch = new CountDownLatch(threads);
        ExecutorService pool = Executors.newFixedThreadPool(threads);

        for (int t = 0; t < threads; t++) {
            pool.submit(() -> {
                for (int i = 0; i < refsPerThread; i++) {
                    collected.add(BookingReferenceGenerator.generate());
                }
                latch.countDown();
            });
        }

        latch.await();
        pool.shutdown();

        // With 10,000 references, collisions should be extremely rare
        assertThat(collected.size()).isGreaterThan((int) (threads * refsPerThread * 0.999));
    }
}
