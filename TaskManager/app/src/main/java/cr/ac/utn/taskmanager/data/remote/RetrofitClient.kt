package cr.ac.utn.taskmanager.data.remote

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import cr.ac.utn.taskmanager.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

class LocalDateAdapter : TypeAdapter<LocalDate>() {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    override fun write(out: JsonWriter?, value: LocalDate?) {
        if (value == null) {
            out?.nullValue()
        } else {
            out?.value(value.format(formatter))
        }
    }

    override fun read(reader: JsonReader?): LocalDate? {
        if (reader == null || reader.peek() == JsonToken.NULL) {
            reader?.nextNull()
            return null
        }
        val dateStr = reader.nextString()
        return if (dateStr.isNullOrBlank()) null else LocalDate.parse(dateStr, formatter)
    }
}

class LocalDateTimeAdapter : TypeAdapter<LocalDateTime>() {
    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    override fun write(out: JsonWriter?, value: LocalDateTime?) {
        if (value == null) {
            out?.nullValue()
        } else {
            out?.value(value.format(formatter))
        }
    }

    override fun read(reader: JsonReader?): LocalDateTime? {
        if (reader == null || reader.peek() == JsonToken.NULL) {
            reader?.nextNull()
            return null
        }
        val dateTimeStr = reader.nextString()
        return if (dateTimeStr.isNullOrBlank()) null else try {
            LocalDateTime.parse(dateTimeStr, formatter)
        } catch (e: Exception) {
            LocalDateTime.parse(dateTimeStr)
        }
    }
}

object RetrofitClient {

    private const val BASE_URL = "https://taskmanager-api-movil-cafre0g5hedqhmb3.eastus-01.azurewebsites.net/"

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(false)
        .build()


    internal val gson: Gson by lazy {
        GsonBuilder()
            .serializeNulls()
            .registerTypeAdapter(LocalDate::class.java, LocalDateAdapter())
            .registerTypeAdapter(LocalDateTime::class.java, LocalDateTimeAdapter())
            .create()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
    }

    val apiService: ProductApiService by lazy {
        retrofit.create(ProductApiService::class.java)
    }

    val taskApiService: TaskApiService by lazy {
        retrofit.create(TaskApiService::class.java)
    }

    val peopleApiService: PeopleApiService by lazy {
        retrofit.create(PeopleApiService::class.java)
    }
}
