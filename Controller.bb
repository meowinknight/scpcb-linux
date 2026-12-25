;Controller support.
;
;Everything the game asks a controller goes through this file. PadUpdate is called once per
;frame, the other functions report what it found:
;	- in the game, PadHit/PadDown report the actions below, PadMoveX/Y and PadLookX/Y the sticks
;	- in menus, the D-pad jumps between the buttons, sliders and slots that PadWidget was told
;	  about. The left stick does the same if PadLock is on, otherwise it moves the mouse cursor.
;	  A clicks, B goes back.

;Buttons, in the order the engine reports them. The triggers are added as two more buttons.
Const PAD_A% = 1, PAD_B% = 2, PAD_X% = 3, PAD_Y% = 4, PAD_BACK% = 5, PAD_GUIDE% = 6, PAD_START% = 7
Const PAD_L3% = 8, PAD_R3% = 9, PAD_LB% = 10, PAD_RB% = 11
Const PAD_UP% = 12, PAD_DOWN% = 13, PAD_LEFT% = 14, PAD_RIGHT% = 15, PAD_LT% = 16, PAD_RT% = 17
Const PAD_BUTTONS% = 17

;Actions
Const PADACT_USE% = 1, PADACT_PUTAWAY% = 2, PADACT_BLINK% = 3, PADACT_SPRINT% = 4
Const PADACT_CROUCH% = 5, PADACT_INV% = 6, PADACT_SAVE% = 7, PADACT_PAUSE% = 8, PADACT_DROP% = 9
Const PAD_ACTIONS% = 9

Const PAD_MAXWIDGETS% = 255

Dim PadButtonName$(PAD_BUTTONS)
Dim PadActionName$(PAD_ACTIONS), PadBind%(PAD_ACTIONS)
Dim PadRaw%(PAD_BUTTONS), PadNow%(PAD_BUTTONS), PadNew%(PAD_BUTTONS)
Dim PadWX#(PAD_MAXWIDGETS), PadWY#(PAD_MAXWIDGETS), PadWW#(PAD_MAXWIDGETS), PadWH#(PAD_MAXWIDGETS), PadWSlider%(PAD_MAXWIDGETS)
Global PadWidgets%

RestorePadNames()

Global PadEnabled% = GetINIInt(OptionFile, "controller", "enabled", 1)
Global PadSens# = GetINIFloat(OptionFile, "controller", "look sensitivity", 0.5)
Global PadInvert% = GetINIInt(OptionFile, "controller", "invert look y", 0)
Global PadLock% = GetINIInt(OptionFile, "controller", "lock onto buttons", 1)
Global PadDeadZone# = GetINIFloat(OptionFile, "controller", "dead zone", 0.2)

DefaultPadBinds()
For i% = 1 To PAD_ACTIONS
	PadBind(i) = GetINIInt(OptionFile, "controller", PadActionName(i), PadBind(i))
	If PadBind(i) < 1 Or PadBind(i) > PAD_BUTTONS Then PadBind(i) = i
Next

Global PadConnected%, PadPort%
Global PadActive%						;the controller was used more recently than the mouse or the keyboard
Global PadUI%							;a menu is open, so the controller works as a mouse
Global PadMoveX#, PadMoveY#				;left stick, Y points forward
Global PadLookX#, PadLookY#				;right stick, as degrees to turn this frame / mouselook speed
Global PadPullX#, PadPullY#				;degrees to turn the lever or knob that is being held
Global PadLocked%						;menus select buttons directly, without a cursor
Global PadNavX%, PadNavY%
Global PointerX%, PointerY%, PointerTime%	;where the mouse was last seen, and when it moved
Global PadStickX#, PadStickY#			;result of PadStick
Global PadClickButton% = PAD_A			;the button that acts as the left mouse button
Global PadMouseHit1%, PadMouseDown1%, PadMouseHit2%, PadUseHit%
Global PadSlide%						;the D-pad moves the slider under the cursor by this many steps
Global PadRebind%, PadRebindTime%		;the action that is waiting for a new button
Global PadMute%							;ignore everything until all buttons are released
Global PadSnap%							;move the cursor to the first widget of a menu that just opened
Global PadTime%, PadRepeat%
Global PadCursorX#, PadCursorY#, PadMouseX%, PadMouseY%

