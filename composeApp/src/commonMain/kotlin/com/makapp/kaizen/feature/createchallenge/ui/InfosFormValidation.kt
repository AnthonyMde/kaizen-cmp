package com.makapp.kaizen.feature.createchallenge.ui

/** The only rule left: the field itself keeps the name under its maximum length. */
internal fun isNameMissing(name: CharSequence): Boolean = name.isBlank()
