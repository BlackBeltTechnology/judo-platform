#!/bin/sh
wercker --verbose --environment wercker.env build --pipeline release --working-dir ~/.wercker
