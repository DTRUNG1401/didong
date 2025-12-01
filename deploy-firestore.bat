@echo off
echo ========================================
echo Deploy Firestore Rules and Indexes
echo ========================================
echo.

echo Checking Firebase CLI...
firebase --version >nul 2>&1
if errorlevel 1 (
    echo ERROR: Firebase CLI not found!
    echo Please install: npm install -g firebase-tools
    pause
    exit /b 1
)

echo.
echo Deploying Firestore rules and indexes...
firebase deploy --only firestore

echo.
echo ========================================
echo Deployment complete!
echo.
echo Please check Firebase Console to verify:
echo 1. Go to Firestore Database ^> Indexes
echo 2. Wait for indexes to be "Enabled"
echo 3. This may take 5-10 minutes
echo ========================================
pause
