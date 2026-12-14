package com.unboundplayhouse.xplane

/** Haiti outline simplified from Natural Earth 1:50m public-domain geometry. */
object HaitiMapData {
    const val MIN_LON = -74.478125f
    const val MAX_LON = -71.6453125f
    const val MIN_LAT = 18.03916015625f
    const val MAX_LAT = 20.09365234375f

    // Mainland outline; normalized longitude/latitude pairs (x,y).
    val mainland = floatArrayOf(
        0.9527f, 0.1828f, 0.9604f, 0.1974f, 0.9766f, 0.2955f, 0.9782f, 0.3269f, 0.9619f, 0.3744f, 0.9643f, 0.3932f, 0.9993f, 0.4369f, 1.0f, 0.4527f, 0.9959f, 0.4687f, 0.9659f, 0.5102f, 0.9429f, 0.5386f, 0.9502f, 0.5713f, 0.9688f, 0.6022f, 0.9711f, 0.6281f, 0.9654f, 0.6623f, 0.9368f, 0.7049f, 0.9219f, 0.7201f, 0.8794f, 0.7220f, 0.8747f, 0.7280f, 0.8958f, 0.7696f, 0.9198f, 0.8165f, 0.9588f, 0.8529f, 0.9675f, 0.8873f, 0.9582f, 0.9198f, 0.9566f, 1.0f, 0.9267f, 0.9611f, 0.8938f, 0.9285f, 0.8741f, 0.9159f, 0.8537f, 0.9078f, 0.6970f, 0.9120f, 0.6795f, 0.9176f, 0.6659f, 0.9281f, 0.6512f, 0.9333f, 0.6082f, 0.9431f, 0.5653f, 0.9452f, 0.4653f, 0.9190f, 0.4257f, 0.9054f, 0.3858f, 0.8968f, 0.3400f, 0.8996f, 0.2944f, 0.9076f, 0.2580f, 0.9265f, 0.2307f, 0.9598f, 0.2256f, 0.9907f, 0.2094f, 0.9987f, 0.1725f, 0.9494f, 0.1386f, 0.9143f, 0.1001f, 0.8880f, 0.0209f, 0.8506f, 0.0064f, 0.8277f, 0.0f, 0.8000f, 0.0320f, 0.7150f, 0.0684f, 0.6994f, 0.0884f, 0.6965f, 0.1334f, 0.7070f, 0.1773f, 0.7263f, 0.2173f, 0.7390f, 0.2793f, 0.7439f, 0.3129f, 0.7648f, 0.5510f, 0.7972f, 0.5961f, 0.8074f, 0.6138f, 0.8039f, 0.6291f, 0.7912f, 0.6419f, 0.7682f, 0.6566f, 0.7510f, 0.7272f, 0.7471f, 0.7420f, 0.7394f, 0.7524f, 0.7155f, 0.7521f, 0.6905f, 0.7106f, 0.6571f, 0.6456f, 0.5838f, 0.5885f, 0.4975f, 0.6131f, 0.4684f, 0.6037f, 0.4152f, 0.6129f, 0.3659f, 0.6266f, 0.3176f, 0.5700f, 0.2763f, 0.5032f, 0.2351f, 0.4104f, 0.2221f, 0.3819f, 0.2117f, 0.3670f, 0.1808f, 0.3804f, 0.1393f, 0.4105f, 0.1164f, 0.4449f, 0.1022f, 0.4802f, 0.0924f, 0.5654f, 0.0806f, 0.6499f, 0.0938f, 0.7230f, 0.1365f, 0.7972f, 0.1699f, 0.8909f, 0.1811f, 0.9331f, 0.1932f, 0.9527f, 0.1828f
    )

    data class Place(val code: String, val name: String, val lon: Float, val lat: Float)
    val places = listOf(
        Place("PAP","PORT-AU-PRINCE",-72.292f,18.58f),
        Place("CAP","CAP-HAÏTIEN",-72.204f,19.757f),
        Place("GNA","GONAÏVES",-72.69f,19.45f),
        Place("JAK","JACMEL",-72.53f,18.235f),
        Place("CYA","LES CAYES",-73.75f,18.2f)
    )

    fun projectX(lon: Float, left: Float, width: Float): Float =
        left + ((lon - MIN_LON) / (MAX_LON - MIN_LON)) * width

    fun projectY(lat: Float, top: Float, height: Float): Float =
        top + ((MAX_LAT - lat) / (MAX_LAT - MIN_LAT)) * height
}
