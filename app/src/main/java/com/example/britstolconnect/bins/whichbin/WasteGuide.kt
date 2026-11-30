package com.example.britstolconnect.bins.whichbin

/**
 * Where something should go in Bristol. Based on Bristol City Council and Bristol Waste Company
 * guidance (2026 "Recycle More" containers: black box, red bag, blue bag).
 */
enum class Disposal(val displayName: String, val shortName: String) {
    BLACK_BOX("Black recycling box", "Black box"),
    RED_BAG("Red recycling bag", "Red bag"),
    BLUE_BAG("Blue recycling bag", "Blue bag"),
    FOOD_BIN("Brown food waste bin", "Food bin"),
    GARDEN_BIN("Green garden waste bin", "Garden bin"),
    BLACK_BIN("Black wheelie bin (general waste)", "Black bin"),
    RECYCLING_CENTRE("Household reuse and recycling centre", "Recycling centre")
}

/** One entry in the A–Z guide. [aliases] are other words people search for. */
data class WasteItem(
    val name: String,
    val disposal: Disposal,
    val tip: String,
    val aliases: List<String> = emptyList()
)

/** The offline A–Z guide – works with no signal. */
object WasteGuide {

    val items: List<WasteItem> = listOf(
        // ---- Black recycling box ----
        WasteItem("Glass bottles", Disposal.BLACK_BOX, "Rinse them. Lids and caps go in the red bag.", listOf("wine", "beer", "bottle")),
        WasteItem("Glass jars", Disposal.BLACK_BOX, "Rinse them. Metal lids go in the red bag.", listOf("jam", "sauce jar", "jar")),
        WasteItem("Batteries", Disposal.BLACK_BOX, "In a separate untied bag on top of your black box – never loose.", listOf("aa", "aaa", "battery")),
        WasteItem("Vapes", Disposal.BLACK_BOX, "In a separate untied bag on top of your black box, with your batteries.", listOf("e-cigarette", "vape")),
        WasteItem("Small electricals", Disposal.BLACK_BOX, "In a separate untied plastic bag on top of your black box.", listOf("kettle", "toaster", "phone", "charger", "controller", "hair dryer")),
        WasteItem("Shoes", Disposal.BLACK_BOX, "Wearable, tied together in pairs, dry, in a carrier bag.", listOf("trainers", "boots")),
        WasteItem("Spectacles", Disposal.BLACK_BOX, "In a separate untied bag in your black box.", listOf("glasses", "eyeglasses")),
        WasteItem("Clothes (wearable)", Disposal.BLACK_BOX, "Clean and dry, in a carrier bag.", listOf("textiles", "clothing", "t-shirt")),

        // ---- Red recycling bag: plastic and metal ----
        WasteItem("Food and drink cans", Disposal.RED_BAG, "Rinse and squash them.", listOf("tin", "can", "coke", "beans")),
        WasteItem("Plastic bottles", Disposal.RED_BAG, "Including milk, squash and ketchup bottles. Squash them, lids on.", listOf("milk", "water bottle", "bottle")),
        WasteItem("Plastic pots, tubs and trays", Disposal.RED_BAG, "Rinse them. Not black plastic.", listOf("yoghurt", "margarine", "punnet", "takeaway")),
        WasteItem("Lids and caps", Disposal.RED_BAG, "Plastic and metal lids both go in the red bag.", listOf("bottle top", "lid")),
        WasteItem("Aerosols (empty)", Disposal.RED_BAG, "Empty, with the plastic lid taken off.", listOf("deodorant", "spray", "aerosol")),
        WasteItem("Foil and foil trays", Disposal.RED_BAG, "Clean and scrunched into a ball.", listOf("tin foil", "aluminium")),
        WasteItem("Plastic plant pots", Disposal.RED_BAG, "Not black plastic.", listOf("plant pot")),

        // ---- Blue recycling bag: card, paper and cartons ----
        WasteItem("Cardboard", Disposal.BLUE_BAG, "Flatten it and take off any tape. Extra cardboard won't be collected.", listOf("box", "boxes", "amazon")),
        WasteItem("Paper", Disposal.BLUE_BAG, "Newspapers, magazines, letters and envelopes (moved to the blue bag in 2026).", listOf("newspaper", "magazine", "envelope", "letters")),
        WasteItem("Brown paper", Disposal.BLUE_BAG, "Goes in with your cardboard.", listOf("paper bag")),
        WasteItem("Food and drink cartons", Disposal.BLUE_BAG, "Rinse them. Includes Tetra Pak.", listOf("tetra pak", "juice carton", "milk carton", "carton")),

        // ---- Brown food waste bin ----
        WasteItem("Food scraps", Disposal.FOOD_BIN, "Cooked or raw, including meat and fish.", listOf("leftovers", "peelings", "food")),
        WasteItem("Tea bags", Disposal.FOOD_BIN, "Used tea bags and loose tea.", listOf("tea")),
        WasteItem("Coffee grounds", Disposal.FOOD_BIN, "Not coffee pods – those go in the black bin.", listOf("coffee")),
        WasteItem("Eggshells", Disposal.FOOD_BIN, "Along with any other food waste.", listOf("egg")),
        WasteItem("Bones", Disposal.FOOD_BIN, "Meat and fish bones are fine.", listOf("chicken bones")),

        // ---- Green garden waste bin (subscribers only) ----
        WasteItem("Grass cuttings", Disposal.GARDEN_BIN, "Only if you pay for garden waste collection.", listOf("lawn", "grass")),
        WasteItem("Leaves", Disposal.GARDEN_BIN, "Only if you pay for garden waste collection.", listOf("autumn leaves")),
        WasteItem("Hedge trimmings and small branches", Disposal.GARDEN_BIN, "Only if you pay for garden waste collection.", listOf("branches", "twigs", "pruning")),
        WasteItem("Flowers and plants", Disposal.GARDEN_BIN, "Only if you pay for garden waste collection.", listOf("weeds", "flowers")),

        // ---- Black wheelie bin (general waste) ----
        WasteItem("Crisp packets", Disposal.BLACK_BIN, "Foil-lined packets can't be recycled at the kerb.", listOf("crisps", "snack wrapper")),
        WasteItem("Plastic film and bags", Disposal.BLACK_BIN, "Or take soft plastics to a supermarket recycling point.", listOf("cling film", "carrier bag", "soft plastic", "wrapper")),
        WasteItem("Black plastic trays", Disposal.BLACK_BIN, "Sorting machines can't detect black plastic.", listOf("ready meal", "black plastic")),
        WasteItem("Polystyrene", Disposal.BLACK_BIN, "Including packaging foam.", listOf("styrofoam", "foam")),
        WasteItem("Pet food pouches", Disposal.BLACK_BIN, "Mixed materials can't be recycled at the kerb.", listOf("cat food", "dog food")),
        WasteItem("Nappies", Disposal.BLACK_BIN, "Wrap them in a bag first.", listOf("diapers", "wipes")),
        WasteItem("Broken glass", Disposal.BLACK_BIN, "Wrap it in paper, bag it and label it so crews don't get hurt.", listOf("smashed")),
        WasteItem("Greasy pizza boxes", Disposal.BLACK_BIN, "Cardboard covered in food can't be recycled.", listOf("pizza")),
        WasteItem("Wrapping paper (shiny or glittery)", Disposal.BLACK_BIN, "Plain paper wrapping can go in the blue bag.", listOf("christmas paper", "gift wrap")),
        WasteItem("Bubble wrap", Disposal.BLACK_BIN, "Reuse it if you can.", listOf("packaging")),
        WasteItem("Coffee pods", Disposal.BLACK_BIN, "Some brands run their own pod recycling schemes.", listOf("capsules", "nespresso")),
        WasteItem("Face masks", Disposal.BLACK_BIN, "Disposable masks and face coverings.", listOf("mask")),

        // ---- Household reuse and recycling centre ----
        WasteItem("Light bulbs", Disposal.RECYCLING_CENTRE, "Not accepted at the kerbside.", listOf("bulb", "lamp")),
        WasteItem("Cooking oil", Disposal.RECYCLING_CENTRE, "Never pour it down the sink.", listOf("oil", "fat")),
        WasteItem("Engine oil", Disposal.RECYCLING_CENTRE, "In a sealed container.", listOf("motor oil")),
        WasteItem("Paint", Disposal.RECYCLING_CENTRE, "Hazardous waste – take it to the centre.", listOf("tins of paint")),
        WasteItem("Gas canisters", Disposal.RECYCLING_CENTRE, "Never put them in any bin – they can explode in the lorry.", listOf("camping gas", "gas bottle")),
        WasteItem("Large electricals", Disposal.RECYCLING_CENTRE, "Fridges, TVs and washing machines – or book a bulky waste collection.", listOf("fridge", "tv", "washing machine", "microwave")),
        WasteItem("Rags and worn-out textiles", Disposal.RECYCLING_CENTRE, "Clothes that can't be worn again.", listOf("rags", "old towels")),
        WasteItem("Furniture", Disposal.RECYCLING_CENTRE, "Or book a bulky waste collection from the council.", listOf("sofa", "mattress", "chair", "bed"))
    ).sortedBy { it.name.lowercase() }

    /** Case-insensitive search across names and aliases. A blank query returns the full A–Z. */
    fun search(query: String): List<WasteItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return items
        return items.filter { item ->
            item.name.lowercase().contains(q) || item.aliases.any { it.lowercase().contains(q) }
        }
    }
}
