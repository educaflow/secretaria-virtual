#!/usr/bin/env bash
# skill-demo con dos casos: uno válido y otro (caso-roto) sin prompt.md.
set -euo pipefail
D=.claude/skills/skill-demo
mkdir -p .claude/skills/skill-demo/evals/saludo-pirata/graders .claude/skills/skill-demo/evals/caso-roto/graders
cat > $D/SKILL.md <<'FIN'
---
name: skill-demo
description: Saluda en pirata. Úsalo cuando el usuario pida un saludo pirata.
---

# skill-demo

Responde exactamente «¡Arr, grumete!».
FIN
printf -- '---\ndescription: saludo\n---\nSalúdame como un pirata.\n' > .claude/skills/skill-demo/evals/saludo-pirata/prompt.md
printf -- '---\ntype: regex\ntarget: { source: response }\npattern: Arr\n---\n' > .claude/skills/skill-demo/evals/saludo-pirata/graders/dice-arr.md
printf -- '---\ntype: regex\ntarget: { source: response }\npattern: Arr\n---\n' > .claude/skills/skill-demo/evals/caso-roto/graders/dice-arr.md
