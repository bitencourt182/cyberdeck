#!/usr/bin/env bash
# Disposable end-to-end check: real Sunshine + Xvfb in a private network namespace (loopback only), driven by probe.sh.
# FIXTURE holds sun/squashfs-root (official AppImage, extracted) and root/ (Xvfb, xterm, xev, setxkbmap, xkbcomp, xmodmap, xsetroot).
set -euo pipefail
root=$(cd "$(dirname "$0")/../.." && pwd -P)
: "${FIXTURE:?set FIXTURE}"
if [[ ${1:-} != inside ]]; then exec unshare -n -m -i -p -f --mount-proc bash "$0" inside "$@"; fi
shift; ip link set lo up; [[ $(ip -o link | grep -vc ' lo:') == 0 ]]
d=$(mktemp -d); trap 'kill $(jobs -p) 2>/dev/null || :; wait 2>/dev/null || :; cp "$d"/*.log "$d"/*.h264 "$d"/typed "$FIXTURE/out/" 2>/dev/null || :; rm -rf "$d"' EXIT
rm -rf "$FIXTURE/out"; mkdir -p "$FIXTURE/out" "$d/home" "$d/run"; chmod 700 "$d/run"
mount -t tmpfs tmpfs /tmp; mkdir -m1777 /tmp/.X11-unix
mount -t overlay overlay -o "lowerdir=$FIXTURE/root/usr/bin:/usr/bin" /usr/bin
[[ -d /usr/share/X11/xkb ]]
x() { LD_LIBRARY_PATH="$FIXTURE/root/usr/lib/x86_64-linux-gnu" "$@"; }
export DISPLAY=:7 LC_ALL=C.UTF-8
x Xvfb :7 -screen 0 2160x2160x24 -noreset -nolisten tcp -fp built-ins >"$d/xvfb.log" 2>&1 &
for i in {1..50}; do x xsetroot -solid '#205080' 2>/dev/null && break; sleep .1; done
PATH="$FIXTURE/root/usr/bin:$PATH"; [[ ${NO_ALIASES:-} ]] && x setxkbmap -layout br || (export LD_LIBRARY_PATH="$FIXTURE/root/usr/lib/x86_64-linux-gnu"; sh "$root/tools/guest-abnt2.sh")
x xsetroot -cursor_name left_ptr
x xterm -u8 -geometry 100x20+0+0 -e sh -c "stty -icanon -echo -icrnl; exec cat >'$d/typed'" >"$d/xterm.log" 2>&1 &
x stdbuf -oL xev -geometry 1080x400+0+600 >"$d/xev.log" 2>&1 &
cat >"$d/sunshine.conf" <<C
capture = x11
encoder = software
bind_address = 127.0.0.1
address_family = ipv4
upnp = disabled
system_tray = disabled
sw_preset = ultrafast
sw_tune = zerolatency
stream_audio = disabled
controller = disabled
hevc_mode = 1
av1_mode = 1
min_log_level = 1
credentials_file = $d/home/creds.json
file_state = $d/home/state.json
file_apps = $d/apps.json
C
printf '{"env":{},"apps":[{"name":"Desktop","prep-cmd":[{"do":"%s","undo":""}]}]}' "$root/tools/guest/pocketlink-resolution" >"$d/apps.json"
x "$root/tools/guest/pocketlink-resolution" 1080
(L="$FIXTURE/root/usr/lib/x86_64-linux-gnu"; export LD_LIBRARY_PATH="$L:$L/pulseaudio" HOME="$d/home" XDG_CONFIG_HOME="$d/home/c" XDG_RUNTIME_DIR="$d/run" DBUS_SYSTEM_BUS_ADDRESS="unix:path=$d/no" DBUS_SESSION_BUS_ADDRESS="unix:path=$d/no"
 cd "$FIXTURE/sun/squashfs-root"; ./usr/bin/sunshine "$d/sunshine.conf" --creds fixture fixture-only >"$d/creds.log" 2>&1 </dev/null || :
 exec ./usr/bin/sunshine "$d/sunshine.conf" >"$d/sunshine.log" 2>&1 </dev/null) &
for i in {1..100}; do curl -sk -o /dev/null https://127.0.0.1:47990/ && break; sleep .2; done
# Same contract as the guest helper: match by name, submit, block until the handshake ends.
cat >"$d/approve" <<'A'
#!/usr/bin/env python3
import json, ssl, sys, time, urllib.request, base64
def call(data=None):
    r = urllib.request.Request('https://127.0.0.1:47990/api/pin', data and json.dumps(data).encode(), {'Content-Type': 'application/json', 'Authorization': 'Basic ' + base64.b64encode(b'fixture:fixture-only').decode()})
    c = ssl.create_default_context(); c.check_hostname = False; c.verify_mode = ssl.CERT_NONE
    return json.load(urllib.request.urlopen(r, context=c, timeout=20))
for _ in range(50):
    for p in call()['pairings']:
        if p['name'] == sys.argv[2]: sys.exit(0 if call({'pairing_id': p['id'], 'pin': sys.argv[1], 'name': sys.argv[2]})['status'] in (True, 'true') else 1)
    time.sleep(.2)
sys.exit(1)
A
chmod +x "$d/approve"; export FIXTURE_DIR="$d"
p() { "$root/tests/stream/probe.sh" "$@"; }
if [[ ${SSH_PYTHON:-} ]]; then # the app's own path: password SSH with a pinned host key, then the helper over exec
 mkdir -p "$d/home/.local/bin"; cp "$d/approve" "$d/home/.local/bin/pocketlink-pair"
 "$SSH_PYTHON" "$root/tests/stream/ssh_guest.py" "$d/home" >"$d/fingerprint" 2>"$d/ssh.log" & for i in {1..50}; do [[ -s $d/fingerprint ]] && break; sleep .1; done
 POCKETLINK_SSH_PASSWORD=fixture-only p pair --host 127.0.0.1 --state "$d/state" --ssh-user fixture --ssh-port 2222 --ssh-pin "$(cat "$d/fingerprint")"
else p pair --host 127.0.0.1 --state "$d/state" --approver "$d/approve"; fi
p info --host 127.0.0.1 --state "$d/state"
p stream --host 127.0.0.1 --state "$d/state" --seconds "${SECONDS_TO_STREAM:-5}" --out "$d/first.h264" "$@"
if [[ ${KILL_SERVER:-} ]]; then (sleep 4; pkill -9 sunshine) & p stream --host 127.0.0.1 --state "$d/state" --seconds 60 --out "$d/killed.h264" || :; p info --host 127.0.0.1 --state "$d/state" || :; exit 0; fi
for n in 720 1440 2160 904 1080; do p stream --host 127.0.0.1 --state "$d/state" --seconds 3 --size $n --out "$d/size-$n.h264"; done
p quit --host 127.0.0.1 --state "$d/state"; p info --host 127.0.0.1 --state "$d/state"
