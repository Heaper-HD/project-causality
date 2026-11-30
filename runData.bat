@echo off
cd /d "%-dp0"

echo Regenerating models from the appearance files...
echo The first run downloads dependencies and can take several minutes.
echo.

call gradlew.bat runData --console=plain

echo.
if errorLevel 1 (
    echo =================================================
    echo  FAILED. Send the text about to the developer.
    echo =================================================
) else (
    echo =================================================
    echo  Done. Models regenerated.
    echo  See missing_textures.txt for what's left.
    echo =================================================
    start "" "art\missing_textures.txt"
)

pause