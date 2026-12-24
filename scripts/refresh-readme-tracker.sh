#!/bin/sh
# Refresh the picture in README.md: tracker -> SVG -> commit. Then publish with publish/update-github.sh.
cd "$(dirname "$0")/.." || exit 1
uv run -q --with openpyxl scripts/api-tracker.py | tail -1
python3 scripts/readme-tracker.py
python3 scripts/feature-tracker.py >/dev/null
git add docs/api-tracker/SUMMARY.md docs/api-tracker/members.csv docs/api-tracker/BEHAVIOUR.md docs/api-tracker/behaviour.csv docs/img/api-tracker.svg docs/feature-tracker docs/img/feature-tracker.svg
git commit -qm "tracker: refresh numbers and README chart

Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>" && echo committed || echo "nothing changed"
