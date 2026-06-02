@echo off
chcp 65001 >nul
echo === China Data 开发模式 ===
echo.
echo 1) 启动后端(端口 8080)
echo 2) 启动前端(端口 5173)
echo.
echo 注意:请在两个独立的终端分别运行 backend\mvn spring-boot:run 和 frontend\npm run dev
echo 浏览器访问  http://localhost:5173
pause
