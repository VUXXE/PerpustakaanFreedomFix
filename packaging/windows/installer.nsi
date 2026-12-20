Unicode true
!include "MUI2.nsh"
!include "x64.nsh"
!define APP "Perpustakaan Freedom"
!define UNINSTALL_KEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\PerpustakaanFreedom"
Name "${APP}"
OutFile "${STAGE}/../PerpustakaanFreedom-Setup.exe"
InstallDir "$LOCALAPPDATA\Programs\PerpustakaanFreedom"
RequestExecutionLevel user
SetCompressor /SOLID lzma
!define MUI_ICON "${STAGE}/freedom.ico"
!define MUI_UNICON "${STAGE}/freedom.ico"
!define MUI_WELCOMEPAGE_TEXT "Perpustakaan Freedom akan dipasang untuk akun Windows Anda. Tutup aplikasi sebelum memperbarui.$\r$\n$\r$\nJava dan SQLite sudah disertakan. Data disimpan di folder terpisah dan tetap tersedia setelah pembaruan."
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_INSTFILES
!define MUI_FINISHPAGE_RUN "$INSTDIR\PerpustakaanFreedom.exe"
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_LANGUAGE "Indonesian"

Function .onInit
    ${IfNot} ${RunningX64}
        MessageBox MB_ICONSTOP "Aplikasi ini memerlukan Windows 64-bit." /SD IDOK
        Abort
    ${EndIf}
FunctionEnd

Section
    SetOutPath "$INSTDIR"
    File "${STAGE}/PerpustakaanFreedom.exe"
    File /r "${STAGE}/runtime"
    File /r "${STAGE}/lib"
    WriteUninstaller "$INSTDIR\Uninstall.exe"
    CreateShortcut "$DESKTOP\${APP}.lnk" "$INSTDIR\PerpustakaanFreedom.exe"
    CreateShortcut "$SMPROGRAMS\${APP}.lnk" "$INSTDIR\PerpustakaanFreedom.exe"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayName" "${APP}"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayVersion" "1.0"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "DisplayIcon" "$INSTDIR\PerpustakaanFreedom.exe"
    WriteRegStr HKCU "${UNINSTALL_KEY}" "UninstallString" '"$INSTDIR\Uninstall.exe"'
    WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoModify" 1
    WriteRegDWORD HKCU "${UNINSTALL_KEY}" "NoRepair" 1
SectionEnd

Section "Uninstall"
    IfFileExists "$INSTDIR\PerpustakaanFreedom.exe" +2
    Abort
    RMDir /r "$LOCALAPPDATA\PerpustakaanFreedom\camera-cache"
    Delete "$DESKTOP\${APP}.lnk"
    Delete "$SMPROGRAMS\${APP}.lnk"
    DeleteRegKey HKCU "${UNINSTALL_KEY}"
    Delete "$INSTDIR\PerpustakaanFreedom.exe"
    Delete "$INSTDIR\Uninstall.exe"
    RMDir /r "$INSTDIR\runtime"
    RMDir /r "$INSTDIR\lib"
    RMDir "$INSTDIR"
SectionEnd
