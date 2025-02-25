import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.Scanner;

public class MatrixMultiplication {
    
    public static void onMult(int size) {
        double[][] A = new double[size][size];
        double[][] B = new double[size][size];
        double[][] C = new double[size][size];

        // Initialize matrices
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                A[i][j] = 1.0;
                B[i][j] = i + 1;
                C[i][j] = 0.0;
            }
        }

        long startTime = System.nanoTime(); // Start time

        // Standard row-column multiplication
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                double temp = 0.0;
                for (int k = 0; k < size; k++) {
                    temp += A[i][k] * B[k][j];
                }
                C[i][j] = temp;
            }
        }

        long endTime = System.nanoTime(); // End time
        double elapsedTime = (endTime - startTime) / 1e9; // Convert to seconds
        System.out.printf("Time: %.3f seconds\n", elapsedTime);

        // Display first 10 elements
        System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, size); j++) {
            System.out.print(C[0][j] + " ");
        }
        System.out.println();
    }

    public static void onMultLine(int size) {
        double[][] A = new double[size][size];
        double[][] B = new double[size][size];
        double[][] C = new double[size][size];

        // Initialize matrices
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                A[i][j] = 1.0;
                B[i][j] = i + 1;
                C[i][j] = 0.0;
            }
        }

        long startTime = System.nanoTime(); // Start time

        // Line-by-line multiplication
        for (int i = 0; i < size; i++) {
            for (int k = 0; k < size; k++) {
                double elem = A[i][k];
                for (int j = 0; j < size; j++) {
                    C[i][j] += elem * B[k][j];
                }
            }
        }

        long endTime = System.nanoTime(); // End time
        double elapsedTime = (endTime - startTime) / 1e9; // Convert to seconds
        System.out.printf("Time: %.3f seconds\n", elapsedTime);

        // Display first 10 elements
        System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, size); j++) {
            System.out.print(C[0][j] + " ");
        }
        System.out.println();
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("Choose an option:");
        System.out.println("1. Standard Multiplication (OnMult)");
        System.out.println("2. Line Multiplication (OnMultLine)");
        System.out.print("Selection: ");

        int choice = scanner.nextInt();

        ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
        boolean supportsCacheMetrics = threadMXBean.isThreadCpuTimeSupported();

        if (choice == 1 || choice == 2) {
            for (int size = 600; size <= 3000; size += 400) {
                System.out.println("\n========== Testing matrix size: " + size + " x " + size + " ==========");

                long startCacheMisses = supportsCacheMetrics ? threadMXBean.getThreadAllocatedBytes(Thread.currentThread().getId()) : 0;
                long startCpuTime = threadMXBean.getCurrentThreadCpuTime();

                if (choice == 1) {
                    System.out.println("OnMult (Normal Multiplication):");
                    onMult(size);
                } else {
                    System.out.println("OnMultLine (Line-wise Multiplication):");
                    onMultLine(size);
                }

                long endCpuTime = threadMXBean.getCurrentThreadCpuTime();
                long endCacheMisses = supportsCacheMetrics ? threadMXBean.getThreadAllocatedBytes(Thread.currentThread().getId()) : 0;

                double elapsedCpuTime = (endCpuTime - startCpuTime) / 1e9;
                long cacheMisses = supportsCacheMetrics ? (endCacheMisses - startCacheMisses) : -1;

                System.out.printf("CPU Time: %.3f seconds\n", elapsedCpuTime);
                if (supportsCacheMetrics) {
                    System.out.println("Estimated Cache Misses: " + cacheMisses);
                } else {
                    System.out.println("Cache Misses not supported on this JVM.");
                }
            }
        } else {
            System.out.println("Invalid choice.");
        }

        scanner.close();
    }  

}

