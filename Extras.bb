;Settings and helpers that the original game doesn't have: field of view, text size, hold or toggle
;for crouching and sprinting, autosaves. The GAME tab of the options menus is at the end.

Const OPTION_TABS% = 6
Const AUTOSAVE_SUFFIX$ = " (autosave)"

Global FOV# = Min(Max(GetINIFloat(OptionFile, "options", "field of view", 90), 60), 110)
Global TextSize% = Min(Max(GetINIInt(OptionFile, "options", "text size", 0), 0), 2)
Global CrouchHold% = GetINIInt(OptionFile, "options", "hold to crouch", 0)
Global SprintToggle% = GetINIInt(OptionFile, "options", "toggle sprint", 0)
Global AutosaveMinutes% = GetINIInt(OptionFile, "options", "autosave minutes", 5)

Global Font1Small%, FontTiny%		;Font1 at the normal size, and one for the tabs
Global AATextLimit#					;if it's not 0, text in Font1 that is wider than this uses a smaller font

Global SprintOn%, CrouchHeld%
Global LastSave$					;folder of the newest save of this game
Global AutosaveTime#, AutosaveRunning%

Function SaveExtraOptions()
	PutINIValue(OptionFile, "options", "field of view", Int(FOV))
	PutINIValue(OptionFile, "options", "text size", TextSize)
	PutINIValue(OptionFile, "options", "hold to crouch", CrouchHold)
	PutINIValue(OptionFile, "options", "toggle sprint", SprintToggle)
	PutINIValue(OptionFile, "options", "autosave minutes", AutosaveMinutes)
End Function

;--------------------------------------- field of view ---------------------------------------

Function FOVZoom#()
	Return 1.0 / Tan(FOV / 2.0)
End Function

;Dark and Light are sprites in front of the camera that have to cover the whole view
Function ApplyFOV()
	CameraZoom Camera, FOVZoom()
	PositionEntity Dark, 0, 0, FOVZoom()
	PositionEntity Light, 0, 0, FOVZoom()
End Function

;--------------------------------------- text size ---------------------------------------

Function LoadTextFonts()
	Local size# = 19.0 * (GraphicHeight / 1024.0)
	Font1 = AALoadFont("GFX\font\cour\Courier New.ttf", Int(size * (1.0 + 0.15 * TextSize)), 0,0,0)
	Font1Small = Font1
	If TextSize > 0 Then Font1Small = AALoadFont("GFX\font\cour\Courier New.ttf", Int(size), 0,0,0)
	FontTiny = AALoadFont("GFX\font\cour\Courier New.ttf", Int(size * 0.74), 0,0,0)
End Function

Function FreeTextFont(fnt%)
	Local font.AAFont = Object.AAFont(fnt)
	If font = Null Then Return
	FreeFont font\lowResFont
	If font\isAA Then
		FreeTexture font\texture
		FreeImage font\backup
	EndIf
	Delete font
End Function

Function SetTextSize(size%)
	If Font1Small <> Font1 Then FreeTextFont(Font1Small)
	FreeTextFont(Font1)
	FreeTextFont(FontTiny)
	TextSize = size
	LoadTextFonts()
	AASetFont Font1
End Function

;--------------------------------------- crouching and sprinting ---------------------------------------

Function SprintDown%()
	If SprintToggle Then Return SprintOn
	Return KeyDown(KEY_SPRINT) Or PadDown(PADACT_SPRINT)
End Function

;Once per frame. One press starts sprinting, it ends with another press or when the player stops.
Function UpdateSprint()
	If Not SprintToggle Then SprintOn = False : Return
	Local hit% = KeyHit(KEY_SPRINT) Or PadHit(PADACT_SPRINT)
	If FPSfactor = 0 Then Return
	If hit Then SprintOn = Not SprintOn
	If Not (MoveKeyDown(KEY_UP) Or MoveKeyDown(KEY_DOWN) Or MoveKeyDown(KEY_LEFT) Or MoveKeyDown(KEY_RIGHT)) Then SprintOn = False
	If Stamina <= 0 Or Crouch Then SprintOn = False
End Function

Function UpdateCrouch()
	Local hit% = KeyHit(KEY_CROUCH) Or PadHit(PADACT_CROUCH)
	If Not CrouchHold Then
		CrouchHeld = False
		If hit And Playable Then Crouch = (Not Crouch)
	ElseIf KeyDown(KEY_CROUCH) Or PadDown(PADACT_CROUCH) Then
		If Playable Then Crouch = True : CrouchHeld = True
	ElseIf CrouchHeld Then
		;only stand up if the button was the reason for crouching
		CrouchHeld = False
		Crouch = False
	EndIf
End Function

;--------------------------------------- autosave ---------------------------------------

;The name of a save without the autosave part
Function BaseSaveName$(name$)
	If Right(name, Len(AUTOSAVE_SUFFIX)) = AUTOSAVE_SUFFIX Then Return Left(name, Len(name) - Len(AUTOSAVE_SUFFIX))
	Return name
End Function

