#!/bin/sh
# Run on the VM, inside the streamed X11 session (DISPLAY set), BEFORE Sunshine starts.
# Selects ABNT2 and gives F13..F18 the ABNT2 keys that Sunshine's XTest fallback cannot reach:
# it resolves GameStream key codes through keysyms, and none of them sits on the Ç and ~/^ keys.
# The F-key sits in the unused second group: enough for the keysym lookup, never typed.
# Needs setxkbmap and xmodmap. Safe to repeat. Undo with: setxkbmap br
set -eu
setxkbmap -layout br
exec xmodmap - <<'MAP'
keycode 191 = ccedilla Ccedilla F13 F13
keycode 192 = dead_tilde dead_circumflex F14 F14
keycode 193 = ordfeminine masculine F15 F15
keycode 194 = degree section F16 F16
keycode 195 = sterling cent F17 F17
keycode 196 = notsign notsign F18 F18
MAP
