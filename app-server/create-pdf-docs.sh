#!/bin/sh
set -e

SRC_DIR="./modules/docman/src/asciidoc"
OUT_DIR="../docs"

# Create output directory if it doesn't exist
mkdir -p "$OUT_DIR"

# Convert specified AsciiDoc files to PDF
asciidoctor-pdf "$SRC_DIR/zacepco-mechanics_ru.adoc" -o "$OUT_DIR/zacepco-mechanics-ru.pdf"
asciidoctor-pdf "$SRC_DIR/zacepco-mechanics_en.adoc" -o "$OUT_DIR/zacepco-mechanics-en.pdf"


echo "Done! PDF files saved to $OUT_DIR"

# To install converter:
# sudo su -
# gem install asciidoctor-pdf --pre
