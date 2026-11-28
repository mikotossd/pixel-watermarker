#!/bin/sh
# Remove private / non-redistributable paths from every commit's index.
git rm -r -q --cached --ignore-unmatch -- \
  .review_shots \
  app/src/main/res/font \
  tools/assets/icons_metadata.json \
  Todo_list.md \
  "PixelWatermark-交互测评报告.md" >/dev/null 2>&1
exit 0
