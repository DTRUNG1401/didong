@echo off
echo ========================================
echo Deploying Firestore indexes...
echo ========================================
echo.

echo Step 1: Setting active project to friendzy-68a48...
firebase use friendzy-68a48
if errorlevel 1 (
    echo.
    echo ERROR: Failed to set project. Make sure you are logged in:
    echo   firebase login
    pause
    exit /b 1
)

echo.
echo Step 2: Deploying indexes...
firebase deploy --only firestore:indexes
if errorlevel 1 (
    echo.
    echo ERROR: Failed to deploy indexes.
    pause
    exit /b 1
)

echo.
echo ========================================
echo Indexes deployed successfully!
echo Please wait a few minutes for indexes to be built.
echo Check status in Firebase Console: Firestore Database ^> Indexes
echo ========================================
pause

