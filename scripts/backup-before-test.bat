@echo off
REM ============================================================
REM 跑真机测试前备份 EasyNote 数据
REM 背景：connectedDebugAndroidTest 会卸载重装 App，清空应用数据。
REM 用法：连接手机后双击本脚本，备份到 D:\zcode_files\temp\easynote_backup\
REM ============================================================
setlocal enabledelayedexpansion
set PKG=com.xiaojiaoyin.easynote
set ADB=adb
set OUT=D:\zcode_files\temp\easynote_backup

if not exist "%OUT%" mkdir "%OUT%"
for /f "tokens=1-6 delims=/: " %%a in ("%date% %time%") do set TS=%%a-%%b-%%c_%%d%%e

echo [1/3] 检查设备...
%ADB% devices | findstr /r "device$" >nul
if errorlevel 1 (
  echo 未检测到已连接设备，退出。
  exit /b 1
)

echo [2/3] 从手机导出数据库（db + wal）...
%ADB% exec-out "run-as %PKG% cat databases/easynote.db" > "%OUT%\easynote_%TS%.db"
%ADB% exec-out "run-as %PKG% cat databases/easynote.db-wal" > "%OUT%\easynote_%TS%.db-wal"

echo [3/3] 完成，备份位置：
dir /b "%OUT%\easynote_%TS%.db*"
echo.
echo 提示：恢复时把 .db 与 .db-wal 推回 /data/data/%PKG%/databases/ 即可。
endlocal