;Saves into a slot of its own, where quick saving is allowed and nothing is chasing the player
Function UpdateAutosave()
	If AutosaveMinutes = 0 Or FPSfactor = 0 Then Return
	AutosaveTime = AutosaveTime + FPSfactor / 70.0
	If AutosaveTime < AutosaveMinutes * 60 Then Return
	
	If SelectedDifficulty\saveType <> SAVEANYWHERE Or SelectedDifficulty\permaDeath Then Return
	If KillTimer < 0 Or FallTimer < 0 Or (Not CanSave) Or QuickLoadPercent > -1 Then Return
	If HeartBeatVolume > 0 Then Return
	
	Local room$ = PlayerRoom\RoomTemplate\Name
	If room = "173" Or room = "gatea" Or (room = "exit1" And EntityY(Collider) > 1040.0 * RoomScale) Then Return
	If Curr173 <> Null Then
		If EntityDistance(Collider, Curr173\Collider) < 8.0 Then Return
	EndIf
	
	AutosaveRunning = True
	SaveGame(SavePath + CurrSave + AUTOSAVE_SUFFIX + "\")
	AutosaveRunning = False
End Function

;--------------------------------------- options ---------------------------------------

Function OptionTabName$(tab%)
	Select tab
		Case 0 : Return "GRAPHICS"
		Case 1 : Return "AUDIO"
		Case 2 : Return "CONTROLS"
		Case 3 : Return "ADVANCED"
		Case 4 : Return "CONTROLLER"
		Case 5 : Return "GAME"
	End Select
	Return ""
End Function

;The tabs of both options menus, as wide as their names need. Returns the selected one, counted from 0.
Function OptionTabs%(x#, y#, width#, height#, current%)
	Local i%, total#, w#, s# = MenuScale, selected% = current
	
	AASetFont FontTiny
	For i = 0 To OPTION_TABS - 1
		total = total + AAStringWidth(OptionTabName(i))
	Next
	For i = 0 To OPTION_TABS - 1
		AASetFont FontTiny
		w = AAStringWidth(OptionTabName(i)) + (width - total) / OPTION_TABS
		If i = current Then
			Color 0, 255, 0
			Rect(x - 2 * s, y - 5 * s, w + 4 * s, height + 10 * s, True)
		EndIf
		If DrawButton(x + 2 * s, y, w - 4 * s, height, "", False) Then selected = i
		AASetFont FontTiny
		Color 255, 255, 255
		AAText(x + w / 2, y + height / 2, OptionTabName(i), True, True)
		x = x + w
	Next
	AASetFont Font1
	Return PadTab(selected, OPTION_TABS)
End Function

;sx and sw are the position and the width of the slider
Function DrawGameOptions(x%, y%, sx%, sw%, tx%, ty%, tw%, th%)
	Local s# = MenuScale, bw% = 170 * s, bh% = 28 * s, txt$, prev# = FOV
	
	AATextLimit = sx - x - 5 * s
	Color 255, 255, 255
	AAText(x, y, "Field of view: " + Int(FOV))
	FOV = Int(60.0 + SlideBar(sx, y, sw, (FOV - 60.0) * 2.0) / 2.0)
	If FOV <> prev And (Not MainMenuOpen) Then ApplyFOV()
	If MouseOn(sx, y, sw + 14, 20) Then DrawOptionsTooltip(tx, ty, tw, th, "fov")
	
	y = y + 42 * s
	Color 255, 255, 255
	AAText(x, y + 5 * s, "Text size:")
	Select TextSize
		Case 0 : txt = "Normal"
		Case 1 : txt = "Large"
		Case 2 : txt = "Extra large"
	End Select
	If DrawButton(sx, y, bw, bh, txt, False) Then SetTextSize((TextSize + 1) Mod 3)
	If MouseOn(sx, y, bw, bh) Then DrawOptionsTooltip(tx, ty, tw, th, "textsize")
	
	y = y + 42 * s
	Color 255, 255, 255
	AAText(x, y + 5 * s, "Crouch button:")
	txt = "Toggle" : If CrouchHold Then txt = "Hold"
	If DrawButton(sx, y, bw, bh, txt, False) Then CrouchHold = Not CrouchHold
	If MouseOn(sx, y, bw, bh) Then DrawOptionsTooltip(tx, ty, tw, th, "holdtoggle")
	
	y = y + 42 * s
	Color 255, 255, 255
	AAText(x, y + 5 * s, "Sprint button:")
	txt = "Hold" : If SprintToggle Then txt = "Toggle"
	If DrawButton(sx, y, bw, bh, txt, False) Then SprintToggle = Not SprintToggle
	If MouseOn(sx, y, bw, bh) Then DrawOptionsTooltip(tx, ty, tw, th, "holdtoggle")
	
	y = y + 42 * s
	Color 255, 255, 255
	AAText(x, y + 5 * s, "Autosave:")
	txt = "Off" : If AutosaveMinutes > 0 Then txt = "Every " + AutosaveMinutes + " min"
	If DrawButton(sx, y, bw, bh, txt, False) Then
		Select AutosaveMinutes
			Case 0 : AutosaveMinutes = 3
			Case 3 : AutosaveMinutes = 5
			Case 5 : AutosaveMinutes = 10
			Default : AutosaveMinutes = 0
		End Select
	EndIf
	If MouseOn(sx, y, bw, bh) Then DrawOptionsTooltip(tx, ty, tw, th, "autosave")
	AATextLimit = 0
End Function
