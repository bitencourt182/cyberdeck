#!/bin/bash
# Run as root inside a Debian 13 guest: installs XFCE on a virtual screen, sound and Sunshine.
# Usage: CYBERDECK_USER=name bash tools/guest/setup-debian.sh   (creates the user when missing)
# Can be repeated; that closes the programs open on the desktop. Pairings and the admin credential are kept.
set -euo pipefail
U=${CYBERDECK_USER:?Informe CYBERDECK_USER}
[[ $U =~ ^[a-z][a-z0-9_-]{0,30}$ && $U != root && $(id -u) == 0 ]]
. /etc/os-release; [[ $ID == debian && $VERSION_ID == 13 && $(dpkg --print-architecture) == amd64 ]] || { echo 'Feito para Debian 13 amd64.' >&2; exit 1; }
src=$(cd "$(dirname "$0")" && pwd -P)
V=2026.914.233613; SHA=a86f858cbae57f60ecebd445402ee0295c1c057b857bd45d44c2ea2d255cbbfb
export DEBIAN_FRONTEND=noninteractive

apt-get update -q
apt-get install -qy --no-install-recommends ca-certificates curl locales openssh-server sudo tmux python3 dbus dbus-user-session libpam-systemd \
  xvfb xauth x11-utils x11-xserver-utils x11-xkb-utils xkb-data xfce4 xfce4-terminal xfce4-whiskermenu-plugin xfce4-notifyd thunar-archive-plugin \
  mousepad ristretto xarchiver adwaita-icon-theme fonts-noto-core fonts-noto-color-emoji fonts-noto-mono firefox-esr firefox-esr-l10n-pt-br \
  pulseaudio pulseaudio-utils pavucontrol xfce4-pulseaudio-plugin xdg-user-dirs xdg-utils
sed -i 's/^# *\(pt_BR.UTF-8 UTF-8\)/\1/' /etc/locale.gen; locale-gen >/dev/null; update-locale LANG=pt_BR.UTF-8
if [[ $(dpkg-query -W -f '${Version}' sunshine 2>/dev/null) != "$V"* ]]; then
  t=$(mktemp -d); trap 'rm -rf -- "$t"' EXIT; chmod 755 "$t"
  curl -fsSL -o "$t/sunshine.deb" "https://github.com/LizardByte/Sunshine/releases/download/v$V/sunshine_$V-1%2Bdebiantrixie_amd64.deb"
  echo "$SHA  $t/sunshine.deb" | sha256sum --quiet -c
  apt-get install -qy --no-install-recommends "$t/sunshine.deb"
fi

id "$U" >/dev/null 2>&1 || useradd -m -s /bin/bash "$U"
H=$(getent passwd "$U" | cut -d: -f6); G=$(id -gn "$U"); R=/run/user/$(id -u "$U"); B=$H/.local/bin; C=$H/.config/cyberdeck-stream
loginctl enable-linger "$U"; for i in {1..50}; do [[ -S $R/bus ]] && break; sleep .2; done; [[ -S $R/bus ]]
u() { runuser -u "$U" -- env HOME="$H" XDG_RUNTIME_DIR="$R" DBUS_SESSION_BUS_ADDRESS="unix:path=$R/bus" "$@"; }
u mkdir -p "$B" "$C" "$H/.config/xfce4/xfconf/xfce-perchannel-xml"; chmod 700 "$C"
install -o "$U" -g "$G" -m 755 "$src/cyberdeck-pair" "$src/cyberdeck-resolution" "$B/"
install -o "$U" -g "$G" -m 755 "$src/../guest-abnt2.sh" "$B/cyberdeck-abnt2"

