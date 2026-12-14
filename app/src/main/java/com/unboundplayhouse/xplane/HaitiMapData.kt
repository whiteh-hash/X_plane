package com.unboundplayhouse.xplane

/** Haiti country outline simplified from Natural Earth 1:50m public-domain geometry. */
object HaitiMapData {
    const val MIN_LON = -74.478125f
    const val MAX_LON = -71.6453125f
    const val MIN_LAT = 18.03916015625f
    const val MAX_LAT = 20.09365234375f

    // Mainland outline; normalized longitude/latitude pairs (x,y).
    val mainland = floatArrayOf(
        0f.9527f, 0f.1828f, 0f.9604f, 0f.1974f, 0f.9766f, 0f.2955f, 0f.9782f, 0f.3269f, 0f.9619f, 0f.3744f, 0f.9643f, 0f.3932f, 0f.9993f, 0f.4369f, 1f, 0f.4527f, 0f.9959f, 0f.4687f, 0f.9659f, 0f.5102f, 0f.9429f, 0f.5386f, 0f.9502f, 0f.5713f, 0f.9688f, 0f.6022f, 0f.9711f, 0f.6281f, 0f.9654f, 0f.6623f, 0f.9368f, 0f.7049f, 0f.9219f, 0f.7201f, 0f.8794f, 0f.722f, 0f.8747f, 0f.728f, 0f.8958f, 0f.7696f, 0f.9198f, 0f.8165f, 0f.9588f, 0f.8529f, 0f.9675f, 0f.8873f, 0f.9582f, 0f.9198f, 0f.9566f, 1f, 0f.9267f, 0f.9611f, 0f.8938f, 0f.9285f, 0f.8741f, 0f.9159f, 0f.8537f, 0f.9078f, 0f.697f, 0f.912f, 0f.6795f, 0f.9176f, 0f.6659f, 0f.9281f, 0f.6512f, 0f.9333f, 0f.6082f, 0f.9431f, 0f.5653f, 0f.9452f, 0f.4653f, 0f.919f, 0f.4257f, 0f.9054f, 0f.3858f, 0f.8968f, 0f.34f, 0f.8996f, 0f.2944f, 0f.9076f, 0f.258f, 0f.9265f, 0f.2307f, 0f.9598f, 0f.2256f, 0f.9907f, 0f.2094f, 0f.9987f, 0f.1725f, 0f.9494f, 0f.1386f, 0f.9143f, 0f.1001f, 0f.888f, 0f.0209f, 0f.8506f, 0f.0064f, 0f.8277f, 0f, 0f.8f, 0f.032f, 0f.715f, 0f.0684f, 0f.6994f, 0f.0884f, 0f.6965f, 0f.1334f, 0f.707f, 0f.1773f, 0f.7263f, 0f.2173f, 0f.739f, 0f.2793f, 0f.7439f, 0f.3129f, 0f.7648f, 0f.551f, 0f.7972f, 0f.5961f, 0f.8074f, 0f.6138f, 0f.8039f, 0f.6291f, 0f.7912f, 0f.6419f, 0f.7682f, 0f.6566f, 0f.751f, 0f.7272f, 0f.7471f, 0f.742f, 0f.7394f, 0f.7524f, 0f.7155f, 0f.7521f, 0f.6905f, 0f.7106f, 0f.6571f, 0f.6456f, 0f.5838f, 0f.5885f, 0f.4975f, 0f.6131f, 0f.4684f, 0f.6037f, 0f.4152f, 0f.6129f, 0f.3659f, 0f.6266f, 0f.3176f, 0f.57f, 0f.2763f, 0f.5032f, 0f.2351f, 0f.4104f, 0f.2221f, 0f.3819f, 0f.2117f, 0f.367f, 0f.1808f, 0f.3804f, 0f.1393f, 0f.4105f, 0f.1164f, 0f.4449f, 0f.1022f, 0f.4802f, 0f.0924f, 0f.5654f, 0f.0806f, 0f.6499f, 0f.0938f, 0f.723f, 0f.1365f, 0f.7972f, 0f.1699f, 0f.8909f, 0f.1811f, 0f.9331f, 0f.1932f, 0f.9527f, 0f.1828f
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
