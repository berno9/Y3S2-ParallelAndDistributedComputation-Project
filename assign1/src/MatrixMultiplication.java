import java.io.FileWriter;
import java.io.IOException;
import java.util.Scanner;

public class MatrixMultiplication {

    public static void writeToFile(double result, String message, String filename) {
        try (FileWriter writer = new FileWriter(filename, true)) {  
            if (result == -1) {
                writer.write(message + "\n");  
            } else {
                writer.write(message + String.format("%.3f", result) + "\n"); 
            }
        } catch (IOException e) {
            System.err.println("Error writing to file: " + e.getMessage());
        }
    }

    public static void clearFile(String filename) {
        try (FileWriter writer = new FileWriter(filename, false)) {  
            // Nothing to write, just open the file to clear its contents
        } catch (IOException e) {
            System.err.println("Error clearing the file: " + e.getMessage());
        }
    }
    
    public static double onMult(int size) {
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
        //System.out.printf("Time: %.3f seconds\n", elapsedTime);

        // Display first 10 elements
        /*System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, size); j++) {
            System.out.print(C[0][j] + " ");
        }
        System.out.println();*/
        return elapsedTime;
    }

    public static double onMultLine(int size) {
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
        //System.out.printf("Time: %.3f seconds\n", elapsedTime);

        // Display first 10 elements
        /*System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, size); j++) {
            System.out.print(C[0][j] + " ");
        }
        System.out.println();*/
        return elapsedTime;
    }

    public static double onMultBlock(int size, int blockSize) {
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

        // Block matrix multiplication
        for (int bi = 0; bi < size; bi += blockSize) {
            for (int bj = 0; bj < size; bj += blockSize) {
                for (int bk = 0; bk < size; bk += blockSize) {
                    for (int i = bi; i < Math.min(bi + blockSize, size); i++) {
                        for (int j = bj; j < Math.min(bj + blockSize, size); j++) {
                            double temp = 0.0;
                            for (int k = bk; k < Math.min(bk + blockSize, size); k++) {
                                temp += A[i][k] * B[k][j];
                            }
                            C[i][j] += temp;
                        }
                    }
                }
            }
        }

        long endTime = System.nanoTime(); // End time
        double elapsedTime = (endTime - startTime) / 1e9; // Convert to seconds
        System.out.printf("Time: %.3f seconds\n", elapsedTime);

        // Display first 10 elements
        /*System.out.println("Result matrix:");
        for (int j = 0; j < Math.min(10, size); j++) {
            System.out.print(C[0][j] + " ");
        }
        System.out.println();*/
        return elapsedTime;
    }


    public static void main(String[] args) {
        //clearFile("results_java.txt");

        int attempts = 1;
        //Scanner scanner = new Scanner(System.in);
        //int op = 1;

        //while (true) {
            /*System.out.println("\n1. Multiplication");
            System.out.println("2. Line Multiplication");
            System.out.println("3. Block Multiplication");
            System.out.print("Selection?: ");
            op = scanner.nextInt();

            if (op == 0) {
                break;
            }*/

            for (int op = 3; op <= 3; op++) {
                switch (op) {
                    case 1:
                        for (int col = 600; col <= 3000; col += 400) {
                            writeToFile(-1, "For size " + col + ": ", "results_java.txt");
                            double sum = 0.0;
                            for (int i = 0; i < attempts; i++) {
                                sum += onMult(col);
                            }
                            writeToFile(sum / attempts, "Multiplication average time: ", "results_java.txt");
                        }
                        break;

                    case 2:
                        for (int col = 600; col <= 3000; col += 400) {
                            writeToFile(-1, "For size " + col + ": ", "results_java.txt");
                            double sum = 0.0;
                            for (int i = 0; i < attempts; i++) {
                                sum += onMultLine(col);
                            }
                            writeToFile(sum / attempts, "Line Multiplication average time: ", "results_java.txt");
                        }
                        /*for (int col = 4096; col <= 10240; col += 2048) {
                            writeToFile(-1, "For size " + col + ": ", "results_java.txt");
                            double sum = 0.0;
                            for (int i = 0; i < attempts; i++) {
                                sum += onMultLine(col);
                            }
                            writeToFile(sum / attempts, "Line Multiplication average time: ", "results_java.txt");
                        }*/
                        break;

                    case 3:
                        for (int blockSize = 894; blockSize <= 1024; blockSize += 128) {
                            for (int col = 4096; col <= 8192; col += 2048) {
                                writeToFile(-1, "For size " + col + " and block size " + blockSize + ": ", "results_java.txt");
                                double sum = 0.0;
                                for (int i = 0; i < attempts; i++) {
                                    sum += onMultBlock(col, blockSize);
                                }
                                writeToFile(sum / attempts, "Block Multiplication average time: ", "results_java.txt");
                            }
                        }
                        break;

                    default:
                        System.out.println("Invalid selection.");
                        break;
                }
            }
        }

        //scanner.close();
    //}

}

