; Replacements for the Windows DLLs declared in the .decls files, used by the
; Linux build. Each function keeps the name and parameters of the original.

; -- fmod.dll: streams are looping/non-looping engine sounds.

Function FSOUND_Init%(freq%, channels%, flags%)
	Return True
End Function

Function FSOUND_Stream_Open%(filename$, mode%, memlength%)
	Local snd% = LoadSound(filename)
	If snd <> 0 And (mode And 2) <> 0 Then LoopSound snd
	Return snd
End Function

Function FSOUND_Stream_Play%(channel%, stream%)
	If stream = 0 Then Return -1
	Local chn% = PlaySound(stream)
	If chn = 0 Then Return -1
	Return chn
End Function

; The channel is stopped by FSOUND_StopSound, which is always called first.
Function FSOUND_Stream_Stop%(stream%)
	Return True
End Function

Function FSOUND_Stream_Close%(stream%)
	If stream <> 0 Then FreeSound stream
	Return True
End Function

Function FSOUND_StopSound(channel%)
	StopChannel channel
End Function

Function FSOUND_SetVolume(channel%, vol%)
	ChannelVolume channel, vol / 255.0
End Function

Function FSOUND_SetPaused(channel%, paused%)
	If paused Then
		PauseChannel channel
	Else
		ResumeChannel channel
	EndIf
End Function

Function FSOUND_IsPlaying%(channel%)
	Return ChannelPlaying(channel)
End Function

Function FSOUND_SetPan%(channel%, pan%)
	ChannelPan channel, (pan - 127.5) / 127.5
	Return True
End Function

; -- user32.dll / kernel32.dll

Function api_SetWindowLong%(hwnd%, nIndex%, dwNewLong%)
End Function

Function api_SetWindowPos%(hwnd%, hWndInsertAfter%, x%, y%, cx%, cy%, wFlags%)
End Function

; The engine keeps this property up to date. The game pauses when it is 0.
Function api_GetFocus%()
	Return SystemProperty("focus") <> "0"
End Function

Function api_GetModuleFileName%(hModule%, lpFileName%, nSize%)
	Return 0
End Function

; Only used for error reports; the fields stay zero.
Function GlobalMemoryStatus(status.MEMORYSTATUS)
End Function

; Blitz3D 1.108 command that the engine doesn't have.
Function ErrorLog$()
	Return ""
End Function

; -- BlitzMovie.dll: TODO, the startup videos are skipped for now.

Function BlitzMovie_Open%(strName$)
End Function

Function BlitzMovie_Close()
End Function

Function BlitzMovie_GetWidth%()
End Function

Function BlitzMovie_GetHeight%()
End Function

Function BlitzMovie_Play%()
End Function

Function BlitzMovie_Stop%()
End Function

Function BlitzMovie_OpenDecodeToImage%(strName$, buffer%, looping%)
End Function

; -- zlibwapi.dll: only the updater, which installs Windows builds, uses it.

Function ZlibWapi_CompressBound%(sourceLength%)
End Function

Function ZlibWapi_Compress2%(destBank%, destSize%, sourceBank%, sourceSize%, compressionLevel%)
End Function

Function ZlibWapi_UnCompress%(destBank%, destSize%, sourceBank%, sourceSize%)
End Function

Function ZlibWapi_Adler32%(adler%, sourceBuffer%, sourceLength%)
End Function

Function ZlibWapi_Crc32%(crcValue%, sourceBuffer%, sourceLength%)
End Function

Function ZlibWapi_UnzOpen%(filePath$)
End Function

Function ZlibWapi_UnzClose%(zipHandle)
End Function

Function ZlibWapi_UnzGetGlobalInfo%(zipHandle, infoBank%)
End Function

Function ZlibWapi_UnzGetGlobalComment%(zipHandle, commentBank%, commentLength%)
End Function

Function ZlibWapi_UnzLocateFile%(zipHandle%, fileName$, caseSensitive%)
End Function

Function ZlibWapi_UnzGoToFirstFile%(zipHandle%)
End Function

Function ZlibWapi_UnzGoToNextFile%(zipHandle%)
End Function

Function ZlibWapi_UnzGetCurrentFileInfo%(zipHandle%, fileInfo%, fileName%, fileNameBufferSize%, extraField%, extraFieldBufferSize%, comment%, commentBufferSize%)
End Function

Function ZlibWapi_UnzOpenCurrentFile%(zipHandle%)
End Function

Function ZlibWapi_UnzOpenCurrentFilePassword%(zipHandle%, password$)
End Function

Function ZlibWapi_UnzReadCurrentFile%(zipHandle%, buffer%, bufferLength%)
End Function

Function ZlibWapi_UnzCloseCurrentFile%(zipHandle%)
End Function

Function ZlibWapi_ZipOpen%(fileName$, appendMode%)
End Function

Function ZlibWapi_ZipClose%(zipHandle%, globalComment$)
End Function

Function ZlibWapi_ZipOpenNewFileInZip%(zipHandle%, fileName$, fileInfo%, extraFieldLocal%, extraFieldLocalSize%, extraFieldGlobal%, extraFieldGlobalSize%, comment$, method%, level%)
End Function

Function ZlibWapi_ZipOpenNewFileInZip3%(zipHandle%, fileName$, fileInfo%, extraFieldLocal%, extraFieldLocalSize%, extraFieldGlobal%, extraFieldGlobalSize%, comment$, method%, level%, raw%, windowBits%, memLevel%, strategy%, password$, crcForCrypting%)
End Function

Function ZlibWapi_ZipWriteFileInZip%(zipHandle%, fileData%, fileLength%)
End Function

Function ZlibWapi_ZipCloseFileInZip%(zipHandle%)
End Function

; -- Blitz3D 1.108 texture commands the engine doesn't have. TODO: without
; them bump maps have no effect and the texture LOD option does nothing.

Function TextureBumpEnvMat(texture%, x%, y%, envmat#)
End Function

Function TextureBumpEnvScale(texture%, envscale#)
End Function

Function TextureBumpEnvOffset(texture%, envoffset#)
End Function

Function TextureLodBias(bias#)
End Function
