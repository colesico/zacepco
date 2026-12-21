#!/bin/bash

set -e

cd "$(dirname "$0")"

npm run build
node scripts/copy-dist.js

echo "Success!"
