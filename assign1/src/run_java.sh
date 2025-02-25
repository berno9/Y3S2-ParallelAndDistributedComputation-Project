#!/bin/bash

# File name of the C++ source code
SOURCE_FILE="MatrixMultiplication.java"

# Output file (executable name)
EXECUTABLE="MatrixMultiplication"

# Compile the C++ program
javac $SOURCE_FILE

# Check if compilation was successful
if [ $? -eq 0 ]; then
    echo "Compilation successful!"
    # Run the compiled program
    java $EXECUTABLE
else
    echo "Compilation failed."
fi

