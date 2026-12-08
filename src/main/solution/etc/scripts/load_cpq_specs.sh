#!/bin/bash
set -eu

activator_opt=$1
solution_home=$2

exec "$activator_opt/solutions/DDE/bin/loadSpecs.sh" \
    -cp "$solution_home/3rd-party/lib/cpq-functions.jar" \
    -checkErrors true -recurse "$solution_home/etc/specs/CPQ"
