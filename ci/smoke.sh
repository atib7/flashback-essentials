#!/usr/bin/env bash
# Start the game with Flashback under a virtual display. Run after ci/build.py.
set -uo pipefail
cp ci/SmokeTest.java src/main/java/com/flashbackessentials/
python3 - <<'PY'
import json, pathlib
file = pathlib.Path("src/main/resources/fabric.mod.json")
meta = json.loads(file.read_text())
meta["entrypoints"]["client"].append("com.flashbackessentials.SmokeTest")
file.write_text(json.dumps(meta, indent=2))
PY
mkdir -p run
printf 'onboardAccessibility:false\nskipMultiplayerWarning:true\n' > run/options.txt
export ALSOFT_DRIVERS=null
timeout 600 xvfb-run -a -s "-screen 0 1280x720x24" \
  ./gradlew prodClient --no-daemon --console=plain $(cat gradle-args.txt) > smoke.log 2>&1
cp smoke.log "out/$MC/smoke.log"
! grep -q "Mixin apply for mod flashbackessentials failed" smoke.log && grep -q "SMOKE: passed" smoke.log
