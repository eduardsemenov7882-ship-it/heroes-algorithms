@echo off
setlocal
cd /d "%~dp0"
set "LIB=libs\heroes_task_lib-1.0-SNAPSHOT.jar"
if exist build\classes rmdir /s /q build\classes
if exist build\test-classes rmdir /s /q build\test-classes
mkdir build\classes
mkdir build\test-classes
javac --release 17 -encoding UTF-8 -cp "%LIB%" -d build\classes src\programs\GeneratePresetImpl.java src\programs\SimulateBattleImpl.java src\programs\SuitableForAttackUnitsFinderImpl.java src\programs\UnitTargetPathFinderImpl.java
if errorlevel 1 exit /b 1
javac --release 17 -encoding UTF-8 -cp "%LIB%;build\classes" -d build\test-classes tests\AlgorithmTests.java
if errorlevel 1 exit /b 1
java -cp "%LIB%;build\classes;build\test-classes" AlgorithmTests
if errorlevel 1 exit /b 1
jar --create --file build\obf.jar -C build\classes .
if errorlevel 1 exit /b 1
echo Ready: build\obf.jar
