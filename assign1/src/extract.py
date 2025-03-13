import re

filename = "results_cpp.txt"

# Function to extract execution times from the file
def extract_times(file_path):
    results = {
        "normal": {},
        "line": {},
        "omp_4_1_normal": {}, "omp_4_2_normal": {},
        "omp_4_1_line": {}, "omp_4_2_line": {},
        "omp_8_1_normal": {}, "omp_8_2_normal": {},
        "omp_8_1_line": {}, "omp_8_2_line": {}
    }

    current_method = None
    matrix_size = None

    with open(file_path, "r") as file:
        for line in file:
            # Identify different multiplication methods
            if "Normal Multiplication" in line and "--omp" not in line:
                current_method = "normal"
            elif "Line Multiplication" in line and "--omp" not in line:
                current_method = "line"

            # OpenMP 4 Threads - First and Second Case
            elif "--omp 4 threads first case" in line:
                if "Line Multiplication" in line:
                    current_method = "omp_4_1_line"
                else:
                    current_method = "omp_4_1_normal"
            elif "--omp 4 threads second case" in line:
                if "Line Multiplication" in line:
                    current_method = "omp_4_2_line"
                else:
                    current_method = "omp_4_2_normal"

            # OpenMP 8 Threads - First and Second Case
            elif "--omp 8 threads first case" in line:
                if "Line Multiplication" in line:
                    current_method = "omp_8_1_line"
                else:
                    current_method = "omp_8_1_normal"
            elif "--omp 8 threads second case" in line:
                if "Line Multiplication" in line:
                    current_method = "omp_8_2_line"
                else:
                    current_method = "omp_8_2_normal"

            # Detect matrix size
            size_match = re.search(r"For size (\d+):", line)
            if size_match:
                matrix_size = int(size_match.group(1))

            # Extract elapsed time
            time_match = re.search(r"Average elapsed time: : ([\d.]+)", line)
            if time_match and current_method and matrix_size:
                elapsed_time = float(time_match.group(1))
                results[current_method][matrix_size] = elapsed_time      

    return results

# Compute speedup and efficiency
def compute_speedup_efficiency(results, serial_key, parallel_key, num_threads):
    output = []
    
    if serial_key not in results or parallel_key not in results:
        print(f"Error: Missing results for {serial_key} or {parallel_key}.")
        return []

    matrix_sizes = results[serial_key].keys()

    for size in matrix_sizes:
        T_serial = results[serial_key].get(size)
        T_parallel = results[parallel_key].get(size)

        if T_serial and T_parallel:
            speedup = T_serial / T_parallel
            efficiency = speedup / num_threads
            output.append(f"Size: {size}, Speedup: {speedup:.2f}, Efficiency: {efficiency:.2%}")

    return output

# Extract results from file
results = extract_times(filename)

# Compute and print results for each method
print("\n=== OpenMP 4 Threads - First Case - Normal Multiplication ===")
for line in compute_speedup_efficiency(results, "normal", "omp_4_1_normal", 4):
    print(line)

print("\n=== OpenMP 4 Threads - Second Case - Normal Multiplication ===")
for line in compute_speedup_efficiency(results, "normal", "omp_4_2_normal", 4):
    print(line)

print("\n=== OpenMP 4 Threads - First Case - Line Multiplication ===")
for line in compute_speedup_efficiency(results, "line", "omp_4_1_line", 4):
    print(line)

print("\n=== OpenMP 4 Threads - Second Case - Line Multiplication ===")
for line in compute_speedup_efficiency(results, "line", "omp_4_2_line", 4):
    print(line)

print("\n=== OpenMP 8 Threads - First Case - Normal Multiplication ===")
for line in compute_speedup_efficiency(results, "normal", "omp_8_1_normal", 8):
    print(line)

print("\n=== OpenMP 8 Threads - Second Case - Normal Multiplication ===")
for line in compute_speedup_efficiency(results, "normal", "omp_8_2_normal", 8):
    print(line)

print("\n=== OpenMP 8 Threads - First Case - Line Multiplication ===")
for line in compute_speedup_efficiency(results, "line", "omp_8_1_line", 8):
    print(line)

print("\n=== OpenMP 8 Threads - Second Case - Line Multiplication ===")
for line in compute_speedup_efficiency(results, "line", "omp_8_2_line", 8):
    print(line)