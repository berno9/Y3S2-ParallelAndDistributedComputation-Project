#!/bin/bash

# File name of the C++ source code
SOURCE_FILE="matrix_mul.cpp"

# Output file (executable name)
EXECUTABLE="matrix_mul"

# Compile the C++ program
g++ -fopenmp -O2 -o $EXECUTABLE $SOURCE_FILE -lpapi

# Check if compilation was successful
if [ $? -eq 0 ]; then
    echo "Compilation successful!"
    # Run the compiled program
    ./$EXECUTABLE
else
    echo "Compilation failed."
fi

