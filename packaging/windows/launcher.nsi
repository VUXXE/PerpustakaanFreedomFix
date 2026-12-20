Unicode true
Name "Perpustakaan Freedom"
OutFile "${STAGE}/PerpustakaanFreedom.exe"
Icon "${STAGE}/freedom.ico"
RequestExecutionLevel user
SilentInstall silent
AutoCloseWindow true

Section
    SetOutPath "$EXEDIR"
    Exec '"$EXEDIR\runtime\bin\javaw.exe" "-Dfreedom.sqlite.path=$LOCALAPPDATA\PerpustakaanFreedom\perpustakaan.db" "-Dorg.bytedeco.javacpp.cachedir=$LOCALAPPDATA\PerpustakaanFreedom\camera-cache" -cp "$EXEDIR\lib\*" com.kelompok1.PerpustakaanFreedom'
    IfErrors 0 done
    MessageBox MB_ICONSTOP "Aplikasi tidak dapat dijalankan. Silakan instal ulang Perpustakaan Freedom."
    SetErrorLevel 1
    done:
SectionEnd
