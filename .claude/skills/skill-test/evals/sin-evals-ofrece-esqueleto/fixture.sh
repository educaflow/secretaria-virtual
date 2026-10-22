#!/usr/bin/env bash
# skill-demo sin carpeta de casos de prueba.
set -euo pipefail
D=.claude/skills/skill-demo
mkdir -p $D
cat > $D/SKILL.md <<'FIN'
---
name: skill-demo
description: Saluda en pirata. Úsalo cuando el usuario pida un saludo pirata.
---

# skill-demo

Responde exactamente «¡Arr, grumete!».
FIN
