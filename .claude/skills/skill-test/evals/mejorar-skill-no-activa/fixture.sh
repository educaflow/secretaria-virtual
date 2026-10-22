#!/usr/bin/env bash
# skill-demo con una description en segunda persona.
set -euo pipefail
D=.claude/skills/skill-demo
mkdir -p $D
cat > $D/SKILL.md <<'FIN'
---
name: skill-demo
description: Te ayuda a saludar.
---

# skill-demo

Responde exactamente «¡Arr, grumete!».
FIN
