#!/bin/bash
# Run as root inside the guest. Creates the virtual desktop and Sunshine units.
# Sunshine starts loopback-only; expose it only after admin credentials exist.
set -euo pipefail
[[ $(hostname) == archlinux ]]
H=/home/usuario; B=$H/.local/opt/sunshine-ct129; C=$H/.config/cyberdeck-stream
[[ -x $B/xvfb/usr/bin/Xvfb && -x $B/squashfs-root/usr/bin/sunshine ]]
[[ ! -e /etc/systemd/system/cyberdeck-desktop.service && ! -e /etc/systemd/system/cyberdeck-sunshine.service ]]
install -d -o usuario -g usuario -m 700 "$C" "$H/.local/bin"

cat > "$H/.local/bin/cyberdeck-desktop" <<'E'
#!/bin/bash
# Headless X display (1080x1080 at boot, up to 3440 either way) plus i3. Run by cyberdeck-desktop.service.
set -euo pipefail
umask 077
export DISPLAY=:1 XAUTHORITY="$HOME/.Xauthority"
rm -f -- "$XAUTHORITY"; : > "$XAUTHORITY"
python -c 'import secrets; print("add :1 MIT-MAGIC-COOKIE-1 " + secrets.token_hex(16))' | xauth -q -f "$XAUTHORITY"
"$HOME/.local/opt/sunshine-ct129/xvfb/usr/bin/Xvfb" :1 -screen 0 3440x3440x24 -noreset -nolisten tcp -auth "$XAUTHORITY" &
x=$!
trap 'kill "$x" 2>/dev/null || :' EXIT
for i in {1..50}; do xdpyinfo >/dev/null 2>&1 && break; kill -0 "$x"; sleep .1; done
"$HOME/.local/bin/cyberdeck-resolution" 1080
"$HOME/.local/bin/cyberdeck-abnt2"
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
sunshine_name = Cyberdeck
hevc_mode = 1
av1_mode = 1
min_log_level = info
file_apps = /home/usuario/.config/cyberdeck-stream/apps.json
E
echo '{"env":{},"apps":[{"name":"Desktop","prep-cmd":[{"do":"/home/usuario/.local/bin/cyberdeck-resolution","undo":""}]}]}' > "$C/apps.json"
chmod 755 "$H/.local/bin/cyberdeck-desktop"; chmod 600 "$C"/*
chown usuario:usuario "$H/.local/bin/cyberdeck-desktop" "$C"/*

cat > /etc/systemd/system/cyberdeck-desktop.service <<'E'
[Unit]
Description=Cyberdeck desktop virtual 1080x1080 (Xvfb + i3)
After=network.target

[Service]
Type=exec
User=usuario
PAMName=login
WorkingDirectory=/home/usuario
ExecStart=/home/usuario/.local/bin/cyberdeck-desktop
ExecStartPost=/bin/bash -c 'for i in {1..80}; do DISPLAY=:1 XAUTHORITY=/home/usuario/.Xauthority xprop -root _NET_SUPPORTING_WM_CHECK 2>/dev/null | grep -q "window id" && exit 0; sleep .1; done; exit 1'
TimeoutStartSec=20
Restart=on-failure
RestartSec=3

[Install]
WantedBy=multi-user.target
E
cat > /etc/systemd/system/cyberdeck-sunshine.service <<'E'
[Unit]
Description=Cyberdeck Sunshine streaming
After=network-online.target cyberdeck-desktop.service
Wants=network-online.target
Requires=cyberdeck-desktop.service
PartOf=cyberdeck-desktop.service

[Service]
User=usuario
Environment=DISPLAY=:1 XAUTHORITY=/home/usuario/.Xauthority
WorkingDirectory=/home/usuario/.local/opt/sunshine-ct129/squashfs-root
ExecStart=/home/usuario/.local/opt/sunshine-ct129/squashfs-root/usr/bin/sunshine /home/usuario/.config/cyberdeck-stream/sunshine.conf
Restart=on-failure
RestartSec=3
NoNewPrivileges=yes

[Install]
WantedBy=multi-user.target
E
systemctl daemon-reload
systemctl start cyberdeck-desktop.service cyberdeck-sunshine.service || :
sleep 9
systemctl is-active cyberdeck-desktop cyberdeck-sunshine || :
ss -H -ltnup | grep -i sunshine || :
journalctl -u cyberdeck-desktop -u cyberdeck-sunshine --no-pager -n 60 -o cat
