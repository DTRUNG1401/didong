@echo off
echo ========================================
echo Checking Firebase Setup
echo ========================================
echo.

echo [1/4] Checking Node.js...
node --version >nul 2>&1
if errorlevel 1 (
    echo ❌ Node.js NOT installed
    echo    Please install from: https://nodejs.org/
    set NODE_OK=0
) else (
    for /f "tokens=*" %%i in ('node --version') do set NODE_VERSION=%%i
    echo ✅ Node.js installed: %NODE_VERSION%
    set NODE_OK=1
)

echo.
echo [2/4] Checking npm...
npm --version >nul 2>&1
if errorlevel 1 (
    echo ❌ npm NOT installed
    set NPM_OK=0
) else (
    for /f "tokens=*" %%i in ('npm --version') do set NPM_VERSION=%%i
    echo ✅ npm installed: %NPM_VERSION%
    set NPM_OK=1
)

echo.
echo [3/4] Checking Firebase CLI...
firebase --version >nul 2>&1
if errorlevel 1 (
    echo ❌ Firebase CLI NOT installed
    echo.
    if %NPM_OK%==1 (
        echo To install Firebase CLI, run:
        echo    npm install -g firebase-tools
    )
    set FIREBASE_OK=0
) else (
    for /f "tokens=*" %%i in ('firebase --version') do set FIREBASE_VERSION=%%i
    echo ✅ Firebase CLI installed: %FIREBASE_VERSION%
    set FIREBASE_OK=1
)

echo.
echo [4/4] Checking Firebase login...
if %FIREBASE_OK%==1 (
    firebase projects:list >nul 2>&1
    if errorlevel 1 (
        echo ❌ Not logged in to Firebase
        echo.
        echo To login, run:
        echo    firebase login
    ) else (
        echo ✅ Logged in to Firebase
        echo.
        echo Your Firebase projects:
        firebase projects:list
    )
)

echo.
echo ========================================
echo Summary
echo ========================================
if %NODE_OK%==1 if %NPM_OK%==1 if %FIREBASE_OK%==1 (
    echo ✅ All requirements met!
    echo.
    echo You can now deploy Firestore indexes:
    echo    firebase deploy --only firestore:indexes
    echo.
    echo Or run:
    echo    deploy-firestore.bat
) else (
    echo ❌ Some requirements are missing
    echo.
    echo Please install missing components and try again.
)
echo ========================================
pause
