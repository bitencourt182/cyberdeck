#!/bin/bash
# Run as root inside the guest. Creates the virtual desktop and Sunshine units.
# Sunshine starts loopback-only; expose it only after admin credentials exist.
set -euo pipefail
[[ $(hostname) == archlinux ]]
H=/home/usuario; B=$H/.local/opt/sunshine-ct129; C=$H/.config/pocketlink-stream
[[ -x $B/xvfb/usr/bin/Xvfb && -x $B/squashfs-root/usr/bin/sunshine ]]
[[ ! -e /etc/systemd/system/pocketlink-desktop.service && ! -e /etc/systemd/system/pocketlink-sunshine.service ]]
install -d -o usuario -g usuario -m 700 "$C" "$H/.local/bin"

cat > "$H/.local/bin/pocketlink-desktop" <<'E'
#!/bin/bash
# Headless 1080x1080 X display plus i3. Run by pocketlink-desktop.service.
set -euo pipefail
umask 077
export DISPLAY=:1 XAUTHORITY="$HOME/.Xauthority"
rm -f -- "$XAUTHORITY"; : > "$XAUTHORITY"
python -c 'import secrets; print("add :1 MIT-MAGIC-COOKIE-1 " + secrets.token_hex(16))' | xauth -q -f "$XAUTHORITY"
"$HOME/.local/opt/sunshine-ct129/xvfb/usr/bin/Xvfb" :1 -screen 0 1080x1080x24 -noreset -nolisten tcp -auth "$XAUTHORITY" &
x=$!
trap 'kill "$x" 2>/dev/null || :' EXIT
for i in {1..50}; do xdpyinfo >/dev/null 2>&1 && break; kill -0 "$x"; sleep .1; done
# Xvfb 26.1 advertises a 1280x1024 RandR output whatever -screen says; Sunshine trusts RandR.
o=$(xrandr | awk '/ connected/{print $1; exit}')
xrandr --newmode 1080x1080 69.12 1080 1081 1082 1083 1080 1081 1082 1083
xrandr --addmode "$o" 1080x1080
xrandr --output "$o" --mode 1080x1080
"$HOME/.local/bin/pocketlink-abnt2"
dbus-run-session -- i3
E

cat > "$C/sunshine.conf" <<'E'
capture = x11
encoder = software
sw_preset = ultrafast
sw_tune = zerolatency
bind_address = 127.0.0.1
address_family = ipv4
origin_web_ui_allowed = pc
upnp = disabled
system_tray = disabled
controller = disabled
stream_audio = disabled
sunshine_name = PocketLink
hevc_mode = 1
av1_mode = 1
min_log_level = info
file_apps = /home/usuario/.config/pocketlink-stream/apps.json
E
echo '{"env":{},"apps":[{"name":"Desktop"}]}' > "$C/apps.json"
chmod 755 "$H/.local/bin/pocketlink-desktop"; chmod 600 "$C"/*
chown usuario:usuario "$H/.local/bin/pocketlink-desktop" "$C"/*

cat > /etc/systemd/system/pocketlink-desktop.service <<'E'
[Unit]
Description=PocketLink desktop virtual 1080x1080 (Xvfb + i3)
After=network.target

[Service]
Type=exec
User=usuario
PAMName=login
WorkingDirectory=/home/usuario
ExecStart=/home/usuario/.local/bin/pocketlink-desktop
ExecStartPost=/bin/bash -c 'for i in {1..80}; do DISPLAY=:1 XAUTHORITY=/home/usuario/.Xauthority xprop -root _NET_SUPPORTING_WM_CHECK 2>/dev/null | grep -q "window id" && exit 0; sleep .1; done; exit 1'
TimeoutStartSec=20
Restart=on-failure
RestartSec=3

[Install]
WantedBy=multi-user.target
E
cat > /etc/systemd/system/pocketlink-sunshine.service <<'E'
[Unit]
Description=PocketLink Sunshine streaming
After=network-online.target pocketlink-desktop.service
Wants=network-online.target
Requires=pocketlink-desktop.service
PartOf=pocketlink-desktop.service

[Service]
User=usuario
Environment=DISPLAY=:1 XAUTHORITY=/home/usuario/.Xauthority
WorkingDirectory=/home/usuario/.local/opt/sunshine-ct129/squashfs-root
ExecStart=/home/usuario/.local/opt/sunshine-ct129/squashfs-root/usr/bin/sunshine /home/usuario/.config/pocketlink-stream/sunshine.conf
Restart=on-failure
RestartSec=3
NoNewPrivileges=yes

[Install]
WantedBy=multi-user.target
E
systemctl daemon-reload
systemctl start pocketlink-desktop.service pocketlink-sunshine.service || :
sleep 9
systemctl is-active pocketlink-desktop pocketlink-sunshine || :
ss -H -ltnup | grep -i sunshine || :
journalctl -u pocketlink-desktop -u pocketlink-sunshine --no-pager -n 60 -o cat