Function RestorePadNames()
	PadButtonName(PAD_A) = "A" : PadButtonName(PAD_B) = "B" : PadButtonName(PAD_X) = "X" : PadButtonName(PAD_Y) = "Y"
	PadButtonName(PAD_BACK) = "Back" : PadButtonName(PAD_GUIDE) = "Guide" : PadButtonName(PAD_START) = "Start"
	PadButtonName(PAD_L3) = "L3" : PadButtonName(PAD_R3) = "R3" : PadButtonName(PAD_LB) = "LB" : PadButtonName(PAD_RB) = "RB"
	PadButtonName(PAD_UP) = "D-pad up" : PadButtonName(PAD_DOWN) = "D-pad down"
	PadButtonName(PAD_LEFT) = "D-pad left" : PadButtonName(PAD_RIGHT) = "D-pad right"
	PadButtonName(PAD_LT) = "LT" : PadButtonName(PAD_RT) = "RT"
	
	PadActionName(PADACT_USE) = "Interact"
	PadActionName(PADACT_PUTAWAY) = "Put item away"
	PadActionName(PADACT_BLINK) = "Blink"
	PadActionName(PADACT_SPRINT) = "Sprint"
	PadActionName(PADACT_CROUCH) = "Crouch"
	PadActionName(PADACT_INV) = "Inventory"
	PadActionName(PADACT_SAVE) = "Quick save"
	PadActionName(PADACT_PAUSE) = "Pause"
	PadActionName(PADACT_DROP) = "Drop held item"
End Function

Function DefaultPadBinds()
	PadBind(PADACT_USE) = PAD_A
	PadBind(PADACT_PUTAWAY) = PAD_B
	PadBind(PADACT_BLINK) = PAD_RB
	PadBind(PADACT_SPRINT) = PAD_RT
	PadBind(PADACT_CROUCH) = PAD_LT
	PadBind(PADACT_INV) = PAD_Y
	PadBind(PADACT_SAVE) = PAD_BACK
	PadBind(PADACT_PAUSE) = PAD_START
	PadBind(PADACT_DROP) = PAD_X
End Function

Function SavePadOptions()
	PutINIValue(OptionFile, "controller", "enabled", PadEnabled)
	PutINIValue(OptionFile, "controller", "look sensitivity", PadSens)
	PutINIValue(OptionFile, "controller", "invert look y", PadInvert)
	PutINIValue(OptionFile, "controller", "dead zone", PadDeadZone)
	PutINIValue(OptionFile, "controller", "lock onto buttons", PadLock)
	For i% = 1 To PAD_ACTIONS
		PutINIValue(OptionFile, "controller", PadActionName(i), PadBind(i))
	Next
End Function

