package world.voidkin.app.data.remote

import okhttp3.OkHttpClient
import okhttp3.RequestBody
import okhttp3.ResponseBody
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url
import java.util.concurrent.TimeUnit

interface CoinGeckoApi {
    @GET("simple/price")
    suspend fun getSimplePrice(
        @Query("ids") ids: String,
        @Query("vs_currencies") vsCurrencies: String,
        @Query("include_24hr_change") include24hChange: Boolean = true
    ): Response<ResponseBody>

    @GET("simple/token_price/solana")
    suspend fun getSolanaTokenPrices(
        @Query("contract_addresses") contractAddresses: String,
        @Query("vs_currencies") vsCurrencies: String = "usd",
        @Query("include_24hr_change") include24hChange: Boolean = true
    ): Response<ResponseBody>

    @GET("coins/solana/contract/{contract_address}")
    suspend fun getSolanaTokenDetails(
        @Path("contract_address") contractAddress: String
    ): Response<ResponseBody>

    @GET("onchain/networks/solana/tokens/{address}")
    suspend fun getOnChainSolanaTokenWithPools(
        @Path("address") address: String,
        @Query("include") include: String = "top_pools"
    ): Response<ResponseBody>
}

interface GeckoTerminalApi {
    @Headers("Accept: application/json;version=20230302")
    @GET("networks/solana/tokens/{address}")
    suspend fun getSolanaTokenWithPools(
        @Path("address") address: String,
        @Query("include") include: String = "top_pools"
    ): Response<ResponseBody>
}

interface SolanaRpcApi {
    @Headers("Content-Type: application/json")
    @POST
    suspend fun postRpc(
        @Url url: String,
        @Body body: RequestBody
    ): Response<ResponseBody>
}

interface JupiterSwapApi {
    @GET("quote")
    suspend fun getQuote(
        @Query("inputMint") inputMint: String,
        @Query("outputMint") outputMint: String,
        @Query("amount") amountAtomic: String,
        @Query("slippageBps") slippageBps: Int = 50,
        @Header("x-api-key") apiKey: String? = ApiConfig.jupiterApiKey
    ): Response<ResponseBody>

    @Headers("Content-Type: application/json")
    @POST("swap")
    suspend fun buildSwapTransaction(
        @Body body: RequestBody,
        @Header("x-api-key") apiKey: String? = ApiConfig.jupiterApiKey
    ): Response<ResponseBody>
}

object NetworkModule {
    private val baseClient: OkHttpClient by lazy {
        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "Voidkin-Solana-Android/1.0")
                    .build()
                chain.proceed(req)
            }
            .addInterceptor(logger)
            .build()
    }

    private val coinGeckoProClient: OkHttpClient by lazy {
        baseClient.newBuilder()
            .addInterceptor { chain ->
                val key = ApiConfig.coinGeckoApiKey
                val builder = chain.request().newBuilder()
                if (!key.isNullOrBlank()) {
                    builder.header("x-cg-pro-api-key", key)
                }
                chain.proceed(builder.build())
            }
            .build()
    }

    private val coinGeckoPublicClient: OkHttpClient by lazy {
        baseClient.newBuilder()
            .addInterceptor { chain ->
                val key = ApiConfig.coinGeckoApiKey
                val builder = chain.request().newBuilder()
                // Support users who provide a CoinGecko Demo key as CG_API_KEY
                if (!key.isNullOrBlank()) {
                    builder.header("x-cg-demo-api-key", key)
                }
                chain.proceed(builder.build())
            }
            .build()
    }

    val coinGeckoProApi: CoinGeckoApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.COINGECKO_PRO_BASE_URL)
            .client(coinGeckoProClient)
            .build()
            .create(CoinGeckoApi::class.java)
    }

    val coinGeckoPublicApi: CoinGeckoApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.COINGECKO_PUBLIC_BASE_URL)
            .client(coinGeckoPublicClient)
            .build()
            .create(CoinGeckoApi::class.java)
    }

    val geckoTerminalApi: GeckoTerminalApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.GECKOTERMINAL_BASE_URL)
            .client(baseClient)
            .build()
            .create(GeckoTerminalApi::class.java)
    }

    val solanaRpcApi: SolanaRpcApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.mainnet-beta.solana.com/")
            .client(baseClient)
            .build()
            .create(SolanaRpcApi::class.java)
    }

    val jupiterSwapApi: JupiterSwapApi by lazy {
        Retrofit.Builder()
            .baseUrl(ApiConfig.JUPITER_SWAP_V1_BASE_URL)
            .client(baseClient)
            .build()
            .create(JupiterSwapApi::class.java)
    }
}
