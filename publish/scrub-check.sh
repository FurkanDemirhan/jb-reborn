#!/bin/sh
# Dry-run privacy/secret scan of everything that would be published (tracked files + patch headers). Reads only; prints counts and the matching files.
# Run from the repo root: sh publish/scrub-check.sh
for pat in '<DEVICE_SERIAL>' '<local-user>' 'Furkan' 'gmail\.com' '192\.168\.[0-9]+\.[0-9]+' 'ghp_[A-Za-z0-9]{20}' 'github_pat_[A-Za-z0-9_]{20}' 'AKIA[0-9A-Z]{12}' 'BEGIN (RSA|OPENSSH|PRIVATE)' 'IMEI[: =]+[0-9]{10}'; do
  n=$(git grep -I -lE "$pat" 2>/dev/null | wc -l | tr -d ' '); echo "$pat : $n files"; [ "$n" != 0 ] && git grep -I -lE "$pat" | head -5 | sed 's/^/    /'
done
echo "commit authors:"; git log --format='%an <%ae>' | sort | uniq -c