Function PadUpdate(ui%)
	Local i%, p%, b%, anyDown%, used%, mag#
	
	If MouseX() <> PointerX Or MouseY() <> PointerY Or MouseDown(1) Or MouseDown(2) Then
		PointerX = MouseX() : PointerY = MouseY()
		PointerTime = MilliSecs()
	EndIf
	
	Local dt# = Min(Max((MilliSecs() - PadTime) / 1000.0, 0.0), 0.1)
	PadTime = MilliSecs()
	
	PadMoveX = 0 : PadMoveY = 0 : PadLookX = 0 : PadLookY = 0
	PadMouseHit1 = False : PadMouseDown1 = False : PadMouseHit2 = False : PadUseHit = False
	PadSlide = 0
	PadPullX = 0 : PadPullY = 0
	PadLocked = False
	
	If ui And (Not PadUI) Then PadSnap = True
	If Not ui Then PadSnap = False : PadWidgets = 0
	PadUI = ui
	
	PadConnected = CountJoys()
	If PadPort >= PadConnected Then PadPort = 0
	
	If PadConnected = 0 Or (Not PadEnabled) Then
		For b = 1 To PAD_BUTTONS
			PadRaw(b) = False : PadNow(b) = False : PadNew(b) = False
		Next
		PadActive = False : PadRebind = 0 : PadWidgets = 0
		Return
	EndIf
	
	;use the controller that was touched last
	For p = 0 To PadConnected - 1
		If p <> PadPort And PadTouched(p) And (Not PadTouched(PadPort)) Then PadPort = p
	Next
	
	For b = 1 To PAD_BUTTONS
		PadRaw(b) = PadButton(b, PadPort)
		If PadRaw(b) Then anyDown = True
	Next
	
	;choosing a new button for an action
	If PadRebind > 0 Then
		If PadMute Then
			If Not anyDown Then PadMute = False
		Else
			For b = 1 To PAD_BUTTONS
				If PadRaw(b) And b <> PAD_GUIDE Then
					For i = 1 To PAD_ACTIONS
						If PadBind(i) = b Then PadBind(i) = PadBind(PadRebind)
					Next
					PadBind(PadRebind) = b
					PadRebind = 0
					PadMute = True
					Exit
				EndIf
			Next
		EndIf
		If MilliSecs() - PadRebindTime > 5000 Then PadRebind = 0 : PadMute = True
		For b = 1 To PAD_BUTTONS
			PadNow(b) = False : PadNew(b) = False
		Next
		PadWidgets = 0
		Return
	EndIf
	
	If PadMute And (Not anyDown) Then PadMute = False
	
	For b = 1 To PAD_BUTTONS
		PadNew(b) = PadRaw(b) And (Not PadNow(b)) And (Not PadMute)
		PadNow(b) = PadRaw(b) And (Not PadMute)
	Next
	
	;the mouse moved or a key was pressed
	If Abs(MouseX() - PadMouseX) + Abs(MouseY() - PadMouseY) > 2 Or MouseDown(1) Then
		PadActive = False
	ElseIf KeyDown(KEY_UP) Or KeyDown(KEY_DOWN) Or KeyDown(KEY_LEFT) Or KeyDown(KEY_RIGHT) Then
		PadActive = False
	EndIf
	
	mag = PadStick(JoyX(PadPort), JoyY(PadPort))
	If mag > 0 Then PadActive = True
	If anyDown Then PadActive = True
	Local leftX# = PadStickX, leftY# = PadStickY, leftMag# = mag
	
	PadLocked = ui And PadLock And PadActive
	
	If ui Then
		PadCursor(leftX, leftY, leftMag, dt)
	Else
		PadMoveX = leftX
		PadMoveY = -leftY
	EndIf
	
	mag = PadStick(JoyU(PadPort), JoyV(PadPort))
	If mag > 0 Then PadActive = True
	If (Not ui) And mag > 0 Then
		;finer control near the center. 60 to 300 degrees per second, mouselook turns 0.3 degrees per unit
		Local look# = mag * (60.0 + 240.0 * PadSens) * dt / 0.3
		PadLookX = PadStickX * look
		PadLookY = PadStickY * look * 0.7
		If PadInvert Then PadLookY = -PadLookY
	EndIf
	
	;A button that was held while a menu opened or closed stays the mouse button until it is released
	b = PadBind(PADACT_USE)
	If ui Then b = PAD_A
	If PadClickButton <> b And (Not PadNow(PadClickButton)) Then PadClickButton = b
	PadMouseHit1 = PadNew(PadClickButton)
	PadMouseDown1 = PadNow(PadClickButton)
	
	;while a lever or a knob is held, both sticks pull it and the player stands still
	If (Not ui) And GrabbedEntity <> 0 And PadMouseDown1 Then
		PadPullX = leftX : PadPullY = leftY
		If mag > leftMag Then
			PadStick(JoyU(PadPort), JoyV(PadPort))
			PadPullX = PadStickX : PadPullY = PadStickY
		EndIf
		PadPullX = PadPullX * 200.0 * dt
		PadPullY = PadPullY * 400.0 * dt
		PadMoveX = 0 : PadMoveY = 0
		PadLookX = 0 : PadLookY = 0
	EndIf
	
	If ui Then
		PadMouseHit2 = PadNew(PAD_B)
		PadUseHit = PadNew(PAD_X)
	Else
		PadMouseHit2 = PadNew(PadBind(PADACT_PUTAWAY))
	EndIf
	
	PadMouseX = MouseX() : PadMouseY = MouseY()
	PadWidgets = 0
End Function

