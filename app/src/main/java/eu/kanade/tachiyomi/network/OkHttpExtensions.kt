@file:Suppress("FunctionName")

package eu.kanade.tachiyomi.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Response
import rx.Observable
import rx.subscriptions.Subscriptions
import java.io.IOException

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

suspend fun Call.awaitSuccess(): Response = withContext(Dispatchers.IO) {
    execute().also { response ->
        if (!response.isSuccessful) {
            response.close()
            throw HttpException(response.code)
        }
    }
}
