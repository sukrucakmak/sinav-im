package im.sinav.api.exam;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

/** Issue #13'teki dağılım tablosu (sıra: Türkçe, Matematik, Fen, Hayat Bilgisi, İngilizce). */
class ExamDistributionTest {

    static final int[] TMFH = { 3, 3, 2, 2 };
    static final int[] ALL5 = { 3, 3, 2, 2, 2 };
    static final int[] TME = { 3, 3, 2 };
    static final int[] MF = { 3, 2 };
    static final int[] FH = { 2, 2 };

    /** Her eşitlik sırasında aynı sonuç çıkmalı (dönüşümlü ders yok). */
    static void fixed(int[] w, int total, int... expected) {
        for (int[] order : ExamDistribution.permutations(w.length)) {
            assertThat(ExamDistribution.allocate(w, total, order)).as("%s %d", Arrays.toString(w), total)
                    .containsExactly(expected);
        }
    }

    /** Her derse düşebilecek en az ve en çok soru. */
    static void range(int[] w, int total, int[] min, int[] max) {
        int[][] r = ExamDistribution.range(w, total);
        assertThat(r[0]).as("min %s %d", Arrays.toString(w), total).containsExactly(min);
        assertThat(r[1]).as("max %s %d", Arrays.toString(w), total).containsExactly(max);
    }

    @Test
    void fourSubjects() {
        fixed(TMFH, 10, 3, 3, 2, 2);
        fixed(TMFH, 20, 6, 6, 4, 4);
        fixed(TMFH, 30, 9, 9, 6, 6);
    }

    @Test
    void fiveSubjects() {
        // 3-3-2*-1-1: Fen, Hayat Bilgisi ve İngilizce'den biri 2, diğerleri 1
        range(ALL5, 10, new int[] { 3, 3, 1, 1, 1 }, new int[] { 3, 3, 2, 2, 2 });
        // 5-5-4*-3-3
        range(ALL5, 20, new int[] { 5, 5, 3, 3, 3 }, new int[] { 5, 5, 4, 4, 4 });
        // 8*-7-5-5-5: Türkçe ya da Matematik 8
        range(ALL5, 30, new int[] { 7, 7, 5, 5, 5 }, new int[] { 8, 8, 5, 5, 5 });
        for (int total : new int[] { 10, 20, 30 }) {
            for (int[] order : ExamDistribution.permutations(5)) {
                int[] c = ExamDistribution.allocate(ALL5, total, order);
                assertThat(Arrays.stream(c).sum()).isEqualTo(total);
                int lightMax = Math.max(c[2], Math.max(c[3], c[4]));
                assertThat(Math.min(c[0], c[1])).isGreaterThan(lightMax);
                int twos = (int) Arrays.stream(c, 2, 5).filter(x -> x == (total == 10 ? 2 : 4)).count();
                if (total != 30) {
                    assertThat(twos).isEqualTo(1);
                }
            }
        }
    }

    @Test
    void threeSubjects() {
        fixed(TME, 10, 4, 4, 2);
        range(TME, 20, new int[] { 7, 7, 5 }, new int[] { 8, 8, 5 });
        fixed(TME, 30, 11, 11, 8);
    }

    @Test
    void twoSubjects() {
        fixed(MF, 10, 6, 4);
        fixed(MF, 20, 12, 8);
        fixed(MF, 30, 18, 12);
        fixed(FH, 10, 5, 5);
        fixed(FH, 20, 10, 10);
        fixed(FH, 30, 15, 15);
    }

    @Test
    void heavierAlwaysGetsMoreAndEverySubjectGetsOne() {
        int[] w = { 3, 2, 2, 2, 2 };
        for (int[] order : ExamDistribution.permutations(5)) {
            int[] c = ExamDistribution.allocate(w, 10, order);
            assertThat(Arrays.stream(c).sum()).isEqualTo(10);
            assertThat(Arrays.stream(c).min().getAsInt()).isGreaterThanOrEqualTo(1);
            for (int i = 1; i < 5; i++) {
                assertThat(c[0]).isGreaterThan(c[i]);
            }
        }
    }
}