Function PadButton%(b%, port%)
	If b = PAD_LT Then Return JoyZ(port) > 0.35
	If b = PAD_RT Then Return JoyPitch(port) > 0.35 * 180.0
	Return JoyDown(b, port)
End Function

Function PadTouched%(port%)
	For b% = 1 To PAD_BUTTONS
		If PadButton(b, port) Then Return True
	Next
	Return Abs(JoyX(port)) > 0.5 Or Abs(JoyY(port)) > 0.5 Or Abs(JoyU(port)) > 0.5 Or Abs(JoyV(port)) > 0.5
End Function

;Removes the dead zone. Returns how far the stick is pushed (0-1), PadStickX/Y are the same as a vector.
Function PadStick#(x#, y#)
	Local mag# = Sqr(x * x + y * y)
	PadStickX = 0 : PadStickY = 0
	If mag <= PadDeadZone Or mag = 0 Then Return 0.0
	Local out# = Min((mag - PadDeadZone) / (1.0 - PadDeadZone), 1.0)
	PadStickX = x / mag * out
	PadStickY = y / mag * out
	Return out
End Function

;--------------------------------------- menus ---------------------------------------

;Tells the D-pad about something that can be clicked
Function PadWidget(x#, y#, width#, height#, slider% = False)
	If PadWidgets > PAD_MAXWIDGETS Then Return
	PadWX(PadWidgets) = x : PadWY(PadWidgets) = y
	PadWW(PadWidgets) = width : PadWH(PadWidgets) = height
	PadWSlider(PadWidgets) = slider
	PadWidgets = PadWidgets + 1
End Function

Function PadCursorTo(x#, y#)
	PadCursorX = x * RealGraphicWidth * AspectRatioRatio / GraphicWidth + RealGraphicWidth * 0.5 * (1.0 - AspectRatioRatio)
	PadCursorY = y * RealGraphicHeight / GraphicHeight
	MoveMouse PadCursorX, PadCursorY
End Function

Function PadCursor(x#, y#, mag#, dt#)
	Local i%, best%, dx%, dy%, score#, bestScore#
	
	;the first thing the controller does in a menu is to select the top item
	If PadSnap And PadActive And PadWidgets > 0 Then
		PadSnap = False
		best = 0
		For i = 1 To PadWidgets - 1
			If PadWY(i) < PadWY(best) - 5 Or (PadWY(i) < PadWY(best) + 5 And PadWX(i) < PadWX(best)) Then best = i
		Next
		PadCursorTo(PadWX(best) + PadWW(best) / 2, PadWY(best) + PadWH(best) / 2)
		PadNew(PAD_A) = False
		PadRepeat = PadTime + 400
		Return
	EndIf
	
	If mag > 0 And (Not PadLocked) Then
		If Abs(PadCursorX - MouseX()) > 1.5 Or Abs(PadCursorY - MouseY()) > 1.5 Then
			PadCursorX = MouseX() : PadCursorY = MouseY()
		EndIf
		Local speed# = GraphicsHeight() * 1.1 * mag * dt
		PadCursorX = Min(Max(PadCursorX + x * speed, 0), GraphicsWidth() - 1)
		PadCursorY = Min(Max(PadCursorY + y * speed, 0), GraphicsHeight() - 1)
		MoveMouse PadCursorX, PadCursorY
	EndIf
	
	;without a cursor there is always something selected
	If PadLocked And PadWidgets > 0 And (Not PadNow(PAD_A)) And PadWidgetAt() = -1 Then
		best = 0
		For i = 0 To PadWidgets - 1
			score = Abs(PadWX(i) + PadWW(i) / 2 - ScaledMouseX()) + Abs(PadWY(i) + PadWH(i) / 2 - ScaledMouseY())
			If i = 0 Or score < bestScore Then best = i : bestScore = score
		Next
		PadCursorTo(PadWX(best) + PadWW(best) / 2, PadWY(best) + PadWH(best) / 2)
		PadNew(PAD_A) = False
		Return
	EndIf
	
	dx = PadNow(PAD_RIGHT) - PadNow(PAD_LEFT)
	dy = PadNow(PAD_DOWN) - PadNow(PAD_UP)
	If PadLocked And dx = 0 And dy = 0 And mag > 0.5 Then
		If Abs(x) > Abs(y) Then dx = Sgn(x) Else dy = Sgn(y)
	EndIf
	If dx <> 0 Then dy = 0
	
	;repeats while it is held
	Local changed% = (dx <> PadNavX Or dy <> PadNavY)
	PadNavX = dx : PadNavY = dy
	If dx = 0 And dy = 0 Then Return
	If changed Then
		PadRepeat = PadTime + 400
	ElseIf PadTime >= PadRepeat Then
		PadRepeat = PadTime + 110
	Else
		Return
	EndIf
	
	Local mx# = ScaledMouseX(), my# = ScaledMouseY(), along#, across#, edge#
	best = -1
	For i = 0 To PadWidgets - 1
		Local inside% = mx >= PadWX(i) And mx <= PadWX(i) + PadWW(i) And my >= PadWY(i) And my <= PadWY(i) + PadWH(i)
		If inside Then
			If PadWSlider(i) And dx <> 0 Then PadSlide = dx : Return
		Else
			If dx <> 0 Then
				along = (PadWX(i) + PadWW(i) / 2 - mx) * dx
				across = Max(Max(PadWY(i) - my, my - PadWY(i) - PadWH(i)), 0)
				edge = Abs(PadWY(i) + PadWH(i) / 2 - my)
			Else
				along = (PadWY(i) + PadWH(i) / 2 - my) * dy
				across = Max(Max(PadWX(i) - mx, mx - PadWX(i) - PadWW(i)), 0)
				edge = Abs(PadWX(i) + PadWW(i) / 2 - mx)
			EndIf
			If along > 3 Then
				score = along + across * 3.0 + edge * 0.05
				;don't wander off to something that is mostly to the side
				If dx <> 0 And across > along Then score = score + 10000
				If best = -1 Or score < bestScore Then best = i : bestScore = score
			EndIf
		EndIf
	Next
	If best > -1 And bestScore < 10000 Then PadCursorTo(PadWX(best) + PadWW(best) / 2, PadWY(best) + PadWH(best) / 2)
End Function

;The widget under the cursor, -1 if there is none
Function PadWidgetAt%()
	For i% = 0 To PadWidgets - 1
		If ScaledMouseX() >= PadWX(i) And ScaledMouseX() <= PadWX(i) + PadWW(i) Then
			If ScaledMouseY() >= PadWY(i) And ScaledMouseY() <= PadWY(i) + PadWH(i) Then Return i
		EndIf
	Next
	Return -1
End Function

;The mouse pointer is only visible in menus, for a moment after the mouse was used
Function PointerVisible%()
	Return (Not PadLocked) And MilliSecs() - PointerTime < 1500
End Function

Function UpdatePointer()
	If PointerVisible() Then
		ShowPointer()
	Else
		HidePointer()
	EndIf
End Function

;Marks the selected button. Called at the end of each frame, when everything else is drawn.
Function DrawPadFocus()
	If PadLocked Then
		Local w% = PadWidgetAt(), n%
		If w > -1 Then
			Color 255, 180, 0
			For n = 1 To 3
				Rect(PadWX(w) - n, PadWY(w) - n, PadWW(w) + n * 2, PadWH(w) + n * 2, False)
			Next
			Color 255, 255, 255
		EndIf
	EndIf
	If PadUI Then UpdatePointer()
End Function

;The buttons that do something with the selected item, shown at the bottom of the inventory
Function DrawItemHint()
	Local txt$ = "Double click: use      " + KeyName(Min(KEY_DROP, 210)) + ": drop"
	If PadActive Then txt = "X: use      RB: drop      B: close"
	AASetFont Font1
	Color 0, 0, 0
	AAText(GraphicWidth / 2 + 1, GraphicHeight * 0.9 + 1, txt, True)
	Color 200, 200, 200
	AAText(GraphicWidth / 2, GraphicHeight * 0.9, txt, True)
	Color 255, 255, 255
End Function

;RB drops the selected item in the inventory
Function PadDropHit%()
	Return PadUI And PadNew(PAD_RB)
End Function

;B was pressed in a menu
Function PadBackHit%()
	Return PadUI And PadNew(PAD_B)
End Function

;LB and RB go through the tabs of the options menus. tab counts from 0
Function PadTab%(tab%, tabs%)
	Local dir% = PadNew(PAD_RB) - PadNew(PAD_LB)
	If dir = 0 Then Return tab
	SelectedInputBox = 0
	PlaySound_Strict(ButtonSFX)
	Return (tab + dir + tabs) Mod tabs
End Function

;Any button, for "press any key"
Function PadAnyHit%()
	For b% = 1 To PAD_BUTTONS
		If PadNew(b) And b <> PAD_GUIDE Then Return True
	Next
	Return False
End Function

;"Press any key" screens have their own loop, so they need to read the controller themselves
Function PadAnyKey%()
	PadUpdate(True)
	Return PadAnyHit()
End Function

;--------------------------------------- in the game ---------------------------------------

;Menus have their own use for A, B, X and the D-pad
Function PadBindUsable%(b%)
	If Not PadUI Then Return True
	Return b > PAD_X And (b < PAD_UP Or b > PAD_RIGHT)
End Function

Function PadHit%(action%)
	Return PadNew(PadBind(action)) And PadBindUsable(PadBind(action))
End Function

Function PadDown%(action%)
	Return PadNow(PadBind(action)) And PadBindUsable(PadBind(action))
End Function

;Looking at a lever or a knob closely enough to grab it, so the stick doesn't have to hit it exactly
Function PadAim%(obj%, range#, angle#)
	If (Not PadActive) Or PadUI Or GrabbedEntity <> 0 Then Return False
	If EntityDistance(Camera, obj) > range Then Return False
	TFormPoint(0, 0, 0, obj, Camera)
	If TFormedZ() <= 0 Then Return False
	Local limit# = TFormedZ() * Tan(angle)
	Return Abs(TFormedX()) < limit And Abs(TFormedY()) < limit
End Function

Function PadMoving%()
	Return PadMoveX <> 0 Or PadMoveY <> 0
End Function

;The movement keys, or the stick pushed in their direction
Function MoveKeyDown%(key%)
	If KeyDown(key) Then Return True
	Local limit# = 0.38 * Sqr(PadMoveX * PadMoveX + PadMoveY * PadMoveY)
	Select key
		Case KEY_UP
			Return PadMoveY > limit
		Case KEY_DOWN
			Return PadMoveY < -limit
		Case KEY_LEFT
			Return PadMoveX < -limit
		Case KEY_RIGHT
			Return PadMoveX > limit
	End Select
	Return False
End Function

;True if only the stick is used to walk
Function PadWalking%()
	If Not PadMoving() Then Return False
	Return Not (KeyDown(KEY_UP) Or KeyDown(KEY_DOWN) Or KeyDown(KEY_LEFT) Or KeyDown(KEY_RIGHT))
End Function

;How fast to walk (0-1)
Function PadWalkSpeed#()
	If Not PadWalking() Then Return 1.0
	Return Max(Min(Sqr(PadMoveX * PadMoveX + PadMoveY * PadMoveY), 1.0), 0.25)
End Function

;The radio has five channels on the keys 1-5, the D-pad goes through them
Function PadRadio%(channel%, current%)
	Local dir% = PadNew(PAD_RIGHT) - PadNew(PAD_LEFT)
	If PadUI Or dir = 0 Then Return False
	If channel <> (current + dir + 5) Mod 5 Then Return False
	PadNew(PAD_RIGHT) = False : PadNew(PAD_LEFT) = False
	Return True
End Function

;Next track on the radio's first channel
Function PadTrackHit%()
	Return PadNew(PAD_UP) And (Not PadUI)
End Function

;The name of the button or the key to show in a message
Function PadPrompt$(action%, key$)
	If PadActive Then Return PadButtonName(PadBind(action))
	Return key
End Function

Function PadMessage$(txt$)
	If PadActive Then Return Replace(txt, "Double click on", "Press X on")
	Return txt
End Function

;--------------------------------------- options ---------------------------------------

;The controller tab of both options menus. sx and sw are the position and the width of the sliders.
Function DrawPadOptions(x%, y%, sx%, sw%, columns%, tx%, ty%, tw%, th%)
	Local i%, s# = MenuScale, name$, row% = 28
	If columns = 1 Then row = 24 ;the pause menu has less room
	
	Color 255, 255, 255
	If PadConnected > 0 Then
		name = JoyName(PadPort)
		If Len(name) > 38 Then name = Left(name, 36) + "..."
		AAText(x, y, name)
	Else
		Color 150, 150, 150
		AAText(x, y, "No controller connected")
	EndIf
	
	y = y + row * s
	Color 255, 255, 255
	AAText(x, y, "Enable controller:")
	Local enabled% = DrawTick(sx, y, PadEnabled)
	If enabled <> PadEnabled Then PadEnabled = enabled : PadMute = True
	If MouseOn(sx, y, 20 * s, 20 * s) Then DrawOptionsTooltip(tx, ty, tw, th, "padenable")
	
	y = y + row * s
	PadSens = SlideBar(sx, y, sw, PadSens * 100.0) / 100.0
	Color 255, 255, 255
	AAText(x, y, "Look sensitivity:")
	If MouseOn(sx, y, sw + 14, 20) Then DrawOptionsTooltip(tx, ty, tw, th, "padsensitivity", PadSens)
	
	y = y + row * s
	PadDeadZone = SlideBar(sx, y, sw, PadDeadZone * 200.0) / 200.0
	Color 255, 255, 255
	AAText(x, y, "Stick dead zone:")
	If MouseOn(sx, y, sw + 14, 20) Then DrawOptionsTooltip(tx, ty, tw, th, "paddeadzone", PadDeadZone)
	
	y = y + row * s
	Color 255, 255, 255
	AAText(x, y, "Invert look Y-axis:")
	PadInvert = DrawTick(sx, y, PadInvert)
	If MouseOn(sx, y, 20 * s, 20 * s) Then DrawOptionsTooltip(tx, ty, tw, th, "padinvert")
	
	y = y + row * s
	Color 255, 255, 255
	AAText(x, y, "Lock onto buttons:")
	PadLock = DrawTick(sx, y, PadLock)
	If MouseOn(sx, y, 20 * s, 20 * s) Then DrawOptionsTooltip(tx, ty, tw, th, "padlock")
	
	y = y + (row + 4) * s
	Local rows% = Ceil(PAD_ACTIONS / Float(columns)), bx%, by%, rowHeight% = 22
	If columns = 1 Then rowHeight = 19
	For i = 1 To PAD_ACTIONS
		bx = x + ((i - 1) / rows) * 280 * s
		by = y + ((i - 1) Mod rows) * rowHeight * s
		Color 255, 255, 255
		AAText(bx, by, PadActionName(i))
		DrawPadBind(bx + 145 * s, by, 120 * s, 20 * s, i)
		If MouseOn(bx + 145 * s, by, 120 * s, 20 * s) Then DrawOptionsTooltip(tx, ty, tw, th, "padbinds")
	Next
	
	If columns = 1 Then
		bx = x + 285 * s : by = y
	Else
		bx = x : by = y + rows * rowHeight * s + 8 * s
	EndIf
	If DrawButton(bx, by, 130 * s, 28 * s, "Defaults", False) Then
		DefaultPadBinds()
		PadSens = 0.5 : PadDeadZone = 0.2 : PadInvert = False : PadLock = True
	EndIf
End Function

Function DrawPadBind(x%, y%, width%, height%, action%)
	Local txt$ = PadButtonName(PadBind(action))
	
	PadWidget(x, y, width, height)
	Color 255, 255, 255
	Rect(x, y, width, height)
	Color 0, 0, 0
	If MouseOn(x, y, width, height) Then
		Color 50, 50, 50
		If MouseHit1 And PadConnected > 0 And PadEnabled Then
			PlaySound_Strict(ButtonSFX)
			PadRebind = action
			PadRebindTime = MilliSecs()
			PadMute = True
		EndIf
	EndIf
	Rect(x + 2, y + 2, width - 4, height - 4)
	Color 255, 255, 255
	If PadRebind = action Then
		Color 0, 255, 0
		txt = "Press..."
	EndIf
	AAText(x + width / 2, y + height / 2, txt, True, True)
	Color 255, 255, 255
End Function
