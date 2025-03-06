#include <stdio.h>
#include <iostream>
#include <iomanip>
#include <time.h>
#include <cstdlib>
#include <papi.h>
#include <fstream>
#include <string>
#include <omp.h>

using namespace std;

#define SYSTEMTIME clock_t

void writeToFile(double result, const std::string& message, const std::string& filename) {
    std::ofstream outFile(filename, std::ios::app); // Open in append mode

    if (outFile.is_open()) {
        outFile << message; 
		if (result != -1) {
			outFile << ": " << std::fixed << std::setprecision(3) << result << std::endl;
		} else {
			outFile << std::endl;
		}
        outFile.close();
    } else {
        std::cerr << "Error opening file!" << std::endl;
    }
}

void writeToFileLL(long long result, const std::string& message, const std::string& filename) {
    std::ofstream outFile(filename, std::ios::app); // Open in append mode

    if (outFile.is_open()) {
        outFile << message << ": " << result << std::endl;
        outFile.close();
    } else {
        std::cerr << "Error opening file!" << std::endl;
    }
}

void clearFile(const std::string& filename) {
    std::ofstream outFile(filename, std::ios::trunc); // Open in truncate mode
    if (outFile.is_open()) {
        outFile.close();
        std::cout << "File '" << filename << "' has been cleared.\n";
    } else {
        std::cerr << "Error opening file!\n";
    }
}

 
double OnMult(int m_ar, int m_br) 
{
	
	SYSTEMTIME Time1, Time2;
	
	char st[100];
	double temp;
	int i, j, k;

	double *pha, *phb, *phc;
	

		
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
	phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
	phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

	for(i=0; i<m_ar; i++)
		for(j=0; j<m_ar; j++)
			pha[i*m_ar + j] = (double)1.0;



	for(i=0; i<m_br; i++)
		for(j=0; j<m_br; j++)
			phb[i*m_br + j] = (double)(i+1);



    Time1 = clock();

	for(i=0; i<m_ar; i++)
	{	for( j=0; j<m_br; j++)
		{	temp = 0;
			for( k=0; k<m_ar; k++)
			{	
				temp += pha[i*m_ar+k] * phb[k*m_br+j];
			}
			phc[i*m_ar+j]=temp;
		}
	}


    Time2 = clock();
	/*sprintf(st, "Time for normal multiplication: %3.3f seconds\n", (double)(Time2 - Time1) / CLOCKS_PER_SEC);
	cout << st;*/

	// display 10 elements of the result matrix tto verify correctness
	/*cout << "Result matrix: " << endl;
	for(i=0; i<1; i++)
	{	for(j=0; j<min(10,m_br); j++)
			cout << phc[j] << " ";
	}
	cout << endl;*/

    free(pha);
    free(phb);
    free(phc);
	
	return double(Time2 - Time1) / CLOCKS_PER_SEC;
}

// add code here for line x line matriz multiplication
double OnMultLine(int m_ar, int m_br)
{
    SYSTEMTIME Time1, Time2;
    char st[100];
    double *pha, *phb, *phc;
    
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    // Initialize matrices
    for (int i = 0; i < m_ar; i++)
        for (int j = 0; j < m_ar; j++)
            pha[i * m_ar + j] = 1.0;
    
    for (int i = 0; i < m_br; i++)
        for (int j = 0; j < m_br; j++)
            phb[i * m_br + j] = (double)(i + 1);
    
    Time1 = clock();
    
    // Line-by-line multiplication
    for (int i = 0; i < m_ar; i++) {
        for (int k = 0; k < m_br; k++) {
            double elem = pha[i * m_ar + k];
            for (int j = 0; j < m_br; j++) {
                phc[i * m_ar + j] += elem * phb[k * m_br + j];
            }
        }
    }
    
    Time2 = clock();
    /*sprintf(st, "Time for line multiplication: %3.3f seconds\n", (double)(Time2 - Time1) / CLOCKS_PER_SEC);
    cout << st;*/
    
    // Display 10 elements of the result matrix to verify correctness
    /*cout << "Result matrix: " << endl;
    for (int i = 0; i < 1; i++) {
        for (int j = 0; j < min(10, m_br); j++)
            cout << phc[j] << " ";
    }
    cout << endl;*/
    
    free(pha);
    free(phb);
    free(phc);

	return double(Time2 - Time1) / CLOCKS_PER_SEC;
}


