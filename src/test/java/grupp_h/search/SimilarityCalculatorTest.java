package grupp_h.search;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SimilarityCalculatorTest {

    @Test
    void identicalVectorsGiveOne() {
        assertEquals(1.0, SimilarityCalculator.cosineSimilarity(
                new double[]{1, 2, 3}, new double[]{1, 2, 3}), 1e-9);
    }

    @Test
    void orthogonalVectorsGiveZero() {
        assertEquals(0.0, SimilarityCalculator.cosineSimilarity(
                new double[]{1, 0}, new double[]{0, 1}), 1e-9);
    }

    @Test
    void oppositeVectorsGiveMinusOne() {
        assertEquals(-1.0, SimilarityCalculator.cosineSimilarity(
                new double[]{1, 2}, new double[]{-1, -2}), 1e-9);
    }

    @Test
    void zeroVectorGivesZeroInsteadOfNaN() {
        assertEquals(0.0, SimilarityCalculator.cosineSimilarity(
                new double[]{0, 0}, new double[]{1, 2}), 1e-9);
    }

    @Test
    void nullAndMismatchedInputsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SimilarityCalculator.cosineSimilarity(null, new double[]{1}));
        assertThrows(IllegalArgumentException.class,
                () -> SimilarityCalculator.cosineSimilarity(new double[]{1}, new double[]{1, 2}));
    }
}