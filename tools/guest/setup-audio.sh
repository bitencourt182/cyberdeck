#!/bin/bash
# Run as root inside the guest, after setup-stream.sh. Adds a virtual sound card that Sunshine captures.
# Restarts only Sunshine: windows on the desktop stay open, but a stream in progress drops.
set -euo pipefail
[[ $(hostname) == archlinux ]]
U=usuario; C=/home/$U/.config/pocketlink-stream/sunshine.conf; R=/run/user/$(id -u $U)
[[ -d $R && -f $C ]]
[[ ! -e /var/lib/pacman/db.lck ]] || { echo 'pacman em uso' >&2; exit 1; }
pacman -Q pipewire-pulse >/dev/null 2>&1 || pacman -S --needed --noconfirm pulseaudio >/dev/null
u() { runuser -u $U -- env HOME=/home/$U XDG_RUNTIME_DIR=$R "$@"; }
# No sound hardware in the container: give applications one stable output.
install -d /etc/pulse/default.pa.d
cat > /etc/pulse/default.pa.d/pocketlink.pa <<'E'
load-module module-null-sink sink_name=pocketlink rate=48000 channels=2 sink_properties=device.description=PocketLink
set-default-sink pocketlink
E
u systemctl --user daemon-reload
u systemctl --user enable --now pulseaudio.socket
u systemctl --user restart pulseaudio.service
sed -i 's/^stream_audio = .*/stream_audio = enabled/' "$C"; grep -q '^audio_sink' "$C" || echo 'audio_sink = pocketlink' >> "$C"
install -d /etc/systemd/system/pocketlink-sunshine.service.d
printf '[Service]\nEnvironment=XDG_RUNTIME_DIR=%s\n' "$R" > /etc/systemd/system/pocketlink-sunshine.service.d/audio.conf
systemctl daemon-reload
systemctl restart pocketlink-sunshine; sleep 6
systemctl is-active pocketlink-desktop pocketlink-sunshine
u pactl info | grep -E 'Server Name|Default Sink'
u pactl list short sinks
