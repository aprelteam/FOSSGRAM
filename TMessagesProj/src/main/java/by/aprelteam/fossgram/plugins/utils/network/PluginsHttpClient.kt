/*

 This is the source code of FOSSGRAM for Android.

*/

package by.aprelteam.fossgram.plugins.utils.network

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object PluginsHttpClient {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }
}