// add code here for block x block matriz multiplication
double OnMultBlock(int m_ar, int m_br, int bkSize)
{
    SYSTEMTIME Time1, Time2;
    char st[100];
    double *pha, *phb, *phc;
    
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    // Initialize matrices
    for (int i = 0; i < m_ar; i++)
        for (int j = 0; j < m_ar; j++)
            pha[i * m_ar + j] = 1.0;
    
    for (int i = 0; i < m_br; i++)
        for (int j = 0; j < m_br; j++)
            phb[i * m_br + j] = (double)(i + 1);
    
    Time1 = clock();
    
    // Block multiplication
    for (int bi = 0; bi < m_ar; bi += bkSize) {
        for (int bj = 0; bj < m_br; bj += bkSize) {
            for (int bk = 0; bk < m_ar; bk += bkSize) {
                for (int i = bi; i < min(bi + bkSize, m_ar); i++) {
                    for (int j = bj; j < min(bj + bkSize, m_br); j++) {
                        double temp = 0;
                        for (int k = bk; k < min(bk + bkSize, m_ar); k++) {
                            temp += pha[i * m_ar + k] * phb[k * m_br + j];
                        }
                        phc[i * m_ar + j] += temp;
                    }
                }
            }
        }
    }
    
    Time2 = clock();
    /*sprintf(st, "Time: %3.3f seconds\n", (double)(Time2 - Time1) / CLOCKS_PER_SEC);
    cout << st;*7
    
    // Display 10 elements of the result matrix to verify correctness
    /*cout << "Result matrix: " << endl;
    for (int i = 0; i < 1; i++) {
        for (int j = 0; j < min(10, m_br); j++) {
            cout << phc[j] << " ";
        }
    }
    cout << endl;*/
    
    free(pha);
    free(phb);
    free(phc);

    return double(Time2 - Time1) / CLOCKS_PER_SEC;
}

/////////

void OnMultParallel(int m_ar, int m_br)
{
    //SYSTEMTIME Time1, Time2;
    //char st[100];
    double *pha, *phb, *phc;
    
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    // Initialize matrices
    for (int i = 0; i < m_ar; i++)
        for (int j = 0; j < m_ar; j++)
            pha[i * m_ar + j] = 1.0;
    
    for (int i = 0; i < m_br; i++)
        for (int j = 0; j < m_br; j++)
            phb[i * m_br + j] = (double)(i + 1);
    
    double start = omp_get_wtime();

    #pragma omp parallel 
    for (int i = 0; i < m_ar; i++) {
        for (int j = 0; j < m_br; j++) {
            double temp = 0;
            #pragma omp for
            for (int k = 0; k < m_ar; k++) {
                temp += pha[i * m_ar + k] * phb[k * m_br + j];
            }
            phc[i * m_ar + j] = temp;
        }
    }
    
    
    double end = omp_get_wtime();
    double elapsedTime = end - start;
    long long flops = 2LL * m_ar * m_ar * m_ar;
    double mFlops = (flops / elapsedTime) / 1e6;

    writeToFile(elapsedTime, "Elapsed time: ", "results_cpp.txt");
    writeToFileLL(mFlops, "MFlops: ", "results_cpp.txt");

    free(pha);
    free(phb);
    free(phc);

}

void OnMultLineParallel(int m_ar, int m_br)
{
    //SYSTEMTIME Time1, Time2;
    //char st[100];
    double *pha, *phb, *phc;
    
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    // Initialize matrices
    for (int i = 0; i < m_ar; i++)
        for (int j = 0; j < m_ar; j++)
            pha[i * m_ar + j] = 1.0;
    
    for (int i = 0; i < m_br; i++)
        for (int j = 0; j < m_br; j++)
            phb[i * m_br + j] = (double)(i + 1);
    
    double start = omp_get_wtime();

    #pragma omp parallel 
    for (int i = 0; i < m_ar; i++) {
        for (int k = 0; k < m_br; k++) {
            double elem = pha[i * m_ar + k];
            #pragma omp for
            for (int j = 0; j < m_br; j++) {
                phc[i * m_ar + j] += elem * phb[k * m_br + j];
            }
        }
    }
    
    double end = omp_get_wtime();
    double elapsedTime = end - start;
    long long flops = 2LL * m_ar * m_ar * m_ar;
    double mFlops = (flops / elapsedTime) / 1e6;

    writeToFile(elapsedTime, "Elapsed time: ", "results_cpp.txt");
    writeToFileLL(mFlops, "MFlops: ", "results_cpp.txt");
    
    free(pha);
    free(phb);
    free(phc);
}

