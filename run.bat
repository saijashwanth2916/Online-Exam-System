@echo off

echo Cleaning old classes...
rmdir /s /q com 2>nul

echo Compiling all files together...

javac -cp "lib/mysql-connector.jar" -d . ^
src/com/exam/model/*.java ^
src/com/exam/dao/*.java ^
src/com/exam/service/*.java ^
src/com/exam/thread/*.java ^
src/com/exam/util/*.java ^
src/com/exam/main/*.java

echo Running...

java -cp ".;lib/mysql-connector.jar" com.exam.main.ExamServer

pause