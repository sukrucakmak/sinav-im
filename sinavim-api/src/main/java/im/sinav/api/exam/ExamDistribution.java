package im.sinav.api.exam;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Karışık sınavda soru sayısının derslere ağırlıkla dağıtılması.
 * <ol>
 * <li>Her dersin payı = soru sayısı × ağırlık / toplam ağırlık; tam kısımlar verilir, artan
 * sorular kesirli kısmı büyük olana (eşitlikte ağırlığı yüksek olana) verilir.</li>
 * <li>Her derse en az 1 soru düşer.</li>
 * <li>Ağırlığı yüksek her ders, ağırlığı düşük her dersten daha çok soru alır; gerekirse düşük
 * ağırlıklılardan yüksek ağırlıklılara soru aktarılır.</li>
 * </ol>
 * Kalan eşitlikler {@code tieOrder} sırasıyla çözülür; sınav oluştururken bu sıra rastgeledir,
 * böylece tam bölünmeyen sorular aynı ağırlıktaki dersler arasında dönüşümlü dağılır.
 */
final class ExamDistribution {

    private ExamDistribution() {
    }

    /** @param tieOrder ders sıra numaralarının bir permütasyonu; önde olan eşitlikte önce seçilir */
    static int[] allocate(int[] weights, int total, int[] tieOrder) {
        int n = weights.length;
        int[] rank = new int[n];
        for (int i = 0; i < n; i++) {
            rank[tieOrder[i]] = i;
        }
        int sum = Arrays.stream(weights).sum();
        int[] c = new int[n];
        int[] rem = new int[n];
        int given = 0;
        for (int i = 0; i < n; i++) {
            c[i] = total * weights[i] / sum;
            rem[i] = total * weights[i] % sum;
            given += c[i];
        }
        List<Integer> byRemainder = indices(n);
        byRemainder.sort(Comparator.<Integer>comparingInt(i -> -rem[i])
                .thenComparingInt(i -> -weights[i]).thenComparingInt(i -> rank[i]));
        for (int k = 0; k < total - given; k++) {
            c[byRemainder.get(k % n)]++;
        }
        for (int i = 0; i < n; i++) {
            while (c[i] == 0) {
                int donor = pick(n, j -> c[j] > 1, Comparator.<Integer>comparingInt(j -> -c[j])
                        .thenComparingInt(j -> weights[j]).thenComparingInt(j -> rank[j]));
                if (donor < 0) {
                    break;
                }
                c[donor]--;
                c[i]++;
            }
        }
        boolean changed = true;
        while (changed) {
            changed = false;
            outer:
            for (int h = 0; h < n; h++) {
                for (int l = 0; l < n; l++) {
                    if (weights[h] > weights[l] && c[h] <= c[l]) {
                        int wh = weights[h];
                        int wl = weights[l];
                        int to = pick(n, j -> weights[j] == wh,
                                Comparator.<Integer>comparingInt(j -> c[j]).thenComparingInt(j -> rank[j]));
                        int from = pick(n, j -> weights[j] == wl && c[j] > 1,
                                Comparator.<Integer>comparingInt(j -> -c[j]).thenComparingInt(j -> rank[j]));
                        if (from < 0) {
                            continue;
                        }
                        c[from]--;
                        c[to]++;
                        changed = true;
                        break outer;
                    }
                }
            }
        }
        return c;
    }

    /** Tüm eşitlik sıraları denenerek her dersin alabileceği en az ve en çok soru: {min[], max[]}. */
    static int[][] range(int[] weights, int total) {
        int n = weights.length;
        int[] min = new int[n];
        int[] max = new int[n];
        Arrays.fill(min, Integer.MAX_VALUE);
        for (int[] order : permutations(n)) {
            int[] c = allocate(weights, total, order);
            for (int i = 0; i < n; i++) {
                min[i] = Math.min(min[i], c[i]);
                max[i] = Math.max(max[i], c[i]);
            }
        }
        return new int[][] { min, max };
    }

    static List<int[]> permutations(int n) {
        List<int[]> out = new ArrayList<>();
        permute(identity(n), 0, out);
        return out;
    }

    static int[] identity(int n) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) {
            a[i] = i;
        }
        return a;
    }

    private static void permute(int[] a, int k, List<int[]> out) {
        if (k == a.length) {
            out.add(a.clone());
            return;
        }
        for (int i = k; i < a.length; i++) {
            swap(a, k, i);
            permute(a, k + 1, out);
            swap(a, k, i);
        }
    }

    private static void swap(int[] a, int i, int j) {
        int t = a[i];
        a[i] = a[j];
        a[j] = t;
    }

    private static List<Integer> indices(int n) {
        List<Integer> l = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            l.add(i);
        }
        return l;
    }

    private static int pick(int n, java.util.function.IntPredicate ok, Comparator<Integer> order) {
        return indices(n).stream().filter(ok::test).min(order).orElse(-1);
    }
}
