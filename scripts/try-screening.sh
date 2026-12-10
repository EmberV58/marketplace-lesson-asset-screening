#!/usr/bin/env sh
set -eu

if [ "$#" -ne 1 ]; then
  echo "usage: $0 path/to/marketplace-image.png" >&2
  exit 2
fi

curl --fail-with-body --request POST http://localhost:8080/marketplace/assets/screen \
  --form 'listingId=lesson-42' \
  --form 'sellerId=teacher-7' \
  --form 'caption=Printable fraction tiles for the first lesson' \
  --form "image=@$1"
