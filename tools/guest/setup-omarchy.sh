#!/bin/bash
# Run as root inside an Omarchy 4 VM, with the desktop user logged in: streams that Hyprland session.
# Usage: CYBERDECK_USER=name bash tools/guest/setup-omarchy.sh
# Can be repeated; that drops a stream in progress. Pairings and the admin credential are kept.
set -euo pipefail
U=${CYBERDECK_USER:?Informe CYBERDECK_USER}
[[ $U =~ ^[a-z][a-z0-9_-]{0,30}$ && $U != root && $(id -u) == 0 ]]
pacman -Q omarchy hyprland >/dev/null
src=$(cd "$(dirname "$0")" && pwd -P)
H=$(getent passwd "$U" | cut -d: -f6); G=$(id -gn "$U"); R=/run/user/$(id -u "$U"); B=$H/.local/bin; C=$H/.config/cyberdeck-stream
u() { runuser -u "$U" -- env HOME="$H" XDG_RUNTIME_DIR="$R" DBUS_SESSION_BUS_ADDRESS="unix:path=$R/bus" PATH="/usr/local/bin:/usr/bin" "$@"; }
u systemctl --user is-active -q graphical-session.target || { echo 'Abra a sessão do Hyprland primeiro.' >&2; exit 1; }
pacman -Q sunshine python >/dev/null 2>&1 || pacman -S --needed --noconfirm sunshine python
# The package's udev rule lets the user of the local session create the virtual keyboard and mouse.
echo uinput > /etc/modules-load.d/cyberdeck.conf; modprobe uinput
udevadm control --reload; udevadm trigger --settle /dev/uinput
u test -w /dev/uinput || { echo 'Sem acesso a /dev/uinput.' >&2; exit 1; }

u mkdir -p "$B" "$C" "$H/.config/hypr" "$H/.config/systemd/user" "$H/.config/pipewire/pipewire.conf.d" "$H/.local/state/cyberdeck"; chmod 700 "$C"
install -o "$U" -g "$G" -m 755 "$src/cyberdeck-pair" "$B/"
cat > "$B/cyberdeck-resolution" <<'X'
#!/bin/bash
# Size of the Hyprland screen. Usage: cyberdeck-resolution [WIDTH [HEIGHT]]
# Sunshine runs it before each launch with SUNSHINE_CLIENT_WIDTH/HEIGHT.
set -euo pipefail
w=${1:-${SUNSHINE_CLIENT_WIDTH:-}}; h=${2:-${1:-${SUNSHINE_CLIENT_HEIGHT:-}}}
[[ $w =~ ^[1-9][0-9]{2,3}$ && $h =~ ^[1-9][0-9]{2,3}$ ]] && ((w >= 320 && w <= 3440 && h >= 320 && h <= 3440 && w * h <= 2160 * 2160 && w % 8 == 0 && h % 8 == 0)) || { echo 'Resolução fora do limite.' >&2; exit 1; }
echo "${w}x$h" > "$HOME/.local/state/cyberdeck/size" # hypr/cyberdeck.lua reads it on every reload
hyprctl reload >/dev/null
for i in {1..30}; do hyprctl -j monitors | python3 -c 'import json,sys; m=json.load(sys.stdin)[0]; sys.exit((m["width"],m["height"])!=(int(sys.argv[1]),int(sys.argv[2])))' "$w" "$h" && exit 0; sleep .1; done
echo 'A tela não aceitou a resolução.' >&2; exit 1
X
chmod 755 "$B/cyberdeck-resolution"

# Sunshine's keyboard only: the app picks keys by symbol, as on a US keyboard, plus F13..F18 and the
# accents. Any other keyboard keeps the layout chosen in Omarchy.
cat > "$C/teclado.xkb" <<'X'
xkb_keymap {
 xkb_keycodes { include "evdev+aliases(qwerty)" };
 xkb_types { include "complete" };
 xkb_compat { include "complete" };
 xkb_symbols {
  include "pc+us+inet(evdev)"
  replace key <TLDE> { [ dead_acute, dead_grave ] };
  replace key <AE06> { [ 6, dead_diaeresis ] };
  replace key <FK13> { [ ccedilla, Ccedilla ] };
  replace key <FK14> { [ dead_tilde, dead_circumflex ] };
  replace key <FK15> { [ ordfeminine, masculine ] };
  replace key <FK16> { [ degree, section ] };
  replace key <FK17> { [ sterling, cent ] };
  replace key <FK18> { [ notsign, notsign ] };
 };
};
X
cat > "$H/.config/hypr/cyberdeck.lua" <<'X'
-- Managed by Cyberdeck (tools/guest/setup-omarchy.sh).
local home = os.getenv("HOME")
local f = io.open(home .. "/.local/state/cyberdeck/size")
local size = f and f:read("l") or "1080x1080"
if f then f:close() end
if not size:find("x") then size = size .. "x" .. size end -- written by an older version
hl.monitor({ output = "", mode = size .. "@60", position = "auto", scale = 1 })
hl.device({ name = "libvirtualhid-keyboard", kb_file = home .. "/.config/cyberdeck-stream/teclado.xkb" })
X
L=$H/.config/hypr/monitors.lua
grep -q '^omarchy_monitor_panel_settings = false' "$L" || printf '\n-- Cyberdeck sets the screen size.\nomarchy_monitor_panel_settings = false\n' >> "$L"
grep -q 'hypr.cyberdeck' "$H/.config/hypr/hyprland.lua" || printf '\nrequire("hypr.cyberdeck")\n' >> "$H/.config/hypr/hyprland.lua"

