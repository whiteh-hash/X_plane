package com.unboundplayhouse.xplane

data class HaitiMission(
    val title:String,
    val departureAirportCode:String,
    val departureName:String,
    val departurePlaceCode:String,
    val arrivalAirportCode:String,
    val arrivalName:String,
    val arrivalPlaceCode:String,
    val distanceMeters:Float,
    val initialHeadingDegrees:Double
)

object HaitiMissions {
    val all=listOf(
        HaitiMission("NORTH COAST EXPRESS","MTPP","PORT-AU-PRINCE","PAP","MTCH","CAP-HAÏTIEN","CAP",130000f,8.0),
        HaitiMission("SOUTH COAST HOP","MTPP","PORT-AU-PRINCE","PAP","MTJA","JACMEL","JAK",42000f,215.0),
        HaitiMission("WESTERN PENINSULA","MTPP","PORT-AU-PRINCE","PAP","MTCA","LES CAYES","CYA",160000f,255.0)
    )
}