void OnMultParallel1(int m_ar, int m_br)
{
    //SYSTEMTIME Time1, Time2;
    //char st[100];
    double *pha, *phb, *phc;
    
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    // Initialize matrices
    for (int i = 0; i < m_ar; i++)
        for (int j = 0; j < m_ar; j++)
            pha[i * m_ar + j] = 1.0;
    
    for (int i = 0; i < m_br; i++)
        for (int j = 0; j < m_br; j++)
            phb[i * m_br + j] = (double)(i + 1);
    
    double start = omp_get_wtime();

    // Parallelized standard matrix multiplication
    #pragma omp parallel for collapse(2)
    for (int i = 0; i < m_ar; i++) {
        for (int j = 0; j < m_br; j++) {
            double temp = 0;
            for (int k = 0; k < m_ar; k++) {
                temp += pha[i * m_ar + k] * phb[k * m_br + j];
            }
            phc[i * m_ar + j] = temp;
        }
    }
    
    double end = omp_get_wtime();
    double elapsedTime = end - start;
    long long flops = 2LL * m_ar * m_ar * m_ar;
    double mFlops = (flops / elapsedTime) / 1e6;

    writeToFile(elapsedTime, "Elapsed time: ", "results_cpp.txt");
    writeToFileLL(mFlops, "MFlops: ", "results_cpp.txt");

    free(pha);
    free(phb);
    free(phc);

}

void OnMultLineParallel1(int m_ar, int m_br)
{
    //SYSTEMTIME Time1, Time2;
    //char st[100];
    double *pha, *phb, *phc;
    
    pha = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phb = (double *)malloc((m_ar * m_ar) * sizeof(double));
    phc = (double *)malloc((m_ar * m_ar) * sizeof(double));

    // Initialize matrices
    for (int i = 0; i < m_ar; i++)
        for (int j = 0; j < m_ar; j++)
            pha[i * m_ar + j] = 1.0;
    
    for (int i = 0; i < m_br; i++)
        for (int j = 0; j < m_br; j++)
            phb[i * m_br + j] = (double)(i + 1);
    
    double start = omp_get_wtime();
    
    // Line-by-line multiplication
    #pragma omp parallel for
    for (int i = 0; i < m_ar; i++) {
        for (int k = 0; k < m_br; k++) {
            double elem = pha[i * m_ar + k];
            for (int j = 0; j < m_br; j++) {
                phc[i * m_ar + j] += elem * phb[k * m_br + j];
            }
        }
    }
    
    double end = omp_get_wtime();
    double elapsedTime = end - start;
    long long flops = 2LL * m_ar * m_ar * m_ar;
    double mFlops = (flops / elapsedTime) / 1e6;

    writeToFile(elapsedTime, "Elapsed time: ", "results_cpp.txt");
    writeToFileLL(mFlops, "MFlops: ", "results_cpp.txt");
    
    free(pha);
    free(phb);
    free(phc);
}

//////

void handle_error (int retval)
{
  printf("PAPI error %d: %s\n", retval, PAPI_strerror(retval));
  exit(1);
}

void init_papi() {
  int retval = PAPI_library_init(PAPI_VER_CURRENT);
  if (retval != PAPI_VER_CURRENT && retval < 0) {
    printf("PAPI library version mismatch!\n");
    exit(1);
  }
  if (retval < 0) handle_error(retval);

  std::cout << "PAPI Version Number: MAJOR: " << PAPI_VERSION_MAJOR(retval)
            << " MINOR: " << PAPI_VERSION_MINOR(retval)
            << " REVISION: " << PAPI_VERSION_REVISION(retval) << "\n";
}


