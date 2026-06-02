@echo off
chcp 65001 >nul
cd /d %~dp0
echo === 构建前端 ===
pushd frontend
if not exist node_modules ( call npm install )
call npm run build
popd

echo === 打包后端 ===
pushd backend
call mvn clean package -DskipTests
popd

echo === 启动 ===
java -jar backend\target\china-data.jar
