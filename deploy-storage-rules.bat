@echo off
echo ========================================
echo Deploy Firebase Storage Rules
echo ========================================
echo.

echo Deploying storage rules...
cmd /c "firebase deploy --only storage"

echo.
echo ========================================
echo Deployment complete!
echo.
echo Please check Firebase Console to verify:
echo https://console.firebase.google.com/project/friendzy-68a48/storage/rules
echo ========================================
pause
