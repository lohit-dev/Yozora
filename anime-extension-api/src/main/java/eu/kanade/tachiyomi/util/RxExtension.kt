package eu.kanade.tachiyomi.util

import rx.Observable
import tachiyomi.core.common.util.lang.awaitSingle as awaitSingleBridge

suspend fun <T> Observable<T>.awaitSingle(): T = awaitSingleBridge()
