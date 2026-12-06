#!/bin/zsh
# Conecta el emulador o teléfono Android (USB) con los backends de la Mac.
# Las apps en flavor «local» llaman a http://localhost:5200 (Control) y :5100 (Academy);
# `adb reverse` redirige esos puertos del equipo a la Mac. Hay que correrlo cada vez que arranca el emulador.
set -e
adb reverse tcp:5200 tcp:5200   # Control
adb reverse tcp:5100 tcp:5100   # Academy
adb reverse --list