int main (int argc, char *argv[])
{
	//clearFile("results_c++.txt");
    clearFile("results_cpp.txt");
	int attempts = 5;

	char c;
	int lin, col, blockSize;
	int op;
	
	int EventSet = PAPI_NULL;
  	long long values[2];
  	int ret;

    int num_threads = 8;
    omp_set_num_threads(num_threads);

	ret = PAPI_library_init( PAPI_VER_CURRENT );
	if ( ret != PAPI_VER_CURRENT )
		std::cout << "FAIL" << endl;


	ret = PAPI_create_eventset(&EventSet);
		if (ret != PAPI_OK) cout << "ERROR: create eventset" << endl;


	ret = PAPI_add_event(EventSet,PAPI_L1_DCM );
	if (ret != PAPI_OK) cout << "ERROR: PAPI_L1_DCM" << endl;


	ret = PAPI_add_event(EventSet,PAPI_L2_DCM);
	if (ret != PAPI_OK) cout << "ERROR: PAPI_L2_DCM" << endl;


	op=1;
	do {
		cout << endl << "1. Multiplication" << endl;
		cout << "2. Line Multiplication" << endl;
		cout << "3. Block Multiplication" << endl;
        cout << "4. Parallel Multiplication" << endl;
		cout << "5. Parallel Line Multiplication" << endl;
        cout << "6. Parallel Multiplication 2" << endl;
		cout << "7. Parallel Line Multiplication 2" << endl;
		cout << "Selection?: ";
		cin >>op;
		if (op == 0)
			break;


		// Start counting
		//ret = PAPI_start(EventSet);
		//if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;

		switch (op) {
			case 1: 
				for (int col = 600; col <= 3000; col += 400) {
					values[0] = 0;
					values[1] = 0;
					writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_c++.txt");
					ret = PAPI_start(EventSet);
					if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
					double sum = 0.0;
					for (int i = 0; i < attempts; i++) {
						sum += OnMult(col, col);
					}
					writeToFile(sum / attempts, "Multiplication average time: ", "results_c++.txt");
					ret = PAPI_stop(EventSet, values);
					if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
					writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_c++.txt");
					writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_c++.txt");
				}
				break;
			case 2:
				for (int col = 600; col <= 3000; col += 400) {
					values[0] = 0;
					values[1] = 0;
					writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_c++.txt");
					ret = PAPI_start(EventSet);
					if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
					double sum = 0.0;
					for (int i = 0; i < attempts; i++) {
						sum += OnMultLine(col, col);
					}
					writeToFile(sum / attempts, "Line Multiplication average time: ", "results_c++.txt");
					ret = PAPI_stop(EventSet, values);
					if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
					writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_c++.txt");
					writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_c++.txt");
				}
				for (int col = 4096; col <= 10240; col += 2048) {
					values[0] = 0;
					values[1] = 0;
					writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_c++.txt");
					ret = PAPI_start(EventSet);
					if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
					double sum = 0.0;
					for (int i = 0; i < attempts; i++) {
						sum += OnMultLine(col, col);
					}
					writeToFile(sum / attempts, "Line Multiplication average time: ", "results_c++.txt");
					ret = PAPI_stop(EventSet, values);
					if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
					writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_c++.txt");
					writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_c++.txt");
				}
				break;
			case 3:
				for (int blockSize = 128; blockSize <= 1024; blockSize += 128) {
					for (int col = 4096; col <= 10240; col += 2048) {
						values[0] = 0;
						values[1] = 0;
						writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_c++.txt");
						ret = PAPI_start(EventSet);
						if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
						double sum = 0.0;
						for (int i = 0; i < attempts; i++) {
							sum += OnMultBlock(col, col, blockSize);
						}
						writeToFile(sum / attempts, "Block Multiplication average time: ", "results_c++.txt");
						ret = PAPI_stop(EventSet, values);
						if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
						writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_c++.txt");
						writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_c++.txt");
					}
				}
				break;

            case 4: 
				for (int col = 600; col <= 3000; col += 400) {
					values[0] = 0;
					values[1] = 0;
					writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_cpp.txt");
					ret = PAPI_start(EventSet);
					if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
                    OnMultParallel(col, col);
					/*double sum = 0.0;
					for (int i = 0; i < attempts; i++) {
						sum += OnMultParallel(col, col);
					}
					writeToFile(sum / attempts, "Multiplication average time: ", "results_c++.txt");*/
					ret = PAPI_stop(EventSet, values);
					if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
					writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_cpp.txt");
					writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_cpp.txt");
				}
				break;
			case 5:
				for (int col = 600; col <= 3000; col += 400) {
					values[0] = 0;
					values[1] = 0;
					writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_cpp.txt");
					ret = PAPI_start(EventSet);
					if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
                    OnMultLineParallel(col, col);
					/*double sum = 0.0;
					for (int i = 0; i < attempts; i++) {
						sum += OnMultLineParallel(col, col);
					}
					writeToFile(sum / attempts, "Line Multiplication average time: ", "results_c++.txt");*/
					ret = PAPI_stop(EventSet, values);
					if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
					writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_cpp.txt");
					writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_cpp.txt");
				}
				for (int col = 4096; col <= 10240; col += 2048) {
					values[0] = 0;
					values[1] = 0;
					writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_cpp.txt");
					ret = PAPI_start(EventSet);
					if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
                    OnMultLineParallel(col, col);
					/*double sum = 0.0;
					for (int i = 0; i < attempts; i++) {
						sum += OnMultLineParallel(col, col);
					}
					writeToFile(sum / attempts, "Line Multiplication average time: ", "results_cpp.txt");*/
					ret = PAPI_stop(EventSet, values);
					if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
					writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_cpp.txt");
					writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_cpp.txt");
				}
				break;    
            
            case 6: 
				for (int col = 600; col <= 3000; col += 400) {
					values[0] = 0;
					values[1] = 0;
					writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_cpp.txt");
					ret = PAPI_start(EventSet);
					if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
                    OnMultParallel1(col, col);
					/*double sum = 0.0;
					for (int i = 0; i < attempts; i++) {
						sum += OnMultParallel(col, col);
					}
					writeToFile(sum / attempts, "Multiplication average time: ", "results_c++.txt");*/
					ret = PAPI_stop(EventSet, values);
					if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
					writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_cpp.txt");
					writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_cpp.txt");
				}
				break;
			case 7:
				for (int col = 600; col <= 3000; col += 400) {
					values[0] = 0;
					values[1] = 0;
					writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_cpp.txt");
					ret = PAPI_start(EventSet);
					if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
                    OnMultLineParallel1(col, col);
					/*double sum = 0.0;
					for (int i = 0; i < attempts; i++) {
						sum += OnMultLineParallel(col, col);
					}
					writeToFile(sum / attempts, "Line Multiplication average time: ", "results_c++.txt");*/
					ret = PAPI_stop(EventSet, values);
					if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
					writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_cpp.txt");
					writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_cpp.txt");
				}
				for (int col = 4096; col <= 10240; col += 2048) {
					values[0] = 0;
					values[1] = 0;
					writeToFile(-1, "For size " + std::to_string(col) + ": ", "results_cpp.txt");
					ret = PAPI_start(EventSet);
					if (ret != PAPI_OK) cout << "ERROR: Start PAPI" << endl;
                    OnMultLineParallel1(col, col);
					/*double sum = 0.0;
					for (int i = 0; i < attempts; i++) {
						sum += OnMultLineParallel(col, col);
					}
					writeToFile(sum / attempts, "Line Multiplication average time: ", "results_cpp.txt");*/
					ret = PAPI_stop(EventSet, values);
					if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
					writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_cpp.txt");
					writeToFileLL(values[1] / attempts, "L2 DCM: ", "results_cpp.txt");
				}
				break; 
		}

  		//ret = PAPI_stop(EventSet, values);
  		//if (ret != PAPI_OK) cout << "ERROR: Stop PAPI" << endl;
  		//printf("L1 DCM: %lld \n",values[0]);
  		//printf("L2 DCM: %lld \n",values[1]);
		//writeToFileLL(values[0] / attempts, "L1 DCM: ", "results_c++.txt");
		//writeToFileLL(values[1] / attempts, "L1 DCM: ", "results_c++.txt");

		ret = PAPI_reset( EventSet );
		if ( ret != PAPI_OK )
			std::cout << "FAIL reset" << endl; 

	}while (op != 0);

	ret = PAPI_remove_event( EventSet, PAPI_L1_DCM );
	if ( ret != PAPI_OK )
		std::cout << "FAIL remove event" << endl; 

	ret = PAPI_remove_event( EventSet, PAPI_L2_DCM );
	if ( ret != PAPI_OK )
		std::cout << "FAIL remove event" << endl; 

	ret = PAPI_destroy_eventset( &EventSet );
	if ( ret != PAPI_OK )
		std::cout << "FAIL destroy" << endl;

}
