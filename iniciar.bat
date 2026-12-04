@echo off
cd /d "%~dp0"
set "PATH_FX=C:\Users\Osiel Plan\Documents\eclipse\javafx-sdk-21.0.12\lib"
java --module-path "%PATH_FX%" --add-modules javafx.controls,javafx.fxml,javafx.graphics -jar "AplicacionPuntoVenta.jar"
pause