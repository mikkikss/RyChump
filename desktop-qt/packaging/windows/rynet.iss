#ifndef AppVersion
  #define AppVersion "1.0.3"
#endif
#ifndef Src
  #define Src "..\..\..\..\build\stage\RyChump"
#endif
#ifndef Out
  #define Out "..\..\..\..\out"
#endif

[Setup]
AppId={{8F54A31B-9C2E-4D7A-9B0E-3E7B1C9D4A52}
AppName=RyChump
AppVersion={#AppVersion}
AppVerName=RyChump {#AppVersion}
AppPublisher=mikkikss
AppPublisherURL=https://github.com/mikkikss/RyChump
VersionInfoVersion={#AppVersion}
VersionInfoProductName=RyChump
DefaultDirName={autopf}\RyChump
DefaultGroupName=RyChump
DisableProgramGroupPage=yes
DisableDirPage=auto
DisableReadyPage=yes
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
ChangesAssociations=yes
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
OutputDir={#Out}
OutputBaseFilename=RyChump-Windows-Setup
SetupIconFile=rynet.ico
UninstallDisplayIcon={app}\RyChump.exe
UninstallDisplayName=RyChump
Compression=lzma2/ultra64
SolidCompression=yes
WizardStyle=modern
WizardSizePercent=100
WizardImageFile=wizard-100.bmp,wizard-125.bmp,wizard-150.bmp,wizard-175.bmp,wizard-200.bmp,wizard-250.bmp
WizardSmallImageFile=small-100.bmp,small-125.bmp,small-150.bmp,small-175.bmp,small-200.bmp,small-250.bmp
CloseApplications=force
RestartApplications=no
ShowLanguageDialog=auto
LanguageDetectionMethod=uilanguage

[Languages]
Name: "ru"; MessagesFile: "compiler:Languages\Russian.isl"
Name: "en"; MessagesFile: "compiler:Default.isl"

[CustomMessages]
ru.RemoveData=Удалить и настройки RyChump (подписки, журналы)?
en.RemoveData=Also remove RyChump settings (subscriptions, logs)?
ru.WelcomeText=Установка RyChump {#AppVersion} — VPN-клиента на ядре ryNet в дизайне Chumpy Material 3 Expressive.%n%nНажмите «Далее», чтобы продолжить.
en.WelcomeText=This will install RyChump {#AppVersion} — a VPN client powered by ryNet core in Chumpy Material 3 Expressive design.%n%nClick Next to continue.

[Messages]
ru.WelcomeLabel2={cm:WelcomeText}
en.WelcomeLabel2={cm:WelcomeText}

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"

[InstallDelete]
Type: filesandordirs; Name: "{app}\app"
Type: filesandordirs; Name: "{app}\runtime"
Type: filesandordirs; Name: "{app}\qml"
Type: filesandordirs; Name: "{app}\platforms"
Type: filesandordirs; Name: "{app}\tls"
Type: filesandordirs; Name: "{app}\styles"
Type: filesandordirs; Name: "{app}\imageformats"
Type: filesandordirs; Name: "{app}\generic"
Type: filesandordirs; Name: "{app}\networkinformation"
Type: filesandordirs; Name: "{app}\iconengines"

[Files]
Source: "{#Src}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{autoprograms}\RyChump"; Filename: "{app}\RyChump.exe"
Name: "{autodesktop}\RyChump"; Filename: "{app}\RyChump.exe"; Tasks: desktopicon

[Registry]
Root: HKCU; Subkey: "Software\Classes\rychump"; ValueType: string; ValueData: "URL:RyChump"; Flags: uninsdeletekey
Root: HKCU; Subkey: "Software\Classes\rychump"; ValueType: string; ValueName: "URL Protocol"; ValueData: ""
Root: HKCU; Subkey: "Software\Classes\rychump\DefaultIcon"; ValueType: string; ValueData: "{app}\RyChump.exe,0"
Root: HKCU; Subkey: "Software\Classes\rychump\shell\open\command"; ValueType: string; ValueData: """{app}\RyChump.exe"" ""%1"""

[Run]
Filename: "{app}\RyChump.exe"; Description: "{cm:LaunchProgram,RyChump}"; Flags: nowait postinstall skipifsilent

[UninstallDelete]
Type: filesandordirs; Name: "{app}"

[Code]
procedure StopRyChump();
var
  Code: Integer;
begin
  Exec(ExpandConstant('{sys}\taskkill.exe'), '/F /T /IM RyChump.exe', '', SW_HIDE, ewWaitUntilTerminated, Code);
  Sleep(1500);
end;

function PrepareToInstall(var NeedsRestart: Boolean): String;
begin
  StopRyChump();
  Result := '';
end;

procedure CurStepChanged(CurStep: TSetupStep);
var
  Key: String;
begin
  Key := 'Software\Microsoft\Windows\CurrentVersion\Run';
  if (CurStep = ssPostInstall) and RegValueExists(HKCU, Key, 'RyChump') then
    RegWriteStringValue(HKCU, Key, 'RyChump', '"' + ExpandConstant('{app}\RyChump.exe') + '" --autostart');
end;

procedure RemoveElevated();
var
  Code: Integer;
  Cmd: String;
begin
  if not DirExists(ExpandConstant('{commonpf64}\RyChump')) then Exit;
  Cmd := '-NoProfile -WindowStyle Hidden -Command "Get-Process rynet-core -ErrorAction SilentlyContinue | Where-Object { $_.Path -like ''*RyChump*'' } | Stop-Process -Force; ' +
    'Unregister-ScheduledTask -TaskPath ''\RyChump\'' -TaskName Core -Confirm:$false -ErrorAction SilentlyContinue; ' +
    'Remove-Item -Recurse -Force ''' + ExpandConstant('{commonpf64}\RyChump') + '''"';
  ShellExec('runas', 'powershell.exe', Cmd, '', SW_HIDE, ewWaitUntilTerminated, Code);
end;

procedure CurUninstallStepChanged(CurUninstallStep: TUninstallStep);
begin
  if CurUninstallStep = usUninstall then
  begin
    StopRyChump();
    RemoveElevated();
  end;
  if CurUninstallStep = usPostUninstall then
  begin
    if (not UninstallSilent) and (MsgBox(CustomMessage('RemoveData'), mbConfirmation, MB_YESNO or MB_DEFBUTTON2) = IDYES) then
    begin
      DelTree(ExpandConstant('{userappdata}\RyChump'), True, True, True);
      DelTree(ExpandConstant('{localappdata}\RyChump\geo'), True, True, True);
    end;
    RegDeleteValue(HKCU, 'Software\Microsoft\Windows\CurrentVersion\Run', 'RyChump');
  end;
end;