cat > "$B/cyberdeck-desktop" <<'X'
#!/bin/bash
# Headless X display (1080x1080 at boot, up to 3440 either way) plus XFCE. Run by cyberdeck-desktop.service.
set -euo pipefail
umask 077
export DISPLAY=:1 XAUTHORITY="$HOME/.Xauthority"
rm -f -- "$XAUTHORITY"; : > "$XAUTHORITY"
python3 -c 'import secrets; print("add :1 MIT-MAGIC-COOKIE-1 " + secrets.token_hex(16))' | xauth -q -f "$XAUTHORITY"
Xvfb :1 -screen 0 3440x3440x24 -noreset -nolisten tcp -auth "$XAUTHORITY" &
x=$!
trap 'kill "$x" 2>/dev/null || :' EXIT
for i in {1..50}; do xdpyinfo >/dev/null 2>&1 && break; kill -0 "$x"; sleep .1; done
"$HOME/.local/bin/cyberdeck-resolution" 1080
"$HOME/.local/bin/cyberdeck-abnt2"
umask 022
dbus-run-session -- startxfce4
X
chmod 755 "$B/cyberdeck-desktop"
# First run only: no compositor (cheaper to encode), no "new display" dialog.
D=$H/.config/xfce4/xfconf/xfce-perchannel-xml
[[ -e $D/xfwm4.xml ]] || cat > "$D/xfwm4.xml" <<'X'
<?xml version="1.0" encoding="UTF-8"?>
<channel name="xfwm4" version="1.0"><property name="general" type="empty"><property name="use_compositing" type="bool" value="false"/></property></channel>
X
[[ -e $D/displays.xml ]] || cat > "$D/displays.xml" <<'X'
<?xml version="1.0" encoding="UTF-8"?>
<channel name="displays" version="1.0"><property name="Notify" type="int" value="0"/><property name="AutoEnableProfiles" type="int" value="0"/></channel>
X

conf() { cat > "$C/sunshine.conf" <<X
capture = x11
encoder = software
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
conf 127.0.0.1
printf '{"env":{},"apps":[{"name":"Desktop","prep-cmd":[{"do":"%s","undo":""}]}]}\n' "$B/cyberdeck-resolution" > "$C/apps.json"
chmod 600 "$C/sunshine.conf" "$C/apps.json"; chown -R "$U:$G" "$C" "$B" "$H/.config/xfce4"

# No sound hardware in the container: give applications one stable output.
install -d /etc/pulse/default.pa.d
cat > /etc/pulse/default.pa.d/cyberdeck.pa <<'X'
load-module module-null-sink sink_name=cyberdeck rate=48000 channels=2 sink_properties=device.description=Cyberdeck
set-default-sink cyberdeck
X
u systemctl --user daemon-reload
u systemctl --user enable --now pulseaudio.socket
u systemctl --user restart pulseaudio.service

cat > /etc/systemd/system/cyberdeck-desktop.service <<X
[Unit]
Description=Cyberdeck desktop virtual (Xvfb + XFCE)
After=network.target user@$(id -u "$U").service
Wants=user@$(id -u "$U").service

[Service]
Type=exec
User=$U
PAMName=login
WorkingDirectory=$H
ExecStart=$B/cyberdeck-desktop
ExecStartPost=/bin/bash -c 'for i in {1..200}; do DISPLAY=:1 XAUTHORITY=$H/.Xauthority xprop -root _NET_SUPPORTING_WM_CHECK 2>/dev/null | grep -q "window id" && exit 0; sleep .1; done; exit 1'
TimeoutStartSec=40
Restart=on-failure
RestartSec=3

[Install]
WantedBy=multi-user.target
X
cat > /etc/systemd/system/cyberdeck-sunshine.service <<X
[Unit]
Description=Cyberdeck Sunshine streaming
After=network-online.target cyberdeck-desktop.service
Wants=network-online.target
Requires=cyberdeck-desktop.service
PartOf=cyberdeck-desktop.service

[Service]
User=$U
Environment=DISPLAY=:1 XAUTHORITY=$H/.Xauthority XDG_RUNTIME_DIR=$R
WorkingDirectory=$H
ExecStart=/usr/bin/sunshine $C/sunshine.conf
Restart=on-failure
RestartSec=3
NoNewPrivileges=yes

[Install]
WantedBy=multi-user.target
X
systemctl daemon-reload
systemctl enable -q cyberdeck-desktop cyberdeck-sunshine
systemctl restart cyberdeck-desktop; systemctl restart cyberdeck-sunshine
ready() { for i in {1..60}; do (exec 3<>/dev/tcp/127.0.0.1/47990) 2>/dev/null && return; sleep .5; done; echo 'O Sunshine não respondeu.' >&2; return 1; }
# Reachable from the network only after the admin credential exists.
ready; u "$B/cyberdeck-pair" --init; [[ -s $C/admin.json ]]
conf 0.0.0.0; systemctl restart cyberdeck-sunshine; sleep 1
for i in {1..60}; do ss -Hltn | grep -q '0.0.0.0:47984' && break; sleep .5; done
systemctl is-active cyberdeck-desktop cyberdeck-sunshine
u pactl info | grep -E 'Default Sink|Destino padrão' || :
ss -Hltnup | grep -i sunshine
