#!/bin/sh
mkdir -p bin
javac -encoding UTF-8 -d bin -sourcepath src src/splitter/Main.java src/splitter/storage/SampleData.java || exit 1
mkdir -p bin/splitter/gui/fonts && cp src/splitter/gui/fonts/* bin/splitter/gui/fonts/
java -cp bin splitter.Main
