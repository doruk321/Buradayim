@echo off
setlocal enabledelayedexpansion
pushd "%~dp0"
title Buradayim - Istanbul Acil Konum ve Drone Mesh Sistemi
echo ==================================================
echo   Buradayim - Derleme, OOP Testleri ve Baslatma
echo ==================================================

for /f "tokens=5" %%P in ('netstat -ano ^| findstr ":8090 " ^| findstr "LISTENING"') do (
    taskkill /F /PID %%P >nul 2>nul
)

set "JAVA_BIN="
where javac >nul 2>nul
if %errorlevel%==0 (
    for /f "delims=" %%I in ('where javac') do (
        set "JAVA_BIN=%%~dpI"
        goto :found_jdk
    )
)

for %%B in ("C:\Program Files\Eclipse Adoptium" "C:\Program Files\Java" "C:\Program Files\Microsoft" "%USERPROFILE%\.jdks") do (
    if exist "%%~B" (
        for /d %%D in ("%%~B\*") do (
            if exist "%%~D\bin\javac.exe" (
                set "JAVA_BIN=%%~D\bin\"
                goto :found_jdk
            )
        )
    )
)

for /d %%D in ("C:\Program Files\JetBrains\*") do (
    if exist "%%~D\jbr\bin\javac.exe" (
        set "JAVA_BIN=%%~D\jbr\bin\"
        goto :found_jdk
    )
)

echo [HATA] JDK bulunamadi!
pause
exit /b 1

:found_jdk
if not exist "out" mkdir "out"

"%JAVA_BIN%javac.exe" -encoding UTF-8 -d out src\com\buradayim\model\Cihaz.java src\com\buradayim\model\BazDrone.java src\com\buradayim\model\Kullanici.java src\com\buradayim\model\Vatandas.java src\com\buradayim\model\YardimCagrisi.java src\com\buradayim\model\DepremKaydi.java src\com\buradayim\servis\SistemYoneticisi.java src\com\buradayim\sunucu\WebSunucu.java src\com\buradayim\test\TestCalistirici.java src\com\buradayim\Main.java
if not "%errorlevel%"=="0" (
    echo [HATA] Derleme basarisiz!
    pause
    exit /b 1
)

echo [OK] Derleme tamamlandi. OOP ve Mesh testleri calistiriliyor...
"%JAVA_BIN%java.exe" "-Dfile.encoding=UTF-8" -cp out com.buradayim.test.TestCalistirici
if not "%errorlevel%"=="0" (
    echo [HATA] Testlerde hata olustu!
    pause
    exit /b 1
)

echo.
echo [OK] Buradayim Web Arayuzu tarayicida aciliyor (http://localhost:8090)...
"%JAVA_BIN%java.exe" "-Dfile.encoding=UTF-8" -cp out com.buradayim.Main
popd
endlocal