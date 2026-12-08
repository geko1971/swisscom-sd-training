#!/usr/bin/env bash

(
  set -euo pipefail

  deployment_manager=/opt/OV/ServiceActivator/bin/deploymentmanager

  if "$deployment_manager" isdeployed --solution CPQ; then
    exit 0
  fi

  "$deployment_manager" import --file /cloud/solutions/cpq.zip
  "$deployment_manager" deploy --solution CPQ \
    --user "$SDCONF_activator_db_user" \
    --password "$SDCONF_activator_db_password" \
    --host "$SDCONF_activator_db_hostname" \
    --port 5432 \
    --instance "$SDCONF_activator_db_instance"
)
