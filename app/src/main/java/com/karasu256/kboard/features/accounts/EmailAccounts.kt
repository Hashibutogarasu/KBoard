package com.karasu256.kboard.features.accounts

import android.accounts.AccountManager
import android.content.Context
import android.util.Patterns

internal fun emailAccounts(context: Context): List<String> =
    AccountManager.get(context).accounts
        .map { it.name }
        .filter { Patterns.EMAIL_ADDRESS.matcher(it).matches() }
        .distinct()
