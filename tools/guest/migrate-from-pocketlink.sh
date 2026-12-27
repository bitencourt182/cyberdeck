#!/bin/bash
# Run as root inside a guest installed under the old name (PocketLink). Renames its files, units and
# sound output to Cyberdeck. Closes every program open on the desktop. Pairings and the admin
# credential are kept. A copy of the old files stays in /root/pocketlink-backup.
set -euo pipefail
[[ $(id -u) == 0 && $(hostname) == archlinux ]]
U=usuario; H=/home/$U; B=$H/.local/bin; D=/etc/systemd/system; P=/etc/pulse/default.pa.d; K=/root/pocketlink-backup
src=$(cd "$(dirname "$0")" && pwd -P)
[[ -e $D/pocketlink-desktop.service && -e $D/pocketlink-sunshine.service && -d $H/.config/pocketlink-stream ]] || { echo 'Instalação antiga não encontrada.' >&2; exit 1; }
for f in "$D"/cyberdeck-* "$H/.config/cyberdeck-stream" "$B"/cyberdeck-* "$P/cyberdeck.pa" "$K"; do
  [[ ! -e $f ]] || { echo "Já existe: $f" >&2; exit 1; }
done
[[ -f $src/cyberdeck-pair && -f $src/cyberdeck-resolution && -f $src/../guest-abnt2.sh ]]
old=("$D"/pocketlink-* "$H/.config/pocketlink-stream" "$B"/pocketlink-*)
[[ ! -e $P/pocketlink.pa ]] || old+=("$P/pocketlink.pa")
on=(); for s in desktop sunshine; do ! systemctl is-enabled -q pocketlink-$s || on+=("cyberdeck-$s"); done
install -d -m 700 "$K"; cp -a --parents "${old[@]}" "$K"

systemctl stop pocketlink-sunshine pocketlink-desktop
systemctl disable pocketlink-sunshine pocketlink-desktop
name() { sed -i 's/PocketLink/Cyberdeck/g; s/pocketlink/cyberdeck/g' "$@"; }
mv "$H/.config/pocketlink-stream" "$H/.config/cyberdeck-stream"
# admin.json keeps its content: the user name in it is the one registered in Sunshine.
name "$H/.config/cyberdeck-stream/sunshine.conf" "$H/.config/cyberdeck-stream/apps.json"
chown $U:$U "$H/.config/cyberdeck-stream"/{sunshine.conf,apps.json}
mv "$B/pocketlink-desktop" "$B/cyberdeck-desktop"; name "$B/cyberdeck-desktop"; chown $U:$U "$B/cyberdeck-desktop"
install -o $U -g $U -m 755 "$src/cyberdeck-pair" "$src/cyberdeck-resolution" "$B/"
install -o $U -g $U -m 755 "$src/../guest-abnt2.sh" "$B/cyberdeck-abnt2"
rm -f "$B"/pocketlink-{pair,resolution,abnt2}
for s in desktop sunshine; do
  mv "$D/pocketlink-$s.service" "$D/cyberdeck-$s.service"; name "$D/cyberdeck-$s.service"
  if [[ -d $D/pocketlink-$s.service.d ]]; then
    mv "$D/pocketlink-$s.service.d" "$D/cyberdeck-$s.service.d"
    find "$D/cyberdeck-$s.service.d" -type f -name '*.conf' -print0 | while IFS= read -r -d '' f; do name "$f"; done
  fi
done
systemctl daemon-reload
if [[ -e $P/pocketlink.pa ]]; then
  mv "$P/pocketlink.pa" "$P/cyberdeck.pa"; name "$P/cyberdeck.pa"
  runuser -u $U -- env HOME=$H XDG_RUNTIME_DIR=/run/user/$(id -u $U) systemctl --user restart pulseaudio.service || echo 'Reinicie o PulseAudio do usuário.' >&2
fi
((${#on[@]} == 0)) || systemctl enable "${on[@]}"
systemctl start cyberdeck-desktop cyberdeck-sunshine
sleep 6
systemctl is-active cyberdeck-desktop cyberdeck-sunshine
