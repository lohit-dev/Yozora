package com.king_grey.yozora.utils

import android.content.Context
import android.net.ConnectivityManager

/** Whether the connection in use is one that is paid for by the byte, which in practice is mobile data. */
fun Context.onMobileData(): Boolean = getSystemService(ConnectivityManager::class.java)?.isActiveNetworkMetered == true
