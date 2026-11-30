package com.example.britstolconnect.bins.data

/**
 * The kerbside waste streams a Bristol household has.
 * Source: bristol.gov.uk – "What goes in your bins, bags and boxes"
 * and "Bins and recycling collection dates".
 */
enum class BinType(
    val displayName: String,
    val containers: String,
    val frequency: CollectionFrequency,
    val needsSubscription: Boolean = false
) {
    RUBBISH("General waste", "Black wheelie bin", CollectionFrequency.FORTNIGHTLY),
    RECYCLING("Recycling", "Black box, blue bag and red bag", CollectionFrequency.WEEKLY),
    FOOD("Food waste", "Brown food bin", CollectionFrequency.WEEKLY),
    GARDEN("Garden waste", "Green garden bin", CollectionFrequency.FORTNIGHTLY, needsSubscription = true)
}

/** How often a bin is collected, in weeks. */
enum class CollectionFrequency(val intervalWeeks: Int) {
    WEEKLY(1),
    FORTNIGHTLY(2)
}