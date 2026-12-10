@echo off
rem 批处理所在目录映射到项目配置目录
mklink /J "D:\bwdevopt\booway\test" %~dp0
pause
