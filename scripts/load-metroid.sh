#!/usr/bin/env bash
set -euo pipefail

image="Metroid.bmp"
apk="app/build/outputs/apk/debug/app-debug.apk"

if [[ ! -f "$image" ]]; then
    echo "Missing $image in the repository root." >&2
    exit 1
fi

devices=$(adb devices)
if [[ -n "${ANDROID_SERIAL:-}" ]]; then
    serial=$ANDROID_SERIAL
else
    mapfile -t emulators < <(printf '%s\n' "$devices" | awk '$1 ~ /^emulator-/ && $2 == "device" { print $1 }')
    if [[ ${#emulators[@]} -ne 1 ]]; then
        echo "Connect exactly one emulator, or set ANDROID_SERIAL to the desired emulator." >&2
        exit 1
    fi
    serial=${emulators[0]}
fi

if [[ "$serial" != emulator-* ]] || [[ "$(adb -s "$serial" get-state)" != device ]]; then
    echo "ANDROID_SERIAL must identify a connected emulator." >&2
    exit 1
fi
if [[ "$(adb -s "$serial" shell getprop sys.boot_completed | tr -d '\r')" != 1 ]]; then
    echo "Emulator $serial has not finished booting." >&2
    exit 1
fi

device_adb() {
    adb -s "$serial" "$@"
}

wait_for_node() {
    local attribute=$1 value=$2 package=$3 resource_id=${4:-}
    local hierarchy coordinates
    for ((attempt = 0; attempt < 20; attempt++)); do
        hierarchy=$(device_adb exec-out uiautomator dump /dev/tty)
        if coordinates=$(
            printf '%s\n' "$hierarchy" | sed 's/></>\n</g' |
                awk -v attribute="$attribute" -v value="$value" -v package="$package" -v id="$resource_id" '
                    index($0, attribute "=\"" value "\"") &&
                    index($0, "package=\"" package "\"") &&
                    (id == "" || index($0, "resource-id=\"" id "\"")) &&
                    match($0, /bounds="\[[0-9]+,[0-9]+\]\[[0-9]+,[0-9]+\]"/) {
                        bounds = substr($0, RSTART, RLENGTH)
                        gsub(/[^0-9]+/, " ", bounds)
                        split(bounds, parts, " ")
                        print int((parts[1] + parts[3]) / 2), int((parts[2] + parts[4]) / 2)
                        found = 1
                        exit
                    }
                    END { if (!found) exit 1 }
                '
        ); then
            printf '%s\n' "$coordinates"
            return 0
        fi
        sleep 1
    done
    echo "Could not find $attribute=\"$value\" in $package. Check the emulator screen and its language." >&2
    return 1
}

tap_node() {
    local coordinates x y
    coordinates=$(wait_for_node "$@")
    read -r x y <<<"$coordinates"
    device_adb shell input tap "$x" "$y"
}

echo "Installing and launching Pixelstitch on $serial..."
device_adb push "$image" /sdcard/Pictures/Metroid.bmp
device_adb shell am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE \
    -d file:///sdcard/Pictures/Metroid.bmp
device_adb install -r "$apk"
device_adb shell am force-stop dev.pixelstitch
device_adb shell am start -n dev.pixelstitch/.MainActivity

echo "Selecting Metroid.bmp in the Android image picker..."
tap_node text "Create from image" dev.pixelstitch
tap_node text "Select image" dev.pixelstitch
tap_node content-desc "Show roots" com.android.documentsui
tap_node text "Images" com.android.documentsui android:id/title
tap_node text "Pictures" com.android.documentsui android:id/title
tap_node content-desc "Search" com.android.documentsui
device_adb shell input text Metroid.bmp
tap_node text "Metroid.bmp" com.android.documentsui android:id/title
wait_for_node text "Image selected" dev.pixelstitch >/dev/null
echo "Metroid.bmp is selected in Pixelstitch."
