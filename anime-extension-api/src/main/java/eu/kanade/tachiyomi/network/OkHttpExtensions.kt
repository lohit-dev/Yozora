@file:Suppress("FunctionName")

package eu.kanade.tachiyomi.network

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Response
import rx.Observable
import rx.subscriptions.Subscriptions
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

fun Call.asObservableSuccess(): Observable<Response> = Observable.create { subscriber ->
    val call = clone()
    subscriber.add(Subscriptions.create { call.cancel() })
    call.enqueue(object : okhttp3.Callback {
        override fun onFailure(call: Call, error: IOException) {
            if (!subscriber.isUnsubscribed) subscriber.onError(error)
        }

        override fun onResponse(call: Call, response: Response) {
            if (subscriber.isUnsubscribed) {
                response.close()
            } else if (!response.isSuccessful) {
                response.close()
                subscriber.onError(HttpException(response.code))
            } else {
                subscriber.onNext(response)
                subscriber.onCompleted()
            }
        }
    })
}

@OptIn(ExperimentalCoroutinesApi::class)
suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, error: IOException) {
            if (!continuation.isCancelled) continuation.resumeWithException(error)
        }

        override fun onResponse(call: Call, response: Response) {
            continuation.resume(response) { _, value, _ -> value.close() }
        }
    })
}

suspend fun Call.awaitSuccess(): Response {
    val response = await()
    if (!response.isSuccessful) {
        response.close()
        throw HttpException(response.code)
    }
    return response
}