# No sound hardware in the VM: give applications one stable output.
cat > "$H/.config/pipewire/pipewire.conf.d/cyberdeck.conf" <<'X'
context.objects = [
 { factory = adapter
   args = { factory.name = support.null-audio-sink node.name = cyberdeck node.description = Cyberdeck media.class = Audio/Sink
            audio.position = [ FL FR ] audio.rate = 48000 monitor.channel-volumes = true priority.session = 2000 object.linger = true } }
]
X

conf() { cat > "$C/sunshine.conf" <<X
capture = wlr
encoder = software
adapter_name = $(ls /dev/dri/card* | head -1)
sw_preset = ultrafast
sw_tune = zerolatency
bind_address = $1
address_family = ipv4
origin_web_ui_allowed = pc
upnp = disabled
system_tray = disabled
controller = disabled
stream_audio = enabled
audio_sink = cyberdeck
sunshine_name = Cyberdeck
hevc_mode = 1
av1_mode = 1
min_log_level = info
file_apps = $C/apps.json
X
}
[[ -s $C/admin.json ]] && conf 0.0.0.0 || conf 127.0.0.1
printf '{"env":{},"apps":[{"name":"Desktop","prep-cmd":[{"do":"%s","undo":""}]}]}\n' "$B/cyberdeck-resolution" > "$C/apps.json"
cat > "$H/.config/systemd/user/cyberdeck-sunshine.service" <<X
[Unit]
Description=Cyberdeck Sunshine streaming
PartOf=graphical-session.target
After=graphical-session.target pipewire-pulse.service

[Service]
ExecStart=/usr/bin/sunshine $C/sunshine.conf
Restart=on-failure
RestartSec=3

[Install]
WantedBy=graphical-session.target
X
chmod 600 "$C/sunshine.conf" "$C/apps.json"
chown "$U:$G" "$C"/* "$B/cyberdeck-resolution" "$H/.config/hypr/"*.lua "$H/.config/pipewire/pipewire.conf.d/cyberdeck.conf" "$H/.config/systemd/user/cyberdeck-sunshine.service"

# Remote only: a screen that locks or blanks would have to be unlocked from the phone.
u omarchy-toggle-idle stay-awake >/dev/null
for net in 10.0.0.0/8 172.16.0.0/12 192.168.0.0/16 100.64.0.0/10; do # LAN and NetBird/Tailscale
  ufw allow proto tcp from $net to any port 47984,47989,48010 comment cyberdeck >/dev/null
  ufw allow proto udp from $net to any port 47998:48000 comment cyberdeck >/dev/null
done

u systemctl --user daemon-reload
u systemctl --user restart pipewire wireplumber pipewire-pulse; sleep 1
u pactl set-default-sink cyberdeck
u systemctl --user enable -q cyberdeck-sunshine; u systemctl --user restart cyberdeck-sunshine
ready() { for i in {1..60}; do (exec 3<>/dev/tcp/127.0.0.1/47990) 2>/dev/null && return; sleep .5; done; echo 'O Sunshine não respondeu.' >&2; return 1; }
# Reachable from the network only after the admin credential exists.
if [[ ! -s $C/admin.json ]]; then
  ready; u "$B/cyberdeck-pair" --init; [[ -s $C/admin.json ]]
  conf 0.0.0.0; u systemctl --user restart cyberdeck-sunshine
fi
for i in {1..60}; do ss -Hltn | grep -q '0.0.0.0:47984' && break; sleep .5; done
u systemctl --user is-active cyberdeck-sunshine
ss -Hltnup | grep -i sunshine
